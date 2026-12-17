package de.felix.skywars.world;

import de.felix.skywars.SkyWarsPlugin;
import de.felix.skywars.arena.Arena;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class PresetService {

    private static final String PRESET_DIRECTORY = "presets";
    private static final String MARKER = "skywars-arena-world.marker";
    private static final String LEVEL_FILE = "level.dat";
    private static final Set<String> SKIPPED_FILES = Set.of("session.lock");
    private static final Set<String> SKIPPED_DIRECTORIES = Set.of("playerdata", "stats", "advancements");

    private final SkyWarsPlugin plugin;

    public PresetService(SkyWarsPlugin plugin) {
        this.plugin = plugin;
    }

    public File presetFolder(Arena arena) {
        return new File(new File(plugin.getDataFolder(), PRESET_DIRECTORY), sanitize(arena.getName()));
    }

    public boolean hasPreset(Arena arena) {
        File folder = presetFolder(arena);
        return folder.isDirectory() && new File(folder, LEVEL_FILE).isFile() && hasRegionFiles(folder);
    }

    public boolean savePreset(Arena arena) {
        World world = resolveLoadedWorld(arena);
        if (world == null) {
            return false;
        }
        File source = world.getWorldFolder();
        String worldName = world.getName();
        Map<UUID, Location> previousLocations = new HashMap<>();
        for (Player player : new ArrayList<>(world.getPlayers())) {
            previousLocations.put(player.getUniqueId(), player.getLocation().clone());
        }

        boolean unloaded = tryUnloadForSave(world);
        if (!unloaded) {
            world.save();
        }

        File target = presetFolder(arena);
        boolean copied;
        try {
            deleteDirectory(target);
            copyDirectory(source, target);
            copied = true;
        } catch (IOException exception) {
            plugin.getLogger().warning("Could not save preset for arena '" + arena.getName() + "': "
                    + exception.getMessage());
            copied = false;
        }

        if (unloaded) {
            reloadAfterSave(worldName, previousLocations);
            // The reload created a new World object; without this the arena's chests and
            // spawns keep pointing at the unloaded one and chests are filled in a dead world.
            plugin.getArenaManager().resolveLocations(arena);
        }

        if (!copied) {
            return false;
        }
        if (!hasPreset(arena)) {
            plugin.getLogger().warning("Preset for arena '" + arena.getName()
                    + "' has no region files. The arena world was probably not saved yet.");
            try {
                deleteDirectory(target);
            } catch (IOException ignored) {
            }
            return false;
        }
        return true;
    }

    public World prepareArena(Arena arena) {
        if (!hasPreset(arena)) {
            plugin.getLogger().warning("Arena '" + arena.getName() + "' uses preset reset but has no preset. "
                    + "Use /sw savepreset " + arena.getName() + " to create one.");
            return plugin.getArenaWorldService().ensureWorld(arena);
        }
        return regenerate(arena, true);
    }

    public boolean discard(Arena arena) {
        if (!hasPreset(arena) || arena.getWorldName() == null || arena.getWorldName().isBlank()) {
            return false;
        }
        String worldName = arena.getWorldName();
        if (!isSafeToReplace(worldName)) {
            return false;
        }
        World loaded = Bukkit.getWorld(worldName);
        if (loaded != null && !Bukkit.unloadWorld(loaded, false)) {
            return false;
        }
        try {
            deleteDirectory(new File(Bukkit.getWorldContainer(), worldName));
            return true;
        } catch (IOException exception) {
            plugin.getLogger().warning("Could not discard preset world '" + worldName + "' for arena '"
                    + arena.getName() + "': " + exception.getMessage());
            return false;
        }
    }

    public World regenerate(Arena arena) {
        return regenerate(arena, true);
    }

    public World regenerate(Arena arena, boolean relocatePlayers) {
        if (!hasPreset(arena) || arena.getWorldName() == null || arena.getWorldName().isBlank()) {
            return null;
        }
        String worldName = arena.getWorldName();
        if (!isSafeToReplace(worldName)) {
            plugin.getLogger().warning("Refusing to replace world '" + worldName + "' for arena '"
                    + arena.getName() + "' because it is not a safe arena world.");
            return null;
        }
        World loaded = Bukkit.getWorld(worldName);
        if (loaded != null) {
            if (relocatePlayers && !loaded.getPlayers().isEmpty()) {
                relocate(loaded);
            }
            if (!Bukkit.unloadWorld(loaded, false)) {
                plugin.getLogger().warning("Could not unload world '" + worldName + "' for arena '"
                        + arena.getName() + "'. Is a player still inside?");
                return null;
            }
        }

        File container = Bukkit.getWorldContainer();
        File worldFolder = new File(container, worldName);
        File backupFolder = new File(container, worldName + ".preset-backup");
        boolean hadWorld = worldFolder.exists();
        try {
            if (hadWorld) {
                deleteDirectory(backupFolder);
                moveDirectory(worldFolder, backupFolder);
            }
            copyDirectory(presetFolder(arena), worldFolder);
        } catch (IOException exception) {
            restoreBackup(worldFolder, backupFolder, hadWorld);
            plugin.getLogger().warning("Could not restore preset world '" + worldName + "' for arena '"
                    + arena.getName() + "': " + exception.getMessage());
            return null;
        }

        World created;
        try {
            created = new WorldCreator(worldName).createWorld();
        } catch (Exception exception) {
            plugin.getLogger().warning("Could not load preset world '" + worldName + "' for arena '"
                    + arena.getName() + "': " + exception.getMessage());
            deleteWorldFolder(worldFolder);
            restoreBackup(worldFolder, backupFolder, hadWorld);
            return null;
        }
        if (created == null) {
            deleteWorldFolder(worldFolder);
            restoreBackup(worldFolder, backupFolder, hadWorld);
            return null;
        }
        if (hadWorld) {
            deleteWorldFolder(backupFolder);
        }
        plugin.getArenaManager().resolveLocations(arena);
        plugin.getArenaWorldService().markWorld(created);
        plugin.getLogger().info("Arena '" + arena.getName() + "' was restored from its preset.");
        return created;
    }

    private boolean tryUnloadForSave(World world) {
        if (!isSafeToReplace(world.getName())) {
            return false;
        }
        if (!world.getPlayers().isEmpty()) {
            if (!hasAlternativeWorld(world)) {
                return false;
            }
            relocate(world);
        }
        return Bukkit.unloadWorld(world, true);
    }

    private void reloadAfterSave(String worldName, Map<UUID, Location> previousLocations) {
        World reloaded;
        try {
            reloaded = new WorldCreator(worldName).createWorld();
        } catch (Exception exception) {
            plugin.getLogger().warning("Could not reload arena world '" + worldName
                    + "' after saving its preset: " + exception.getMessage());
            return;
        }
        if (reloaded == null) {
            return;
        }
        plugin.getArenaWorldService().markWorld(reloaded);
        for (Map.Entry<UUID, Location> entry : previousLocations.entrySet()) {
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player != null) {
                player.teleport(entry.getValue());
            }
        }
    }

    private World resolveLoadedWorld(Arena arena) {
        if (arena.getWorldName() == null || arena.getWorldName().isBlank()) {
            return null;
        }
        World world = Bukkit.getWorld(arena.getWorldName());
        if (world != null) {
            return world;
        }
        return plugin.getArenaWorldService().ensureWorld(arena);
    }

    private void relocate(World world) {
        Location lobby = plugin.getSettings().getLobbyLocation();
        if (lobby == null || lobby.getWorld() == null || lobby.getWorld().equals(world)) {
            for (World candidate : Bukkit.getWorlds()) {
                if (!candidate.equals(world)) {
                    lobby = candidate.getSpawnLocation();
                    break;
                }
            }
        }
        if (lobby == null || lobby.getWorld() == null || lobby.getWorld().equals(world)) {
            return;
        }
        for (Player player : new ArrayList<>(world.getPlayers())) {
            player.teleport(lobby);
        }
    }

    private boolean hasAlternativeWorld(World world) {
        Location lobby = plugin.getSettings().getLobbyLocation();
        if (lobby != null && lobby.getWorld() != null && !lobby.getWorld().equals(world)) {
            return true;
        }
        for (World candidate : Bukkit.getWorlds()) {
            if (!candidate.equals(world)) {
                return true;
            }
        }
        return false;
    }

    private void restoreBackup(File worldFolder, File backupFolder, boolean hadWorld) {
        if (!hadWorld) {
            return;
        }
        deleteWorldFolder(worldFolder);
        try {
            moveDirectory(backupFolder, worldFolder);
        } catch (IOException exception) {
            plugin.getLogger().warning("Could not restore backup world folder '"
                    + backupFolder.getName() + "': " + exception.getMessage());
        }
    }

    private void deleteWorldFolder(File folder) {
        try {
            deleteDirectory(folder);
        } catch (IOException ignored) {
        }
    }

    private boolean hasRegionFiles(File folder) {
        File region = new File(folder, "region");
        File[] files = region.listFiles();
        if (files == null) {
            return false;
        }
        for (File file : files) {
            if (file.isFile() && file.getName().endsWith(".mca") && file.length() > 0L) {
                return true;
            }
        }
        return false;
    }

    private boolean isSafeToReplace(String worldName) {
        if (worldName == null || worldName.isBlank()) {
            return false;
        }
        if (!Bukkit.getWorlds().isEmpty() && Bukkit.getWorlds().get(0).getName().equalsIgnoreCase(worldName)) {
            return false;
        }
        try {
            File container = Bukkit.getWorldContainer().getCanonicalFile();
            File world = new File(container, worldName).getCanonicalFile();
            return world.getParentFile() != null && world.getParentFile().equals(container);
        } catch (IOException exception) {
            return false;
        }
    }

    private void moveDirectory(File source, File target) throws IOException {
        Files.move(source.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }

    private void copyDirectory(File source, File target) throws IOException {
        Path sourceRoot = source.toPath();
        Path targetRoot = target.toPath();
        Files.walkFileTree(sourceRoot, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path directory, BasicFileAttributes attributes) throws IOException {
                Path relative = sourceRoot.relativize(directory);
                if (relative.getNameCount() > 0 && SKIPPED_DIRECTORIES.contains(relative.getName(0).toString())) {
                    return FileVisitResult.SKIP_SUBTREE;
                }
                Files.createDirectories(targetRoot.resolve(relative));
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) throws IOException {
                if (SKIPPED_FILES.contains(file.getFileName().toString())) {
                    return FileVisitResult.CONTINUE;
                }
                Files.copy(file, targetRoot.resolve(sourceRoot.relativize(file)),
                        StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
                return FileVisitResult.CONTINUE;
            }
        });
        File marker = new File(target, MARKER);
        if (!marker.exists()) {
            File parent = marker.getParentFile();
            if (parent != null) {
                parent.mkdirs();
            }
            marker.createNewFile();
        }
    }

    private void deleteDirectory(File directory) throws IOException {
        if (!directory.exists()) {
            return;
        }
        Path root = directory.toPath();
        Files.walkFileTree(root, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) throws IOException {
                Files.deleteIfExists(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path dir, IOException exception) throws IOException {
                Files.deleteIfExists(dir);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private String sanitize(String input) {
        String value = input == null ? "arena" : input.toLowerCase(Locale.ROOT);
        value = value.replaceAll("[^a-z0-9_-]", "_");
        return value.isBlank() ? "arena" : value;
    }
}
