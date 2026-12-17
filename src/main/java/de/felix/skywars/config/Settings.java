package de.felix.skywars.config;

import de.felix.skywars.SkyWarsPlugin;
import de.felix.skywars.arena.ResetMode;
import de.felix.skywars.util.LocationUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.Locale;

public class Settings {

    private final SkyWarsPlugin plugin;

    private int waitingCountdown;
    private int minPlayersSolo;
    private int minPlayersDuo;
    private int maxTeams;
    private int endDelaySeconds;
    private int voidY;
    private int chestFillDelaySeconds;
    private ResetMode resetMode;
    private boolean allowBlockBreak;
    private boolean allowBlockPlace;
    private boolean allowKits;
    private boolean allowVoting;
    private boolean autoJoin;
    private boolean scoreboard;
    private boolean kitMenuOnJoin;
    private boolean applyVotes;
    private boolean autoDetectChests;
    private boolean defaultRanked;
    private int eloStart;
    private int eloKFactor;

    private Location lobbyLocation;

    private boolean proxyEnabled;
    private boolean proxyAutoDetected;
    private String proxyMode;
    private String proxyLobbyServer;
    private boolean proxySendOnGameEnd;

    public Settings(SkyWarsPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        FileConfiguration config = plugin.getConfig();
        waitingCountdown = config.getInt("settings.waiting-countdown", 30);
        minPlayersSolo = Math.max(1, config.getInt("settings.min-players-solo", 2));
        minPlayersDuo = Math.max(1, config.getInt("settings.min-players-duo", 4));
        maxTeams = Math.max(1, config.getInt("settings.max-teams", 12));
        endDelaySeconds = Math.max(1, config.getInt("settings.end-delay-seconds", 8));
        voidY = config.getInt("settings.void-y", -10);
        chestFillDelaySeconds = Math.max(0, config.getInt("settings.chest-fill-delay-seconds", 3));
        ResetMode parsedResetMode = ResetMode.parse(config.getString("settings.reset-mode", "blocks"));
        resetMode = parsedResetMode == null ? ResetMode.BLOCKS : parsedResetMode;
        allowBlockBreak = config.getBoolean("settings.allow-block-break", true);
        allowBlockPlace = config.getBoolean("settings.allow-block-place", true);
        allowKits = config.getBoolean("settings.allow-kits", true);
        allowVoting = config.getBoolean("settings.allow-voting", true);
        autoJoin = config.getBoolean("settings.auto-join", false);
        scoreboard = config.getBoolean("settings.scoreboard", true);
        kitMenuOnJoin = config.getBoolean("settings.kit-menu-on-join", false);
        applyVotes = config.getBoolean("settings.apply-votes", true);
        autoDetectChests = config.getBoolean("settings.auto-detect-chests", true);
        defaultRanked = config.getBoolean("settings.default-ranked", false);
        eloStart = Math.max(0, config.getInt("settings.elo-start", 1000));
        eloKFactor = Math.max(1, Math.min(100, config.getInt("settings.elo-k-factor", 32)));

        lobbyLocation = LocationUtil.deserialize(config.getString("lobby.location", ""));

        proxyLobbyServer = config.getString("proxy.lobby-server", "lobby");
        proxySendOnGameEnd = config.getBoolean("proxy.send-to-lobby-on-game-end", true);
        resolveProxy(config);
    }

    private void resolveProxy(FileConfiguration config) {
        String configuredMode = config.getString("proxy.mode", null);
        if (configuredMode == null) {
            configuredMode = config.getBoolean("proxy.enabled", false) ? "on" : "off";
        }
        proxyMode = configuredMode.trim().toLowerCase(Locale.ROOT);
        proxyAutoDetected = false;
        switch (proxyMode) {
            case "auto" -> {
                proxyEnabled = detectProxy();
                proxyAutoDetected = true;
            }
            case "on", "true", "yes", "proxy", "velocity", "bungee" -> {
                proxyMode = "on";
                proxyEnabled = true;
            }
            case "off", "false", "no", "local", "none" -> {
                proxyMode = "off";
                proxyEnabled = false;
            }
            default -> {
                proxyMode = "auto";
                proxyEnabled = detectProxy();
                proxyAutoDetected = true;
            }
        }
    }

    private boolean detectProxy() {
        File root = Bukkit.getWorldContainer();
        if (root == null) {
            root = new File(".");
        }
        if (detectProxyAt(root)) {
            return true;
        }
        File workingDirectory = new File(".").getAbsoluteFile();
        return !workingDirectory.equals(root.getAbsoluteFile()) && detectProxyAt(workingDirectory);
    }

    private boolean detectProxyAt(File root) {
        File paperGlobal = new File(root, "config/paper-global.yml");
        if (!paperGlobal.isFile()) {
            paperGlobal = new File(root, "paper-global.yml");
        }
        if (paperGlobal.isFile()) {
            YamlConfiguration paper = YamlConfiguration.loadConfiguration(paperGlobal);
            if (paper.getBoolean("proxies.velocity.enabled", false)) {
                return true;
            }
        }
        File spigot = new File(root, "spigot.yml");
        if (spigot.isFile()) {
            YamlConfiguration spigotConfig = YamlConfiguration.loadConfiguration(spigot);
            if (spigotConfig.getBoolean("settings.bungeecord", false)) {
                return true;
            }
        }
        return false;
    }

    public int getWaitingCountdown() {
        return waitingCountdown;
    }

    public int getMinPlayersSolo() {
        return minPlayersSolo;
    }

    public int getMinPlayersDuo() {
        return minPlayersDuo;
    }

    public int getMaxTeams() {
        return maxTeams;
    }

    public int getEndDelaySeconds() {
        return endDelaySeconds;
    }

    public int getVoidY() {
        return voidY;
    }

    public int getChestFillDelaySeconds() {
        return chestFillDelaySeconds;
    }

    public ResetMode getResetMode() {
        return resetMode;
    }

    public boolean isAllowBlockBreak() {
        return allowBlockBreak;
    }

    public boolean isAllowBlockPlace() {
        return allowBlockPlace;
    }

    public boolean isAllowKits() {
        return allowKits;
    }

    public boolean isAllowVoting() {
        return allowVoting;
    }

    public boolean isAutoJoin() {
        return autoJoin;
    }

    public boolean isScoreboard() {
        return scoreboard;
    }

    public boolean isKitMenuOnJoin() {
        return kitMenuOnJoin;
    }

    public boolean isApplyVotes() {
        return applyVotes;
    }

    public boolean isAutoDetectChests() {
        return autoDetectChests;
    }

    public boolean isDefaultRanked() {
        return defaultRanked;
    }

    public int getEloStart() {
        return eloStart;
    }

    public int getEloKFactor() {
        return eloKFactor;
    }

    public Location getLobbyLocation() {
        return lobbyLocation;
    }

    public boolean isProxyEnabled() {
        return proxyEnabled;
    }

    public String getProxyMode() {
        return proxyMode;
    }

    public boolean isProxyAutoDetected() {
        return proxyAutoDetected;
    }

    public String getProxyLobbyServer() {
        return proxyLobbyServer;
    }

    public boolean isProxySendOnGameEnd() {
        return proxySendOnGameEnd;
    }
}
