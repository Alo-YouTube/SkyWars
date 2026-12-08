package de.felix.skywars.world;

import de.felix.skywars.SkyWarsPlugin;
import de.felix.skywars.arena.Arena;
import de.felix.skywars.arena.ResetMode;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.WorldType;

import java.io.File;
import java.io.IOException;
import java.util.Locale;

public class ArenaWorldService {

    private static final String MARKER = "skywars-arena-world.marker";

    private final SkyWarsPlugin plugin;

    public ArenaWorldService(SkyWarsPlugin plugin) {
        this.plugin = plugin;
    }

    public String defaultWorldName(Arena arena) {
        return "skywars_" + sanitize(arena.getName());
    }

    public World getOrCreateVoidWorld(String name) {
        World loaded = Bukkit.getWorld(name);
        if (loaded != null) {
            return isMarked(loaded.getWorldFolder()) ? loaded : null;
        }
        File folder = new File(Bukkit.getWorldContainer(), name);
        if (folder.exists()) {
            if (!isMarked(folder)) {
                return null;
            }
            return load(name);
        }
        World world = createVoidWorld(name);
        if (world != null) {
            mark(world);
        }
        return world;
    }

    public World ensureWorld(Arena arena) {
        if (arena == null || arena.getWorldName() == null || arena.getWorldName().isBlank()) {
            return null;
        }
        World loaded = Bukkit.getWorld(arena.getWorldName());
        if (loaded != null) {
            return loaded;
        }
        File folder = new File(Bukkit.getWorldContainer(), arena.getWorldName());
        if (!folder.exists()) {
            return null;
        }
        return load(arena.getWorldName());
    }

    public void loadConfiguredWorlds() {
        for (Arena arena : plugin.getArenaManager().getArenas()) {
            if (arena.getEffectiveResetMode(plugin.getSettings()) == ResetMode.PRESET) {
                continue;
            }
            String worldName = arena.getWorldName();
            if (worldName == null || worldName.isBlank() || Bukkit.getWorld(worldName) != null) {
                continue;
            }
            File folder = new File(Bukkit.getWorldContainer(), worldName);
            if (folder.exists()) {
                load(worldName);
            }
        }
    }

    public boolean isManagedWorld(World world) {
        return world != null && isMarked(world.getWorldFolder());
    }

    public void markWorld(World world) {
        if (world != null) {
            mark(world);
        }
    }

    private World createVoidWorld(String name) {
        try {
            WorldCreator creator = new WorldCreator(name);
            creator.environment(World.Environment.NORMAL);
            creator.type(WorldType.FLAT);
            creator.generatorSettings("{\"layers\":[],\"biome\":\"minecraft:plains\"}");
            creator.generateStructures(false);
            World world = creator.createWorld();
            if (world != null) {
                world.setAutoSave(true);
            }
            return world;
        } catch (Exception exception) {
            plugin.getLogger().warning("Could not create arena world '" + name + "': " + exception.getMessage());
            return null;
        }
    }

    private World load(String name) {
        try {
            return new WorldCreator(name).createWorld();
        } catch (Exception exception) {
            plugin.getLogger().warning("Could not load arena world '" + name + "': " + exception.getMessage());
            return null;
        }
    }

    private boolean isMarked(File folder) {
        return folder != null && new File(folder, MARKER).exists();
    }

    private void mark(World world) {
        try {
            File marker = new File(world.getWorldFolder(), MARKER);
            File parent = marker.getParentFile();
            if (parent != null) {
                parent.mkdirs();
            }
            if (!marker.exists()) {
                marker.createNewFile();
            }
        } catch (IOException exception) {
            plugin.getLogger().warning("Could not mark arena world '" + world.getName() + "': " + exception.getMessage());
        }
    }

    private String sanitize(String input) {
        String value = input == null ? "arena" : input.toLowerCase(Locale.ROOT);
        value = value.replaceAll("[^a-z0-9_-]", "_");
        return value.isBlank() ? "arena" : value;
    }
}
