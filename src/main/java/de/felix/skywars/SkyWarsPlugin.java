package de.felix.skywars;

import de.felix.skywars.arena.Arena;
import de.felix.skywars.arena.ArenaManager;
import de.felix.skywars.command.SkyWarsCommand;
import de.felix.skywars.command.StatsCommand;
import de.felix.skywars.config.Messages;
import de.felix.skywars.config.Settings;
import de.felix.skywars.game.GameManager;
import de.felix.skywars.kit.KitManager;
import de.felix.skywars.listener.GUIListener;
import de.felix.skywars.listener.GameListener;
import de.felix.skywars.listener.ResetListener;
import de.felix.skywars.loot.LootManager;
import de.felix.skywars.proxy.ProxyService;
import de.felix.skywars.scoreboard.ScoreboardManager;
import de.felix.skywars.stats.StatsManager;
import de.felix.skywars.world.ArenaResetService;
import de.felix.skywars.world.ArenaWorldService;
import de.felix.skywars.world.ChestDetectionService;
import de.felix.skywars.world.PresetService;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Locale;

public final class SkyWarsPlugin extends JavaPlugin {

    private static SkyWarsPlugin instance;

    private Settings settings;
    private Messages messages;
    private ArenaManager arenaManager;
    private ArenaWorldService arenaWorldService;
    private ChestDetectionService chestDetectionService;
    private PresetService presetService;
    private GameManager gameManager;
    private KitManager kitManager;
    private LootManager lootManager;
    private StatsManager statsManager;
    private ScoreboardManager scoreboardManager;
    private ArenaResetService arenaResetService;
    private ProxyService proxyService;
    private SkyWarsCommand skyWarsCommand;
    private StatsCommand statsCommand;
    private int autoSaveTaskId = -1;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        messages = new Messages(this);
        settings = new Settings(this);
        arenaManager = new ArenaManager(this);
        arenaWorldService = new ArenaWorldService(this);
        chestDetectionService = new ChestDetectionService(this);
        arenaManager.load();
        arenaWorldService.loadConfiguredWorlds();
        resolveArenaLocations();
        presetService = new PresetService(this);
        kitManager = new KitManager(this);
        lootManager = new LootManager(this);
        statsManager = new StatsManager(this);
        scoreboardManager = new ScoreboardManager(this);
        arenaResetService = new ArenaResetService(this);
        proxyService = new ProxyService(this);
        proxyService.refresh();
        gameManager = new GameManager(this);

        skyWarsCommand = new SkyWarsCommand(this);
        statsCommand = new StatsCommand(this);
        registerCommand("skywars", skyWarsCommand, skyWarsCommand);
        registerCommand("stats", statsCommand, null);
        registerShortcut("kit", "kit");
        registerShortcut("vote", "vote");

        Bukkit.getPluginManager().registerEvents(new GameListener(this), this);
        Bukkit.getPluginManager().registerEvents(new GUIListener(this), this);
        Bukkit.getPluginManager().registerEvents(new ResetListener(this), this);

        autoSaveTaskId = Bukkit.getScheduler().runTaskTimer(this, statsManager::save, 6000L, 6000L).getTaskId();

        getLogger().info("SkyWars enabled in " + messages.getLocale() + " mode with "
                + arenaManager.getArenas().size() + " arena(s). Proxy: "
                + (settings.isProxyEnabled() ? "on" : "off") + " (" + settings.getProxyMode() + ")");
        for (Arena arena : arenaManager.getArenas()) {
            getLogger().info("Arena '" + arena.getName() + "' world='" + arena.getWorldName()
                    + "' reset-mode=" + arena.getEffectiveResetMode(settings).name().toLowerCase(Locale.ROOT)
                    + " preset=" + presetService.hasPreset(arena));
        }
    }

    @Override
    public void onDisable() {
        if (autoSaveTaskId != -1) {
            Bukkit.getScheduler().cancelTask(autoSaveTaskId);
            autoSaveTaskId = -1;
        }
        if (gameManager != null) {
            gameManager.shutdown();
        }
        if (arenaResetService != null) {
            arenaResetService.shutdown();
        }
        if (arenaManager != null) {
            arenaManager.saveAll();
        }
        if (statsManager != null) {
            statsManager.save();
        }
        if (proxyService != null) {
            proxyService.unregister();
        }
        instance = null;
    }

    public void reloadAll() {
        if (gameManager != null) {
            gameManager.shutdown();
        }
        reloadConfig();
        messages.reload();
        settings.reload();
        proxyService.refresh();
        kitManager.reload();
        lootManager.reload();
        arenaManager.load();
        arenaWorldService.loadConfiguredWorlds();
        resolveArenaLocations();
    }

    private void resolveArenaLocations() {
        for (Arena arena : arenaManager.getArenas()) {
            arenaManager.resolveLocations(arena);
        }
    }

    private void registerCommand(String name, CommandExecutor executor, TabCompleter completer) {
        PluginCommand command = getCommand(name);
        if (command == null) {
            getLogger().warning("Command '" + name + "' is missing from plugin.yml!");
            return;
        }
        command.setExecutor(executor);
        if (completer != null) {
            command.setTabCompleter(completer);
        }
    }

    private void registerShortcut(String commandName, String subcommand) {
        PluginCommand command = getCommand(commandName);
        if (command == null) {
            getLogger().warning("Command '" + commandName + "' is missing from plugin.yml!");
            return;
        }
        command.setExecutor((sender, cmd, label, args) ->
                skyWarsCommand.onCommand(sender, cmd, label, new String[]{subcommand}));
    }

    public static SkyWarsPlugin getInstance() {
        return instance;
    }

    public Settings getSettings() {
        return settings;
    }

    public Messages getMessages() {
        return messages;
    }

    public ArenaManager getArenaManager() {
        return arenaManager;
    }

    public ArenaWorldService getArenaWorldService() {
        return arenaWorldService;
    }

    public ChestDetectionService getChestDetectionService() {
        return chestDetectionService;
    }

    public PresetService getPresetService() {
        return presetService;
    }

    public ArenaResetService getArenaResetService() {
        return arenaResetService;
    }

    public GameManager getGameManager() {
        return gameManager;
    }

    public KitManager getKitManager() {
        return kitManager;
    }

    public LootManager getLootManager() {
        return lootManager;
    }

    public StatsManager getStatsManager() {
        return statsManager;
    }

    public ScoreboardManager getScoreboardManager() {
        return scoreboardManager;
    }

    public ProxyService getProxyService() {
        return proxyService;
    }

    public StatsCommand getStatsCommand() {
        return statsCommand;
    }
}
