package de.felix.skywars.stats;

import de.felix.skywars.SkyWarsPlugin;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class StatsManager {

    private static final DateTimeFormatter WEEK_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;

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
                playerStats.setElo(root.getInt(key + ".elo", plugin.getSettings().getEloStart()));
                playerStats.setRankedGames(root.getInt(key + ".ranked-games", 0));
                playerStats.setWeeklyKills(root.getInt(key + ".weekly-kills", 0));
                playerStats.setWeeklyDeaths(root.getInt(key + ".weekly-deaths", 0));
                playerStats.setWeeklyWins(root.getInt(key + ".weekly-wins", 0));
                playerStats.setWeeklyLosses(root.getInt(key + ".weekly-losses", 0));
                playerStats.setWeeklyGames(root.getInt(key + ".weekly-games", 0));
                playerStats.setWeekKey(root.getString(key + ".week", null));
                ensureCurrentWeek(playerStats);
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
            config.set(base + "elo", playerStats.getElo());
            config.set(base + "ranked-games", playerStats.getRankedGames());
            config.set(base + "weekly-kills", playerStats.getWeeklyKills());
            config.set(base + "weekly-deaths", playerStats.getWeeklyDeaths());
            config.set(base + "weekly-wins", playerStats.getWeeklyWins());
            config.set(base + "weekly-losses", playerStats.getWeeklyLosses());
            config.set(base + "weekly-games", playerStats.getWeeklyGames());
            config.set(base + "week", playerStats.getWeekKey());
        }
        try {
            config.save(file);
        } catch (IOException exception) {
            plugin.getLogger().warning("Could not save stats.yml: " + exception.getMessage());
        }
    }

    public PlayerStats getOrCreate(UUID uuid, String name) {
        String week = currentWeekKey();
        PlayerStats playerStats = stats.computeIfAbsent(uuid, key -> {
            PlayerStats created = new PlayerStats(key, name == null ? key.toString() : name);
            created.setElo(plugin.getSettings().getEloStart());
            created.resetWeek(week);
            return created;
        });
        playerStats.setName(name);
        ensureCurrentWeek(playerStats);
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

    public List<PlayerStats> topByKdr(int limit) {
        List<PlayerStats> sorted = new ArrayList<>(stats.values());
        sorted.sort((a, b) -> {
            int compare = Double.compare(b.getKdrValue(), a.getKdrValue());
            if (compare != 0) {
                return compare;
            }
            compare = Integer.compare(b.getWins(), a.getWins());
            if (compare != 0) {
                return compare;
            }
            compare = Integer.compare(b.getKills(), a.getKills());
            if (compare != 0) {
                return compare;
            }
            return a.getName().compareToIgnoreCase(b.getName());
        });
        int size = Math.max(0, Math.min(limit, sorted.size()));
        return new ArrayList<>(sorted.subList(0, size));
    }

    public void addKill(UUID uuid, String name) {
        PlayerStats stats = getOrCreate(uuid, name);
        stats.setKills(stats.getKills() + 1);
        stats.setWeeklyKills(stats.getWeeklyKills() + 1);
    }

    public void addDeath(UUID uuid, String name) {
        PlayerStats stats = getOrCreate(uuid, name);
        stats.setDeaths(stats.getDeaths() + 1);
        stats.setWeeklyDeaths(stats.getWeeklyDeaths() + 1);
    }

    public void addWin(UUID uuid, String name) {
        PlayerStats stats = getOrCreate(uuid, name);
        stats.setWins(stats.getWins() + 1);
        stats.setWeeklyWins(stats.getWeeklyWins() + 1);
    }

    public void addLoss(UUID uuid, String name) {
        PlayerStats stats = getOrCreate(uuid, name);
        stats.setLosses(stats.getLosses() + 1);
        stats.setWeeklyLosses(stats.getWeeklyLosses() + 1);
    }

    public void addGame(UUID uuid, String name) {
        PlayerStats stats = getOrCreate(uuid, name);
        stats.setGames(stats.getGames() + 1);
        stats.setWeeklyGames(stats.getWeeklyGames() + 1);
    }

    public void addElo(UUID uuid, String name, int delta) {
        PlayerStats stats = getOrCreate(uuid, name);
        stats.setElo(stats.getElo() + delta);
        stats.addRankedGame();
    }

    public List<PlayerStats> rankedByElo() {
        List<PlayerStats> ranked = new ArrayList<>();
        for (PlayerStats stats : stats.values()) {
            if (stats.getRankedGames() > 0) {
                ranked.add(stats);
            }
        }
        ranked.sort((a, b) -> {
            int compare = Integer.compare(b.getElo(), a.getElo());
            if (compare != 0) {
                return compare;
            }
            compare = Integer.compare(b.getWins(), a.getWins());
            if (compare != 0) {
                return compare;
            }
            compare = Integer.compare(b.getKills(), a.getKills());
            if (compare != 0) {
                return compare;
            }
            return a.getName().compareToIgnoreCase(b.getName());
        });
        return ranked;
    }

    public List<PlayerStats> topByElo(int limit) {
        List<PlayerStats> ranked = rankedByElo();
        int size = Math.max(0, Math.min(limit, ranked.size()));
        return new ArrayList<>(ranked.subList(0, size));
    }

    public Rank rankOf(PlayerStats target) {
        if (target == null) {
            return Rank.NONE;
        }
        int position = 1;
        for (PlayerStats stats : rankedByElo()) {
            if (stats.getUuid().equals(target.getUuid())) {
                return Rank.forPosition(position);
            }
            position++;
        }
        return Rank.NONE;
    }

    public Map<UUID, Rank> rankMap() {
        Map<UUID, Rank> ranks = new LinkedHashMap<>();
        int position = 1;
        for (PlayerStats stats : rankedByElo()) {
            ranks.put(stats.getUuid(), Rank.forPosition(position));
            position++;
        }
        return ranks;
    }

    public boolean reset(UUID uuid) {
        if (uuid == null || stats.remove(uuid) == null) {
            return false;
        }
        save();
        return true;
    }

    public boolean resetByName(String name) {
        PlayerStats playerStats = getByName(name);
        return playerStats != null && reset(playerStats.getUuid());
    }

    public int resetAll() {
        int count = stats.size();
        stats.clear();
        save();
        return count;
    }

    public List<PlayerStats> topByWeeklyWins(int limit) {
        List<PlayerStats> active = new ArrayList<>();
        for (PlayerStats stats : stats.values()) {
            ensureCurrentWeek(stats);
            if (stats.getWeeklyGames() > 0) {
                active.add(stats);
            }
        }
        active.sort((a, b) -> {
            int compare = Integer.compare(b.getWeeklyWins(), a.getWeeklyWins());
            if (compare != 0) {
                return compare;
            }
            compare = Integer.compare(b.getWeeklyKills(), a.getWeeklyKills());
            if (compare != 0) {
                return compare;
            }
            compare = Double.compare(b.getWeeklyKdrValue(), a.getWeeklyKdrValue());
            if (compare != 0) {
                return compare;
            }
            return a.getName().compareToIgnoreCase(b.getName());
        });
        int size = Math.max(0, Math.min(limit, active.size()));
        return new ArrayList<>(active.subList(0, size));
    }

    private String currentWeekKey() {
        LocalDate monday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        return monday.format(WEEK_FORMAT);
    }

    private void ensureCurrentWeek(PlayerStats stats) {
        String week = currentWeekKey();
        if (!week.equals(stats.getWeekKey())) {
            stats.resetWeek(week);
        }
    }
}
