package de.felix.skywars.arena;

import de.felix.skywars.SkyWarsPlugin;
import de.felix.skywars.util.LocationUtil;
import de.felix.skywars.world.ChestDetectionService;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ArenaManager {

    private final SkyWarsPlugin plugin;
    private final File file;
    private final Map<String, Arena> arenas = new LinkedHashMap<>();

    public ArenaManager(SkyWarsPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "arenas.yml");
        load();
    }

    public void load() {
        arenas.clear();
        if (!file.exists()) {
            return;
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = config.getConfigurationSection("arenas");
        if (root == null) {
            return;
        }
        for (String key : root.getKeys(false)) {
            ConfigurationSection section = root.getConfigurationSection(key);
            if (section == null) {
                continue;
            }
            Arena arena = new Arena(key, section.getString("world", "world"));
            GameType type = GameType.parse(section.getString("type", "SOLO"));
            arena.setType(type == null ? GameType.SOLO : type);
            arena.setEnabled(section.getBoolean("enabled", false));
            arena.setSetup(section.getBoolean("setup", false));
            arena.setMinPlayers(section.getInt("min-players", 0));
            arena.setMaxTeams(section.getInt("max-teams", 0));
            arena.setVoidY(section.getInt("void-y", 0));
            arena.setResetMode(readResetMode(section));
            arena.setRanked(readRanked(section));
            arena.setServer(section.getString("server", ""));
            applyLocations(arena, section);
            arenas.put(key.toLowerCase(Locale.ROOT), arena);
        }
    }

    /**
     * Re-reads the stored spawn/chest locations for an arena. This is needed after
     * its world has been loaded (or recreated), because locations can only be
     * deserialized once the referenced world exists.
     */
    public void resolveLocations(Arena arena) {
        if (arena == null || !file.exists()) {
            return;
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection section = config.getConfigurationSection("arenas." + arena.getName());
        if (section == null) {
            return;
        }
        applyLocations(arena, section);
    }

    private void applyLocations(Arena arena, ConfigurationSection section) {
        arena.clearSpawns();
        arena.clearChests();
        arena.setWaitingSpawn(LocationUtil.deserialize(section.getString("waiting", "")));
        arena.setSpectatorSpawn(LocationUtil.deserialize(section.getString("spectator", "")));

        ConfigurationSection spawns = section.getConfigurationSection("team-spawns");
        if (spawns != null) {
            for (String teamKey : spawns.getKeys(false)) {
                TeamColor team = TeamColor.parse(teamKey);
                if (team == null) {
                    continue;
                }
                for (String raw : spawns.getStringList(teamKey)) {
                    Location location = LocationUtil.deserialize(raw);
                    if (location != null) {
                        arena.addSpawn(team, location);
                    }
                }
            }
        }
        for (String raw : section.getStringList("chests")) {
            Location location = LocationUtil.deserialize(raw);
            if (location != null) {
                arena.addChest(location);
            }
        }
    }

    private ResetMode readResetMode(ConfigurationSection section) {
        if (section.contains("reset-mode")) {
            String raw = section.getString("reset-mode", "default");
            if (raw == null || raw.isBlank() || raw.equalsIgnoreCase("default")) {
                return null;
            }
            return ResetMode.parse(raw);
        }
        if (section.contains("reset")) {
            // Legacy boolean: "true" means classic block reset. "false" was the old
            // default even for arenas that were never configured, so it must not
            // force OFF - inherit the global default instead.
            return section.getBoolean("reset", false) ? ResetMode.BLOCKS : null;
        }
        return null;
    }

    private Boolean readRanked(ConfigurationSection section) {
        if (!section.contains("ranked")) {
            return null;
        }
        String raw = section.getString("ranked", "default");
        if (raw == null || raw.isBlank() || raw.equalsIgnoreCase("default")) {
            return null;
        }
        return Boolean.parseBoolean(raw);
    }

    public void saveAll() {
        // Start from the file so arenas with an unloaded world keep their stored locations.
        YamlConfiguration config = file.exists() ? YamlConfiguration.loadConfiguration(file) : new YamlConfiguration();
        for (Arena arena : arenas.values()) {
            writeArena(config, arena);
        }
        try {
            config.save(file);
        } catch (IOException exception) {
            plugin.getLogger().warning("Could not save arenas.yml: " + exception.getMessage());
        }
    }

    public void save(Arena arena) {
        YamlConfiguration config = file.exists() ? YamlConfiguration.loadConfiguration(file) : new YamlConfiguration();
        writeArena(config, arena);
        try {
            config.save(file);
        } catch (IOException exception) {
            plugin.getLogger().warning("Could not save arenas.yml: " + exception.getMessage());
        }
    }

    private void writeArena(YamlConfiguration config, Arena arena) {
        String base = "arenas." + arena.getName() + ".";
        config.set(base + "world", arena.getWorldName());
        config.set(base + "type", arena.getType().name());
        config.set(base + "enabled", arena.isEnabled());
        config.set(base + "setup", arena.isSetup());
        config.set(base + "min-players", arena.getMinPlayers());
        config.set(base + "max-teams", arena.getMaxTeams());
        config.set(base + "void-y", arena.getVoidY());
        config.set(base + "reset-mode", arena.getResetMode() == null ? "default" : arena.getResetMode().getConfigValue());
        config.set(base + "reset", arena.getResetMode() == ResetMode.BLOCKS);
        config.set(base + "ranked", arena.getRanked() == null ? "default" : arena.getRanked());
        config.set(base + "server", arena.getServer());
        if (!isWorldLoaded(arena)) {
            // Locations cannot be resolved without their world (preset worlds are deleted
            // after every round), so the in-memory lists are empty or stale. Writing them
            // would wipe the chests and spawns stored in arenas.yml.
            return;
        }
        config.set(base + "team-spawns", null);
        config.set(base + "waiting", LocationUtil.serialize(arena.getWaitingSpawn()));
        config.set(base + "spectator", LocationUtil.serialize(arena.getSpectatorSpawn()));

        String spawnBase = base + "team-spawns.";
        for (Map.Entry<TeamColor, List<org.bukkit.Location>> entry : arena.getTeamSpawns().entrySet()) {
            if (entry.getValue().isEmpty()) {
                continue;
            }
            List<String> serialized = new ArrayList<>();
            for (org.bukkit.Location location : entry.getValue()) {
                serialized.add(LocationUtil.serialize(location));
            }
            config.set(spawnBase + entry.getKey().name(), serialized);
        }

        List<String> chests = new ArrayList<>();
        for (org.bukkit.Location location : arena.getChests()) {
            chests.add(LocationUtil.serialize(location));
        }
        config.set(base + "chests", chests);
    }

    public Arena get(String name) {
        return name == null ? null : arenas.get(name.toLowerCase(Locale.ROOT));
    }

    public Arena create(String name, String worldName) {
        Arena arena = new Arena(name, worldName);
        arena.setSetup(true);
        arenas.put(name.toLowerCase(Locale.ROOT), arena);
        save(arena);
        return arena;
    }

    public Arena createOrGet(String name, String worldName) {
        Arena existing = get(name);
        if (existing != null) {
            return existing;
        }
        return create(name, worldName);
    }

    public boolean delete(String name) {
        Arena removed = arenas.remove(name.toLowerCase(Locale.ROOT));
        if (removed == null) {
            return false;
        }
        YamlConfiguration config = file.exists() ? YamlConfiguration.loadConfiguration(file) : new YamlConfiguration();
        config.set("arenas." + removed.getName(), null);
        try {
            config.save(file);
        } catch (IOException exception) {
            plugin.getLogger().warning("Could not save arenas.yml: " + exception.getMessage());
        }
        return true;
    }

    public Collection<Arena> getArenas() {
        return arenas.values();
    }

    public List<Arena> getPlayableArenas() {
        List<Arena> result = new ArrayList<>();
        for (Arena arena : arenas.values()) {
            if (isPlayable(arena)) {
                result.add(arena);
            }
        }
        return result;
    }

    public boolean isPlayable(Arena arena) {
        if (arena.isReady()) {
            return true;
        }
        if (!arena.isEnabled()) {
            return false;
        }
        if (arena.hasServer() && plugin.getSettings().isProxyEnabled()) {
            return true;
        }
        // A preset arena has no world (and so no resolved chests/spawns) between rounds and
        // after a restart. The world is rebuilt on join, which then checks readiness itself.
        return !isWorldLoaded(arena)
                && arena.getEffectiveResetMode(plugin.getSettings()) == ResetMode.PRESET
                && plugin.getPresetService().hasPreset(arena);
    }

    private boolean isWorldLoaded(Arena arena) {
        String world = arena.getWorldName();
        return world == null || world.isBlank() || Bukkit.getWorld(world) != null;
    }

    /**
     * The "save" action of the setup: syncs the chest list with the map, stores the
     * arena, creates a missing preset for a preset arena and reports what is still missing.
     */
    public void saveSetup(Arena arena, CommandSender sender) {
        if (plugin.getSettings().isAutoDetectChests()) {
            plugin.getChestDetectionService().detect(arena, result -> {
                if (result == null || result.changed()) {
                    sendChestResult(sender, arena, result);
                }
                finishSetup(arena, sender);
            });
        } else {
            finishSetup(arena, sender);
        }
    }

    public void sendChestResult(CommandSender sender, Arena arena, ChestDetectionService.Result result) {
        if (result == null) {
            plugin.getMessages().send(sender, "setup.chest-detect-no-world", arena.getName());
        } else if (result.removed() > 0) {
            plugin.getMessages().send(sender, "setup.chests-synced", result.added(), result.removed(),
                    arena.getChests().size());
        } else {
            plugin.getMessages().send(sender, "setup.chests-detected", result.added(), arena.getChests().size());
        }
    }

    private void finishSetup(Arena arena, CommandSender sender) {
        save(arena);
        plugin.getMessages().send(sender, "setup.saved", arena.getName());
        if (arena.getEffectiveResetMode(plugin.getSettings()) == ResetMode.PRESET && isWorldLoaded(arena)
                && plugin.getGameManager().getGame(arena) == null) {
            if (plugin.getPresetService().hasPreset(arena)) {
                // Never overwrite the master copy implicitly: the loaded world may be a played map.
                plugin.getMessages().send(sender, "setup.preset-hint", arena.getName());
            } else {
                // Without a preset the arena would never be reset.
                plugin.getMessages().send(sender, plugin.getPresetService().savePreset(arena)
                        ? "setup.preset-saved" : "setup.preset-save-failed", arena.getName());
            }
        }
        if (!isPlayable(arena)) {
            plugin.getMessages().send(sender, "setup.not-ready", arena.getName(),
                    String.join(", ", arena.getMissingSetupParts()));
        }
    }
}
