package de.felix.skywars.world;

import de.felix.skywars.SkyWarsPlugin;
import de.felix.skywars.arena.Arena;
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

public class ArenaResetService {

    private final SkyWarsPlugin plugin;
    private final Map<String, BlockTracker> trackers = new HashMap<>();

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
        if (block == null || block.getWorld() == null || originalData == null) {
            return;
        }
        World world = block.getWorld();
        if (!plugin.getGameManager().isResetTrackingActive(world.getName())) {
            return;
        }
        tracker(world.getName()).record(block, originalData);
    }

    public int getTrackedBlocks(Arena arena) {
        World world = resolveWorld(arena);
        if (world == null) {
            return 0;
        }
        BlockTracker tracker = trackers.get(world.getName());
        return tracker == null ? 0 : tracker.size();
    }

    public boolean reset(Arena arena) {
        World world = resolveWorld(arena);
        if (world == null) {
            return false;
        }
        BlockTracker tracker = trackers.remove(world.getName());
        int blocks = tracker == null ? 0 : tracker.restore();
        int chests = clearChests(arena, world);
        int entities = clearEntities(arena, world);
        resetEnvironment(world);
        plugin.getLogger().info("Reset arena '" + arena.getName() + "': "
                + blocks + " block(s), " + chests + " chest(s), " + entities + " entitie(s) removed.");
        return true;
    }

    public void shutdown() {
        for (Map.Entry<String, BlockTracker> entry : trackers.entrySet()) {
            entry.getValue().restore();
        }
        trackers.clear();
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
                chest.getBlockInventory().clear();
                chest.update(true, false);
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
