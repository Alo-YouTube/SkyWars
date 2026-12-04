package de.felix.skywars.stats;

import de.felix.skywars.SkyWarsPlugin;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public class StatsManager {

    private final SkyWarsPlugin plugin;
    private final File file;
    private final Map<UUID, PlayerStats> stats = new LinkedHashMap<>();

    public StatsManager(SkyWarsPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "stats.yml");
        load();
    }

    public void load() {
        stats.clear();
        if (!file.exists()) {
            return;
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = config.getConfigurationSection("players");
        if (root == null) {
            return;
        }
        for (String key : root.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                PlayerStats playerStats = new PlayerStats(uuid, root.getString(key + ".name", key));
                playerStats.setKills(root.getInt(key + ".kills", 0));
                playerStats.setDeaths(root.getInt(key + ".deaths", 0));
                playerStats.setWins(root.getInt(key + ".wins", 0));
                playerStats.setLosses(root.getInt(key + ".losses", 0));
                playerStats.setGames(root.getInt(key + ".games", 0));
                stats.put(uuid, playerStats);
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    public void save() {
        YamlConfiguration config = new YamlConfiguration();
        for (PlayerStats playerStats : stats.values()) {
            String base = "players." + playerStats.getUuid() + ".";
            config.set(base + "name", playerStats.getName());
            config.set(base + "kills", playerStats.getKills());
            config.set(base + "deaths", playerStats.getDeaths());
            config.set(base + "wins", playerStats.getWins());
            config.set(base + "losses", playerStats.getLosses());
            config.set(base + "games", playerStats.getGames());
        }
        try {
            config.save(file);
        } catch (IOException exception) {
            plugin.getLogger().warning("Could not save stats.yml: " + exception.getMessage());
        }
    }

    public PlayerStats getOrCreate(UUID uuid, String name) {
        PlayerStats playerStats = stats.computeIfAbsent(uuid, key -> new PlayerStats(key, name == null ? key.toString() : name));
        playerStats.setName(name);
        return playerStats;
    }

    public PlayerStats get(UUID uuid) {
        return stats.get(uuid);
    }

    public PlayerStats getByName(String name) {
        if (name == null) {
            return null;
        }
        for (PlayerStats playerStats : stats.values()) {
            if (playerStats.getName().equalsIgnoreCase(name)) {
                return playerStats;
            }
        }
        return null;
    }

    public void addKill(UUID uuid, String name) {
        getOrCreate(uuid, name).setKills(getOrCreate(uuid, name).getKills() + 1);
    }

    public void addDeath(UUID uuid, String name) {
        getOrCreate(uuid, name).setDeaths(getOrCreate(uuid, name).getDeaths() + 1);
    }

    public void addWin(UUID uuid, String name) {
        getOrCreate(uuid, name).setWins(getOrCreate(uuid, name).getWins() + 1);
    }

    public void addLoss(UUID uuid, String name) {
        getOrCreate(uuid, name).setLosses(getOrCreate(uuid, name).getLosses() + 1);
    }

    public void addGame(UUID uuid, String name) {
        getOrCreate(uuid, name).setGames(getOrCreate(uuid, name).getGames() + 1);
    }
}
