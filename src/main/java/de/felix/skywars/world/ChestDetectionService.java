package de.felix.skywars.world;

import de.felix.skywars.SkyWarsPlugin;
import de.felix.skywars.arena.Arena;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.BlockState;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.zip.GZIPInputStream;
import java.util.zip.InflaterInputStream;

/**
 * Detects chests in an arena world without loading chunks. Already loaded chunks
 * are inspected directly on the main thread; all remaining chunks are read from
 * the world's region files on an async thread and the NBT data is parsed for
 * chest block entities. Results are applied back on the main thread.
 * <p>
 * A world that belongs to one arena alone is scanned completely. In the server's
 * main world and in worlds shared by several arenas only the area around the
 * arena's spawns is scanned, because every detected chest is emptied and
 * refilled with loot when a round starts.
 */
public class ChestDetectionService {

    private static final int CHUNKS_PER_REGION = 32;
    private static final int LOCATION_TABLE_ENTRIES = 1024;
    private static final int SECTOR_BYTES = 4096;
    private static final int MAX_CHUNK_BYTES = 64 * 1024 * 1024;

    private static final byte[] LZ4_MAGIC = {'L', 'Z', '4', 'B', 'l', 'o', 'c', 'k'};
    private static final int LZ4_HEADER_LENGTH = LZ4_MAGIC.length + 13;
    private static final int LZ4_METHOD_RAW = 0x10;
    private static final int LZ4_METHOD_COMPRESSED = 0x20;

    private static final int TAG_END = 0;
    private static final int TAG_INT = 3;
    private static final int TAG_STRING = 8;
    private static final int TAG_LIST = 9;
    private static final int TAG_COMPOUND = 10;

    /** Blocks scanned around the arena's spawns in a shared world. */
    private static final int SCAN_MARGIN = 64;

    /** Outcome of a detection run. */
    public record Result(int added, int removed) {
        public boolean changed() {
            return added > 0 || removed > 0;
        }
    }

    private record Bounds(int minX, int minZ, int maxX, int maxZ) {
        boolean contains(int x, int z) {
            return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
        }

        boolean intersectsChunk(int chunkX, int chunkZ) {
            int x = chunkX << 4;
            int z = chunkZ << 4;
            return x <= maxX && x + 15 >= minX && z <= maxZ && z + 15 >= minZ;
        }
    }

    private final SkyWarsPlugin plugin;

    public ChestDetectionService(SkyWarsPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Syncs the arena's chest list with the chests that exist in its world: new
     * chests are added and entries whose chest is gone are removed. The callback
     * runs on the main thread and receives {@code null} when the world could not
     * be resolved. Must be called from the main thread.
     */
    public void detect(Arena arena, Consumer<Result> callback) {
        World world = arena == null ? null : resolveWorld(arena);
        if (world == null) {
            callback.accept(null);
            return;
        }
        Bounds bounds = scanBounds(arena, world);
        if (bounds == null) {
            plugin.getLogger().info("Skipped chest detection for arena '" + arena.getName() + "': world '"
                    + world.getName() + "' is shared (main world or another arena) and the arena has no spawn yet.");
            callback.accept(new Result(0, 0));
            return;
        }

        Map<Long, Location> found = new HashMap<>();
        Set<Long> loadedChunks = new HashSet<>();
        collectLoadedChests(world, bounds, found, loadedChunks);

        File regionDirectory = new File(world.getWorldFolder(), "region");
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            scanRegionDirectory(world, regionDirectory, bounds, found, loadedChunks);
            Bukkit.getScheduler().runTask(plugin, () -> callback.accept(apply(arena, world, bounds, found)));
        });
    }

    private Result apply(Arena arena, World world, Bounds bounds, Map<Long, Location> found) {
        if (Bukkit.getWorld(world.getName()) != world) {
            // The world was unloaded or replaced (preset reset) while it was scanned.
            return new Result(0, 0);
        }
        int size = arena.getChests().size();
        // The region files can lag behind the server, so only the live block proves a chest is gone.
        arena.getChests().removeIf(chest -> chest.isWorldLoaded() && world.equals(chest.getWorld())
                && bounds.contains(chest.getBlockX(), chest.getBlockZ())
                && !found.containsKey(blockKey(chest.getBlockX(), chest.getBlockY(), chest.getBlockZ()))
                && !isChest(chest.getBlock().getType()));
        int removed = size - arena.getChests().size();
        size = arena.getChests().size();
        for (Location location : found.values()) {
            arena.addChest(location);
        }
        int added = arena.getChests().size() - size;
        plugin.getLogger().info("Chest detection for arena '" + arena.getName() + "' (world '" + world.getName()
                + "'): " + added + " added, " + removed + " removed, " + arena.getChests().size() + " total.");
        return new Result(added, removed);
    }

    /**
     * The block area to scan, or {@code null} when there is nothing safe to scan:
     * a shared world must never be scanned completely, otherwise chests that do
     * not belong to the arena would be filled with loot.
     */
    private Bounds scanBounds(Arena arena, World world) {
        if (plugin.getArenaWorldService().isManagedWorld(world) || !isSharedWorld(arena, world)) {
            return new Bounds(Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE);
        }
        List<Location> points = new ArrayList<>();
        points.add(arena.getWaitingSpawn());
        points.add(arena.getSpectatorSpawn());
        arena.getTeamSpawns().values().forEach(points::addAll);
        points.removeIf(point -> point == null || !world.equals(point.getWorld()));
        if (points.isEmpty()) {
            return null;
        }
        int minX = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxZ = Integer.MIN_VALUE;
        for (Location point : points) {
            minX = Math.min(minX, point.getBlockX());
            minZ = Math.min(minZ, point.getBlockZ());
            maxX = Math.max(maxX, point.getBlockX());
            maxZ = Math.max(maxZ, point.getBlockZ());
        }
        return new Bounds(minX - SCAN_MARGIN, minZ - SCAN_MARGIN, maxX + SCAN_MARGIN, maxZ + SCAN_MARGIN);
    }

    /** Whether the world also holds something else: it is the server's main world or another arena uses it. */
    private boolean isSharedWorld(Arena arena, World world) {
        if (world.equals(Bukkit.getWorlds().get(0))) {
            return true;
        }
        for (Arena other : plugin.getArenaManager().getArenas()) {
            if (other != arena && other.getWorldNames().stream().anyMatch(world.getName()::equalsIgnoreCase)) {
                return true;
            }
        }
        return false;
    }

    private World resolveWorld(Arena arena) {
        String worldName = arena.getWorldName();
        if (worldName != null && !worldName.isBlank()) {
            World loaded = Bukkit.getWorld(worldName);
            if (loaded != null) {
                return loaded;
            }
        }
        return plugin.getArenaWorldService().ensureWorld(arena);
    }

    private void collectLoadedChests(World world, Bounds bounds, Map<Long, Location> found, Set<Long> loadedChunks) {
        for (Chunk chunk : world.getLoadedChunks()) {
            loadedChunks.add(chunkKey(chunk.getX(), chunk.getZ()));
            if (!bounds.intersectsChunk(chunk.getX(), chunk.getZ())) {
                continue;
            }
            for (BlockState state : chunk.getTileEntities()) {
                if (isChest(state.getType()) && bounds.contains(state.getX(), state.getZ())) {
                    Location location = state.getLocation();
                    found.put(blockKey(location.getBlockX(), location.getBlockY(), location.getBlockZ()), location);
                }
            }
        }
    }

    private static boolean isChest(Material type) {
        return type == Material.CHEST || type == Material.TRAPPED_CHEST;
    }

    private void scanRegionDirectory(World world, File directory, Bounds bounds, Map<Long, Location> found,
                                     Set<Long> skipChunks) {
        File[] files = directory.listFiles((dir, name) -> name.startsWith("r.") && name.endsWith(".mca"));
        if (files == null) {
            plugin.getLogger().warning("Region directory '" + directory.getAbsolutePath()
                    + "' for world '" + world.getName() + "' does not exist.");
            return;
        }
        int[] compressionCounts = new int[256];
        int parsedChunks = 0;
        int failedChunks = 0;
        for (File file : files) {
            int[] region = parseRegionCoordinates(file.getName());
            if (region == null) {
                continue;
            }
            try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
                byte[] header = new byte[SECTOR_BYTES];
                if (raf.read(header) < SECTOR_BYTES) {
                    continue;
                }
                for (int index = 0; index < LOCATION_TABLE_ENTRIES; index++) {
                    int base = index * 4;
                    int offset = ((header[base] & 0xFF) << 16)
                            | ((header[base + 1] & 0xFF) << 8)
                            | (header[base + 2] & 0xFF);
                    int sectors = header[base + 3] & 0xFF;
                    if (offset == 0 || sectors == 0) {
                        continue;
                    }
                    int chunkX = region[0] * CHUNKS_PER_REGION + (index % CHUNKS_PER_REGION);
                    int chunkZ = region[1] * CHUNKS_PER_REGION + (index / CHUNKS_PER_REGION);
                    if (skipChunks.contains(chunkKey(chunkX, chunkZ)) || !bounds.intersectsChunk(chunkX, chunkZ)) {
                        continue;
                    }
                    byte[] chunkData;
                    try {
                        chunkData = readChunkData(raf, offset, sectors, compressionCounts);
                    } catch (IOException | RuntimeException exception) {
                        failedChunks++;
                        continue;
                    }
                    if (chunkData == null) {
                        continue;
                    }
                    try {
                        parseChunkNbt(chunkData, world, bounds, found);
                        parsedChunks++;
                    } catch (IOException | RuntimeException exception) {
                        failedChunks++;
                    }
                }
            } catch (IOException exception) {
                plugin.getLogger().warning("Could not read region file '" + file.getName()
                        + "' for world '" + world.getName() + "': " + exception.getMessage());
            }
        }
        plugin.getLogger().info("Region scan for world '" + world.getName() + "': " + parsedChunks
                + " chunk(s) parsed, " + failedChunks + " failed, compression "
                + summarizeCompression(compressionCounts) + ".");
        for (int type = 0; type < compressionCounts.length; type++) {
            if (compressionCounts[type] > 0 && type != 1 && type != 2 && type != 3 && type != 4) {
                plugin.getLogger().warning("Skipped " + compressionCounts[type]
                        + " chunk(s) with unsupported compression type " + type + " in world '"
                        + world.getName() + "'.");
            }
        }
    }

    private byte[] readChunkData(RandomAccessFile raf, int offset, int sectors, int[] compressionCounts) throws IOException {
        raf.seek((long) offset * SECTOR_BYTES);
        int length = raf.readInt();
        if (length <= 1 || length > sectors * SECTOR_BYTES - 4 || length > MAX_CHUNK_BYTES) {
            return null;
        }
        int compression = raf.readUnsignedByte();
        compressionCounts[compression]++;
        byte[] compressed = new byte[length - 1];
        raf.readFully(compressed);
        return switch (compression) {
            case 1 -> decompress(compressed, true);
            case 2 -> decompress(compressed, false);
            case 3 -> compressed;
            case 4 -> decompressLz4(compressed);
            default -> null;
        };
    }

    private byte[] decompress(byte[] data, boolean gzip) throws IOException {
        try (ByteArrayInputStream input = new ByteArrayInputStream(data);
             ByteArrayOutputStream output = new ByteArrayOutputStream(Math.max(1024, data.length * 4))) {
            var stream = gzip ? new GZIPInputStream(input) : new InflaterInputStream(input);
            try (stream) {
                stream.transferTo(output);
            }
            return output.toByteArray();
        }
    }

    /**
     * Decompresses the stream written by lz4-java's {@code LZ4BlockOutputStream},
     * which Minecraft uses for {@code region-file-compression=lz4}. The stream is
     * a sequence of blocks, each prefixed with an {@code LZ4Block} header. The
     * checksum is intentionally not verified because it is irrelevant for
     * detection and parsing.
     */
    private byte[] decompressLz4(byte[] data) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream(Math.max(1024, data.length * 3));
        int offset = 0;
        int total = 0;
        while (offset + LZ4_HEADER_LENGTH <= data.length) {
            for (int i = 0; i < LZ4_MAGIC.length; i++) {
                if (data[offset + i] != LZ4_MAGIC[i]) {
                    throw new IOException("Invalid LZ4 block magic");
                }
            }
            int token = data[offset + LZ4_MAGIC.length] & 0xFF;
            int method = token & 0xF0;
            int level = 10 + (token & 0x0F);
            int compressedLength = readIntLE(data, offset + LZ4_MAGIC.length + 1);
            int originalLength = readIntLE(data, offset + LZ4_MAGIC.length + 5);
            offset += LZ4_HEADER_LENGTH;
            if (originalLength < 0 || compressedLength < 0
                    || originalLength > (1 << level)
                    || compressedLength > data.length - offset
                    || (originalLength == 0) != (compressedLength == 0)) {
                throw new IOException("Invalid LZ4 block lengths");
            }
            if (originalLength == 0) {
                return output.toByteArray();
            }
            total += originalLength;
            if (total > MAX_CHUNK_BYTES) {
                throw new IOException("LZ4 data exceeds maximum size");
            }
            if (method == LZ4_METHOD_RAW) {
                if (compressedLength != originalLength) {
                    throw new IOException("Invalid raw LZ4 block");
                }
                output.write(data, offset, originalLength);
            } else if (method == LZ4_METHOD_COMPRESSED) {
                byte[] block = decompressLz4Block(data, offset, compressedLength, originalLength);
                output.write(block, 0, block.length);
            } else {
                throw new IOException("Unknown LZ4 compression method");
            }
            offset += compressedLength;
        }
        if (offset != data.length) {
            throw new IOException("Trailing LZ4 data");
        }
        return output.toByteArray();
    }

    private byte[] decompressLz4Block(byte[] source, int sourceOffset, int sourceLength, int originalLength)
            throws IOException {
        byte[] target = new byte[originalLength];
        int sourcePosition = sourceOffset;
        int sourceEnd = sourceOffset + sourceLength;
        int targetPosition = 0;
        while (sourcePosition < sourceEnd) {
            int token = source[sourcePosition++] & 0xFF;
            int literalLength = token >>> 4;
            if (literalLength == 15) {
                int value;
                do {
                    if (sourcePosition >= sourceEnd) {
                        throw new IOException("Corrupt LZ4 block");
                    }
                    value = source[sourcePosition++] & 0xFF;
                    literalLength += value;
                } while (value == 255);
            }
            if (literalLength > sourceEnd - sourcePosition || literalLength > originalLength - targetPosition) {
                throw new IOException("Corrupt LZ4 block");
            }
            System.arraycopy(source, sourcePosition, target, targetPosition, literalLength);
            sourcePosition += literalLength;
            targetPosition += literalLength;
            if (sourcePosition >= sourceEnd) {
                break;
            }
            if (sourcePosition + 2 > sourceEnd) {
                throw new IOException("Corrupt LZ4 block");
            }
            int matchOffset = (source[sourcePosition] & 0xFF) | ((source[sourcePosition + 1] & 0xFF) << 8);
            sourcePosition += 2;
            if (matchOffset == 0 || matchOffset > targetPosition) {
                throw new IOException("Corrupt LZ4 block");
            }
            int matchLength = token & 0x0F;
            if (matchLength == 15) {
                int value;
                do {
                    if (sourcePosition >= sourceEnd) {
                        throw new IOException("Corrupt LZ4 block");
                    }
                    value = source[sourcePosition++] & 0xFF;
                    matchLength += value;
                } while (value == 255);
            }
            matchLength += 4;
            if (matchLength > originalLength - targetPosition) {
                throw new IOException("Corrupt LZ4 block");
            }
            int matchPosition = targetPosition - matchOffset;
            for (int i = 0; i < matchLength; i++) {
                target[targetPosition++] = target[matchPosition++];
            }
        }
        if (targetPosition != originalLength) {
            throw new IOException("Corrupt LZ4 block");
        }
        return target;
    }

    private int readIntLE(byte[] data, int offset) {
        return (data[offset] & 0xFF)
                | ((data[offset + 1] & 0xFF) << 8)
                | ((data[offset + 2] & 0xFF) << 16)
                | ((data[offset + 3] & 0xFF) << 24);
    }

    private String summarizeCompression(int[] compressionCounts) {
        StringBuilder summary = new StringBuilder();
        for (int type = 0; type < compressionCounts.length; type++) {
            if (compressionCounts[type] == 0) {
                continue;
            }
            if (summary.length() > 0) {
                summary.append(", ");
            }
            summary.append(type).append('=').append(compressionCounts[type]);
        }
        return summary.length() == 0 ? "none" : summary.toString();
    }

    private void parseChunkNbt(byte[] data, World world, Bounds bounds, Map<Long, Location> found) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(data));
        int rootType = in.readUnsignedByte();
        if (rootType != TAG_COMPOUND) {
            return;
        }
        readNbtString(in);
        readCompound(in, world, bounds, found, true);
    }

    private void readCompound(DataInputStream in, World world, Bounds bounds, Map<Long, Location> found, boolean root)
            throws IOException {
        while (true) {
            int type = in.readUnsignedByte();
            if (type == TAG_END) {
                return;
            }
            String name = readNbtString(in);
            if (root && type == TAG_LIST && ("block_entities".equals(name) || "TileEntities".equals(name))) {
                readBlockEntities(in, world, bounds, found);
            } else if (root && type == TAG_COMPOUND && "Level".equals(name)) {
                // Chunks last saved before 1.18 (imported maps) keep their "TileEntities" inside "Level".
                readCompound(in, world, bounds, found, true);
            } else {
                skipTag(in, type);
            }
        }
    }

    private void readBlockEntities(DataInputStream in, World world, Bounds bounds, Map<Long, Location> found)
            throws IOException {
        int elementType = in.readUnsignedByte();
        int length = in.readInt();
        if (length < 0) {
            return;
        }
        for (int i = 0; i < length; i++) {
            if (elementType == TAG_COMPOUND) {
                readBlockEntity(in, world, bounds, found);
            } else {
                skipTag(in, elementType);
            }
        }
    }

    private void readBlockEntity(DataInputStream in, World world, Bounds bounds, Map<Long, Location> found)
            throws IOException {
        String id = null;
        Integer x = null;
        Integer y = null;
        Integer z = null;
        while (true) {
            int type = in.readUnsignedByte();
            if (type == TAG_END) {
                break;
            }
            String name = readNbtString(in);
            switch (name) {
                case "id" -> {
                    if (type == TAG_STRING) {
                        id = readNbtString(in);
                    } else {
                        skipTag(in, type);
                    }
                }
                case "x" -> {
                    if (type == TAG_INT) {
                        x = in.readInt();
                    } else {
                        skipTag(in, type);
                    }
                }
                case "y" -> {
                    if (type == TAG_INT) {
                        y = in.readInt();
                    } else {
                        skipTag(in, type);
                    }
                }
                case "z" -> {
                    if (type == TAG_INT) {
                        z = in.readInt();
                    } else {
                        skipTag(in, type);
                    }
                }
                default -> skipTag(in, type);
            }
        }
        if (isChestId(id) && x != null && y != null && z != null && bounds.contains(x, z)) {
            found.put(blockKey(x, y, z), new Location(world, x, y, z));
        }
    }

    private boolean isChestId(String id) {
        if (id == null) {
            return false;
        }
        // "Chest" is the id of chests and trapped chests in chunks saved before 1.11.
        return id.endsWith(":chest") || id.endsWith(":trapped_chest") || id.equals("Chest");
    }

    private void skipTag(DataInputStream in, int type) throws IOException {
        switch (type) {
            case TAG_END -> {
            }
            case 1 -> in.skipNBytes(1);
            case 2 -> in.skipNBytes(2);
            case 3 -> in.skipNBytes(4);
            case 4, 6 -> in.skipNBytes(8);
            case 5 -> in.skipNBytes(4);
            case 7 -> {
                int length = in.readInt();
                if (length < 0) {
                    throw new IOException("Negative byte array length");
                }
                in.skipNBytes(length);
            }
            case TAG_STRING -> in.skipNBytes(in.readUnsignedShort());
            case TAG_LIST -> {
                int elementType = in.readUnsignedByte();
                int length = in.readInt();
                if (length < 0) {
                    throw new IOException("Negative list length");
                }
                for (int i = 0; i < length; i++) {
                    skipTag(in, elementType);
                }
            }
            case TAG_COMPOUND -> {
                while (true) {
                    int childType = in.readUnsignedByte();
                    if (childType == TAG_END) {
                        break;
                    }
                    readNbtString(in);
                    skipTag(in, childType);
                }
            }
            case 11 -> {
                int length = in.readInt();
                if (length < 0) {
                    throw new IOException("Negative int array length");
                }
                in.skipNBytes((long) length * 4);
            }
            case 12 -> {
                int length = in.readInt();
                if (length < 0) {
                    throw new IOException("Negative long array length");
                }
                in.skipNBytes((long) length * 8);
            }
            default -> throw new IOException("Unknown NBT tag type " + type);
        }
    }

    private String readNbtString(DataInputStream in) throws IOException {
        int length = in.readUnsignedShort();
        byte[] bytes = new byte[length];
        in.readFully(bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private int[] parseRegionCoordinates(String fileName) {
        String[] parts = fileName.split("\\.");
        if (parts.length < 4) {
            return null;
        }
        try {
            return new int[]{Integer.parseInt(parts[1]), Integer.parseInt(parts[2])};
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private long chunkKey(int chunkX, int chunkZ) {
        return ((long) chunkX << 32) | (chunkZ & 0xFFFFFFFFL);
    }

    private long blockKey(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF);
    }
}
