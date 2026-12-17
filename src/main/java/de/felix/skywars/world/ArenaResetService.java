package de.felix.skywars.world;

import de.felix.skywars.SkyWarsPlugin;
import de.felix.skywars.arena.Arena;
import de.felix.skywars.arena.ResetMode;
import de.felix.skywars.game.BlockTracker;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Boat;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.FallingBlock;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Minecart;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.TNTPrimed;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ArenaResetService {

    private final SkyWarsPlugin plugin;
    private final Map<String, BlockTracker> trackers = new HashMap<>();
    private boolean resetting;

    public ArenaResetService(SkyWarsPlugin plugin) {
        this.plugin = plugin;
    }

    public void record(Block block) {
        if (block == null) {
            return;
        }
        record(block, block.getBlockData());
    }

    public void record(Block block, BlockData originalData) {
        if (resetting || block == null || block.getWorld() == null || originalData == null) {
            return;
        }
        World world = block.getWorld();
        if (!plugin.getGameManager().isResetTrackingActive(world.getName())) {
            return;
        }
        BlockTracker tracker = tracker(world.getName());
        boolean wasEmpty = tracker.isEmpty();
        tracker.record(block, originalData);
        if (wasEmpty && !tracker.isEmpty()) {
            plugin.getLogger().info("Now tracking block changes in arena world '" + world.getName() + "'.");
        }
    }

    public int getTrackedBlocks(Arena arena) {
        int total = 0;
        for (String name : arena.getWorldNames()) {
            BlockTracker tracker = trackers.get(name);
            if (tracker != null) {
                total += tracker.size();
            }
        }
        return total;
    }

    public boolean reset(Arena arena) {
        Set<String> worldNames = arena.getWorldNames();
        World primary = resolveWorld(arena);
        if (primary != null) {
            worldNames.add(primary.getName());
        }
        if (worldNames.isEmpty()) {
            return false;
        }
        World world = primary;
        if (world == null) {
            for (String name : worldNames) {
                world = Bukkit.getWorld(name);
                if (world != null) {
                    break;
                }
            }
        }
        int blocks = 0;
        int chests = 0;
        int entities = 0;
        resetting = true;
        try {
            for (String name : worldNames) {
                BlockTracker tracker = trackers.remove(name);
                if (tracker != null) {
                    blocks += tracker.restore();
                }
            }
            if (world != null) {
                chests = clearChests(arena, world);
                entities = clearEntities(arena, world);
                resetEnvironment(world);
            }
        } finally {
            resetting = false;
        }
        plugin.getLogger().info("Reset arena '" + arena.getName() + "' (world='"
                + (world == null ? "?" : world.getName())
                + "', mode=" + arena.getEffectiveResetMode(plugin.getSettings()).name().toLowerCase()
                + "'): " + blocks + " block(s), " + chests + " chest(s), " + entities + " entitie(s) removed.");
        return true;
    }

    public void shutdown() {
        for (Map.Entry<String, BlockTracker> entry : trackers.entrySet()) {
            entry.getValue().restore();
        }
        trackers.clear();
    }

    public int clearDroppedItems(Arena arena) {
        World world = Bukkit.getWorld(arena.getWorldName());
        if (world == null) {
            Location waiting = arena.getWaitingSpawn();
            if (waiting != null) {
                world = waiting.getWorld();
            }
        }
        if (world == null) {
            return 0;
        }
        int removed = 0;
        for (Entity entity : world.getEntitiesByClass(Item.class)) {
            entity.remove();
            removed++;
        }
        return removed;
    }

    private BlockTracker tracker(String worldName) {
        return trackers.computeIfAbsent(worldName, key -> new BlockTracker());
    }

    private World resolveWorld(Arena arena) {
        if (arena == null) {
            return null;
        }
        World world = Bukkit.getWorld(arena.getWorldName());
        if (world != null) {
            return world;
        }
        Location waiting = arena.getWaitingSpawn();
        if (waiting != null && waiting.getWorld() != null) {
            return waiting.getWorld();
        }
        Location spectator = arena.getSpectatorSpawn();
        if (spectator != null && spectator.getWorld() != null) {
            return spectator.getWorld();
        }
        return plugin.getArenaWorldService().ensureWorld(arena);
    }

    private int clearChests(Arena arena, World world) {
        int cleared = 0;
        for (Location location : arena.getChests()) {
            if (location == null || location.getWorld() == null
                    || !location.getWorld().getName().equalsIgnoreCase(world.getName())) {
                continue;
            }
            Block block = location.getBlock();
            if (block.getState() instanceof Chest chest) {
                // No chest.update() here: it would write the pre-clear snapshot back into the chest.
                chest.getBlockInventory().clear();
                cleared++;
            }
        }
        return cleared;
    }

    private int clearEntities(Arena arena, World world) {
        if (plugin.getArenaWorldService().isManagedWorld(world)) {
            return removeTransient(world.getEntities());
        }
        List<Location> points = new ArrayList<>();
        addPoint(points, arena.getWaitingSpawn());
        addPoint(points, arena.getSpectatorSpawn());
        for (List<Location> spawns : arena.getTeamSpawns().values()) {
            for (Location location : spawns) {
                addPoint(points, location);
            }
        }
        for (Location location : arena.getChests()) {
            addPoint(points, location);
        }
        if (points.isEmpty()) {
            return 0;
        }
        double minX = Double.MAX_VALUE;
        double minY = Double.MAX_VALUE;
        double minZ = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;
        double maxZ = -Double.MAX_VALUE;
        for (Location location : points) {
            minX = Math.min(minX, location.getX());
            minY = Math.min(minY, location.getY());
            minZ = Math.min(minZ, location.getZ());
            maxX = Math.max(maxX, location.getX());
            maxY = Math.max(maxY, location.getY());
            maxZ = Math.max(maxZ, location.getZ());
        }
        Location center = new Location(world,
                (minX + maxX) / 2.0,
                (minY + maxY) / 2.0,
                (minZ + maxZ) / 2.0);
        double radiusX = (maxX - minX) / 2.0 + 64.0;
        double radiusY = (maxY - minY) / 2.0 + 32.0;
        double radiusZ = (maxZ - minZ) / 2.0 + 64.0;
        return removeTransient(world.getNearbyEntities(center, radiusX, radiusY, radiusZ));
    }

    private int removeTransient(Collection<Entity> entities) {
        int removed = 0;
        for (Entity entity : entities) {
            if (entity instanceof Player || !isTransient(entity)) {
                continue;
            }
            entity.remove();
            removed++;
        }
        return removed;
    }

    private void addPoint(List<Location> points, Location location) {
        if (location != null && location.getWorld() != null) {
            points.add(location);
        }
    }

    private boolean isTransient(Entity entity) {
        if (entity instanceof Item
                || entity instanceof Projectile
                || entity instanceof ExperienceOrb
                || entity instanceof TNTPrimed
                || entity instanceof FallingBlock
                || entity instanceof Boat
                || entity instanceof Minecart) {
            return true;
        }
        return entity instanceof LivingEntity && !(entity instanceof ArmorStand);
    }

    private void resetEnvironment(World world) {
        world.setTime(1000L);
        world.setStorm(false);
        world.setThundering(false);
        world.setWeatherDuration(0);
        world.setThunderDuration(0);
    }
}
