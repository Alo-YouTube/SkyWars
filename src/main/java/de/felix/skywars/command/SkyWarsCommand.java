package de.felix.skywars.command;

import de.felix.skywars.SkyWarsPlugin;
import de.felix.skywars.arena.Arena;
import de.felix.skywars.arena.GameState;
import de.felix.skywars.arena.GameType;
import de.felix.skywars.arena.ResetMode;
import de.felix.skywars.arena.TeamColor;
import de.felix.skywars.game.Game;
import de.felix.skywars.game.GameManager;
import de.felix.skywars.gui.ArenaGUI;
import de.felix.skywars.gui.JoinFeedback;
import de.felix.skywars.gui.KitGUI;
import de.felix.skywars.gui.SetupGUI;
import de.felix.skywars.gui.VoteGUI;
import de.felix.skywars.stats.StatsPrinter;
import de.felix.skywars.util.LocationUtil;
import de.felix.skywars.world.TestArenaBuilder;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class SkyWarsCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS = Arrays.asList(
            "help", "join", "leave", "list", "gui", "kit", "vote", "stats", "statsreset", "top", "topweek",
            "topelo", "elo", "ranked", "weekly", "hub", "setup", "setupgui", "setwaiting", "setspectator", "addspawn", "addchest",
            "detectchests", "settype", "setmin", "setmax", "enable", "save", "delete", "start", "setlobby", "reload",
            "testmap", "setvoid", "setserver", "setreset", "setresetmode", "setranked", "savepreset", "reset");

    private final SkyWarsPlugin plugin;

    public SkyWarsCommand(SkyWarsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            help(sender);
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "help" -> help(sender);
            case "join" -> join(sender, args);
            case "leave" -> leave(sender);
            case "list" -> list(sender);
            case "gui" -> gui(sender);
            case "kit" -> kit(sender);
            case "vote" -> vote(sender);
            case "stats" -> plugin.getStatsCommand().show(sender, args.length > 1 ? args[1] : null);
            case "statsreset" -> statsReset(sender, args);
            case "top" -> top(sender, args);
            case "topweek", "week", "weekly" -> topWeek(sender, args);
            case "topelo", "elo", "ranked" -> topElo(sender, args);
            case "hub", "lobby" -> hub(sender);
            case "setup", "setupgui" -> setup(sender, args);
            case "setwaiting" -> setWaiting(sender, args);
            case "setspectator" -> setSpectator(sender, args);
            case "addspawn" -> addSpawn(sender, args);
            case "addchest" -> addChest(sender, args);
            case "detectchests" -> detectChests(sender, args);
            case "settype" -> setType(sender, args);
            case "setmin" -> setNumber(sender, args, true);
            case "setmax" -> setNumber(sender, args, false);
            case "enable" -> toggleEnabled(sender, args);
            case "save" -> save(sender, args);
            case "delete" -> delete(sender, args);
            case "start" -> start(sender, args);
            case "setlobby" -> setLobby(sender);
            case "testmap" -> testMap(sender, args);
            case "setvoid" -> setVoid(sender, args);
            case "setserver" -> setServer(sender, args);
            case "setreset" -> setReset(sender, args);
            case "setresetmode" -> setResetMode(sender, args);
            case "setranked" -> setRanked(sender, args);
            case "savepreset" -> savePreset(sender, args);
            case "reset" -> reset(sender, args);
            case "reload" -> reload(sender);
            default -> plugin.getMessages().send(sender, "general.unknown-subcommand");
        }
        return true;
    }

    private void help(CommandSender sender) {
        sender.sendMessage(plugin.getMessages().raw("command.help-header"));
        sender.sendMessage(plugin.getMessages().raw("command.help-player"));
        sender.sendMessage(plugin.getMessages().raw("command.help-leave"));
        sender.sendMessage(plugin.getMessages().raw("command.help-kit"));
        sender.sendMessage(plugin.getMessages().raw("command.help-vote"));
        sender.sendMessage(plugin.getMessages().raw("command.help-stats"));
        sender.sendMessage(plugin.getMessages().raw("command.help-top"));
        sender.sendMessage(plugin.getMessages().raw("command.help-topweek"));
        sender.sendMessage(plugin.getMessages().raw("command.help-topelo"));
        sender.sendMessage(plugin.getMessages().raw("command.help-list"));
        sender.sendMessage(plugin.getMessages().raw("command.help-gui"));
        if (sender.hasPermission("skywars.setup")) {
            sender.sendMessage(plugin.getMessages().raw("command.help-admin"));
            sender.sendMessage(plugin.getMessages().raw("command.help-admin2"));
            sender.sendMessage(plugin.getMessages().raw("command.help-admin3"));
            sender.sendMessage(plugin.getMessages().raw("command.help-admin4"));
            sender.sendMessage(plugin.getMessages().raw("command.help-admin5"));
            sender.sendMessage(plugin.getMessages().raw("command.help-admin6"));
            sender.sendMessage(plugin.getMessages().raw("command.help-admin7"));
            sender.sendMessage(plugin.getMessages().raw("command.help-admin8"));
            sender.sendMessage(plugin.getMessages().raw("command.help-admin9"));
            sender.sendMessage(plugin.getMessages().raw("command.help-admin10"));
            sender.sendMessage(plugin.getMessages().raw("command.help-admin11"));
            sender.sendMessage(plugin.getMessages().raw("command.help-admin12"));
            sender.sendMessage(plugin.getMessages().raw("command.help-admin13"));
            sender.sendMessage(plugin.getMessages().raw("command.help-admin14"));
            sender.sendMessage(plugin.getMessages().raw("command.help-admin15"));
            sender.sendMessage(plugin.getMessages().raw("command.help-admin16"));
            sender.sendMessage(plugin.getMessages().raw("command.help-admin17"));
            sender.sendMessage(plugin.getMessages().raw("command.help-admin18"));
            sender.sendMessage(plugin.getMessages().raw("command.help-admin19"));
            sender.sendMessage(plugin.getMessages().raw("command.help-admin20"));
            sender.sendMessage(plugin.getMessages().raw("command.help-admin21"));
            sender.sendMessage(plugin.getMessages().raw("command.help-admin22"));
            sender.sendMessage(plugin.getMessages().raw("command.help-admin23"));
            sender.sendMessage(plugin.getMessages().raw("command.help-admin24"));
            sender.sendMessage(plugin.getMessages().raw("command.help-admin25"));
            sender.sendMessage(plugin.getMessages().raw("command.help-admin26"));
        }
    }

    private void top(CommandSender sender, String[] args) {
        int limit = 10;
        if (args.length > 1) {
            try {
                limit = Math.max(1, Math.min(100, Integer.parseInt(args[1])));
            } catch (NumberFormatException exception) {
                plugin.getMessages().send(sender, "setup.invalid-number", args[1]);
                return;
            }
        }
        StatsPrinter.sendTop(plugin, sender, limit);
    }

    private void topWeek(CommandSender sender, String[] args) {
        int limit = 10;
        if (args.length > 1) {
            try {
                limit = Math.max(1, Math.min(100, Integer.parseInt(args[1])));
            } catch (NumberFormatException exception) {
                plugin.getMessages().send(sender, "setup.invalid-number", args[1]);
                return;
            }
        }
        StatsPrinter.sendTopWeek(plugin, sender, limit);
    }

    private void topElo(CommandSender sender, String[] args) {
        int limit = 10;
        if (args.length > 1) {
            try {
                limit = Math.max(1, Math.min(100, Integer.parseInt(args[1])));
            } catch (NumberFormatException exception) {
                plugin.getMessages().send(sender, "setup.invalid-number", args[1]);
                return;
            }
        }
        StatsPrinter.sendTopElo(plugin, sender, limit);
    }

    private void statsReset(CommandSender sender, String[] args) {
        if (!sender.hasPermission("skywars.admin")) {
            plugin.getMessages().send(sender, "general.no-permission");
            return;
        }
        if (args.length < 2) {
            plugin.getMessages().send(sender, "statsreset.usage");
            return;
        }
        if (args[1].equalsIgnoreCase("all")) {
            int count = plugin.getStatsManager().resetAll();
            plugin.getMessages().send(sender, "statsreset.all-reset", count);
            return;
        }
        Player online = Bukkit.getPlayerExact(args[1]);
        boolean reset;
        String name;
        if (online != null) {
            name = online.getName();
            reset = plugin.getStatsManager().reset(online.getUniqueId());
        } else {
            name = args[1];
            reset = plugin.getStatsManager().resetByName(args[1]);
        }
        if (reset) {
            plugin.getMessages().send(sender, "statsreset.player-reset", name);
        } else {
            plugin.getMessages().send(sender, "statsreset.player-not-found", args[1]);
        }
    }

    private void join(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.getMessages().send(sender, "general.player-only");
            return;
        }
        if (!player.hasPermission("skywars.use")) {
            plugin.getMessages().send(player, "general.no-permission");
            return;
        }
        if (args.length > 1) {
            Arena arena = plugin.getArenaManager().get(args[1]);
            if (arena == null) {
                plugin.getMessages().send(player, "general.arena-not-found", args[1]);
                return;
            }
            GameManager.JoinResult result = plugin.getGameManager().join(player, arena);
            JoinFeedback.send(plugin, player, result, arena);
            return;
        }
        GameManager.JoinResult result = plugin.getGameManager().joinBest(player);
        switch (result) {
            case SUCCESS -> {
            }
            case ALREADY_IN_GAME -> plugin.getMessages().send(player, "general.already-in-game");
            case NO_ARENA -> plugin.getMessages().send(player, "general.no-arena");
            default -> plugin.getMessages().send(player, "general.no-arena");
        }
    }

    private void leave(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            plugin.getMessages().send(sender, "general.player-only");
            return;
        }
        if (!plugin.getGameManager().leave(player, true)) {
            plugin.getMessages().send(player, "general.not-in-game");
        }
    }

    private void gui(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            plugin.getMessages().send(sender, "general.player-only");
            return;
        }
        new ArenaGUI(plugin).open(player);
    }

    private void kit(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            plugin.getMessages().send(sender, "general.player-only");
            return;
        }
        if (!plugin.getSettings().isAllowKits()) {
            plugin.getMessages().send(player, "kit.disabled");
            return;
        }
        Game game = plugin.getGameManager().getGame(player);
        if (game == null) {
            plugin.getMessages().send(player, "general.not-in-game");
            return;
        }
        if (game.getState() != GameState.WAITING && game.getState() != GameState.STARTING) {
            plugin.getMessages().send(player, "kit.not-in-waiting");
            return;
        }
        new KitGUI(plugin, game, player).open(player);
    }

    private void vote(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            plugin.getMessages().send(sender, "general.player-only");
            return;
        }
        if (!plugin.getSettings().isAllowVoting()) {
            plugin.getMessages().send(player, "vote.disabled");
            return;
        }
        Game game = plugin.getGameManager().getGame(player);
        if (game == null) {
            plugin.getMessages().send(player, "general.not-in-game");
            return;
        }
        if (game.getState() != GameState.WAITING && game.getState() != GameState.STARTING) {
            plugin.getMessages().send(player, "vote.not-in-waiting");
            return;
        }
        new VoteGUI(plugin, game, player).open(player);
    }

    private void hub(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            plugin.getMessages().send(sender, "general.player-only");
            return;
        }
        Game game = plugin.getGameManager().getGame(player);
        if (game != null) {
            plugin.getGameManager().leave(player, true);
            return;
        }
        if (plugin.getSettings().isProxyEnabled()) {
            if (plugin.getProxyService().sendToLobby(player)) {
                plugin.getMessages().send(player, "proxy.sent");
                return;
            }
            plugin.getMessages().send(player, "proxy.unavailable");
        }
        if (plugin.getSettings().getLobbyLocation() != null) {
            player.teleport(plugin.getSettings().getLobbyLocation());
        } else {
            plugin.getMessages().send(player, "game.lobby-missing");
        }
    }

    private void list(CommandSender sender) {
        sender.sendMessage(plugin.getMessages().raw("command.list-header"));
        if (plugin.getArenaManager().getArenas().isEmpty()) {
            sender.sendMessage(plugin.getMessages().raw("command.list-none"));
            return;
        }
        for (Arena arena : plugin.getArenaManager().getArenas()) {
            Game game = plugin.getGameManager().getGame(arena);
            int online = game == null ? 0 : game.getOnlinePlayerCount();
            int max = arena.getEffectiveMaxPlayers(plugin.getSettings());
            String status;
            if (arena.hasServer() && plugin.getSettings().isProxyEnabled()) {
                status = plugin.getMessages().raw("status.remote", arena.getServer());
            } else if (!arena.isEnabled()) {
                status = plugin.getMessages().raw("status.disabled");
            } else if (game != null) {
                status = plugin.getMessages().raw(game.getState().getMessageKey());
            } else {
                status = plugin.getMessages().raw("status.waiting");
            }
            sender.sendMessage(plugin.getMessages().raw("command.list-entry",
                    arena.getName() + (arena.isEffectiveRanked(plugin.getSettings()) ? " &d[Ranked]" : ""),
                    arena.getType().getDisplay(plugin.getMessages().getLocale()), online, max, status));
        }
    }

    private boolean requireSetup(CommandSender sender) {
        if (!sender.hasPermission("skywars.setup")) {
            plugin.getMessages().send(sender, "general.no-permission");
            return false;
        }
        if (!(sender instanceof Player)) {
            plugin.getMessages().send(sender, "general.player-only");
            return false;
        }
        return true;
    }

    private Arena arenaOrError(CommandSender sender, String name) {
        Arena arena = plugin.getArenaManager().get(name);
        if (arena == null) {
            plugin.getMessages().send(sender, "general.arena-not-found", name);
        }
        return arena;
    }

    private void setup(CommandSender sender, String[] args) {
        if (!requireSetup(sender)) {
            return;
        }
        if (args.length < 2) {
            plugin.getMessages().send(sender, "setup.setupgui-needs-arena");
            return;
        }
        Player player = (Player) sender;
        Arena arena = plugin.getArenaManager().get(args[1]);
        if (arena == null) {
            arena = plugin.getArenaManager().create(args[1], player.getWorld().getName());
            plugin.getMessages().send(player, "setup.created", arena.getName());
        }
        new SetupGUI(plugin, arena).open(player);
    }

    private void setWaiting(CommandSender sender, String[] args) {
        if (!requireSetup(sender)) {
            return;
        }
        if (args.length < 2) {
            plugin.getMessages().send(sender, "general.usage");
            return;
        }
        Player player = (Player) sender;
        Arena arena = arenaOrError(sender, args[1]);
        if (arena == null) {
            return;
        }
        arena.setWaitingSpawn(player.getLocation().clone());
        arena.setWorldName(player.getWorld().getName());
        plugin.getArenaManager().save(arena);
        plugin.getMessages().send(player, "setup.waiting-set");
    }

    private void setSpectator(CommandSender sender, String[] args) {
        if (!requireSetup(sender)) {
            return;
        }
        if (args.length < 2) {
            plugin.getMessages().send(sender, "general.usage");
            return;
        }
        Player player = (Player) sender;
        Arena arena = arenaOrError(sender, args[1]);
        if (arena == null) {
            return;
        }
        arena.setSpectatorSpawn(player.getLocation().clone());
        plugin.getArenaManager().save(arena);
        plugin.getMessages().send(player, "setup.spectator-set");
    }

    private void addSpawn(CommandSender sender, String[] args) {
        if (!requireSetup(sender)) {
            return;
        }
        if (args.length < 3) {
            plugin.getMessages().send(sender, "general.usage");
            return;
        }
        Player player = (Player) sender;
        Arena arena = arenaOrError(sender, args[1]);
        if (arena == null) {
            return;
        }
        TeamColor team = TeamColor.parse(args[2]);
        if (team == null) {
            plugin.getMessages().send(player, "setup.invalid-team", args[2]);
            return;
        }
        arena.addSpawn(team, player.getLocation().clone());
        plugin.getArenaManager().save(arena);
        plugin.getMessages().send(player, "setup.spawn-set", team.getColoredName(plugin.getMessages().getLocale()),
                arena.getSpawnCount(team));
    }

    private void addChest(CommandSender sender, String[] args) {
        if (!requireSetup(sender)) {
            return;
        }
        if (args.length < 2) {
            plugin.getMessages().send(sender, "general.usage");
            return;
        }
        Player player = (Player) sender;
        Arena arena = arenaOrError(sender, args[1]);
        if (arena == null) {
            return;
        }
        Block target = player.getTargetBlockExact(6);
        Block block = null;
        if (target != null && isChest(target.getType())) {
            block = target;
        }
        if (block == null) {
            Block below = player.getLocation().subtract(0, 1, 0).getBlock();
            if (isChest(below.getType())) {
                block = below;
            }
        }
        if (block == null) {
            plugin.getMessages().send(player, "setup.chest-required");
            return;
        }
        arena.addChest(block.getLocation());
        plugin.getArenaManager().save(arena);
        plugin.getMessages().send(player, "setup.chest-added", arena.getChests().size());
    }

    private void detectChests(CommandSender sender, String[] args) {
        if (!requireSetup(sender)) {
            return;
        }
        if (args.length < 2) {
            plugin.getMessages().send(sender, "general.usage");
            return;
        }
        Arena arena = arenaOrError(sender, args[1]);
        if (arena == null) {
            return;
        }
        plugin.getChestDetectionService().detect(arena, added -> {
            if (added < 0) {
                plugin.getMessages().send(sender, "setup.chest-detect-no-world", arena.getName());
                return;
            }
            plugin.getArenaManager().save(arena);
            plugin.getMessages().send(sender, "setup.chests-detected", added, arena.getChests().size());
        });
    }

    private boolean isChest(Material material) {
        return material == Material.CHEST || material == Material.TRAPPED_CHEST;
    }

    private void setType(CommandSender sender, String[] args) {
        if (!requireSetup(sender)) {
            return;
        }
        if (args.length < 3) {
            plugin.getMessages().send(sender, "general.usage");
            return;
        }
        Arena arena = arenaOrError(sender, args[1]);
        if (arena == null) {
            return;
        }
        GameType type = GameType.parse(args[2]);
        if (type == null) {
            plugin.getMessages().send(sender, "setup.invalid-number", args[2]);
            return;
        }
        arena.setType(type);
        plugin.getArenaManager().save(arena);
        plugin.getMessages().send(sender, "setup.type-set", arena.getName(), type.getDisplay(plugin.getMessages().getLocale()));
    }

    private void setNumber(CommandSender sender, String[] args, boolean min) {
        if (!requireSetup(sender)) {
            return;
        }
        if (args.length < 3) {
            plugin.getMessages().send(sender, "general.usage");
            return;
        }
        Arena arena = arenaOrError(sender, args[1]);
        if (arena == null) {
            return;
        }
        int value;
        try {
            value = Integer.parseInt(args[2]);
        } catch (NumberFormatException exception) {
            plugin.getMessages().send(sender, "setup.invalid-number", args[2]);
            return;
        }
        if (min) {
            arena.setMinPlayers(value);
            plugin.getMessages().send(sender, "setup.min-set", arena.getMinPlayers());
        } else {
            arena.setMaxTeams(value);
            plugin.getMessages().send(sender, "setup.max-set", arena.getMaxTeams());
        }
        plugin.getArenaManager().save(arena);
    }

    private void toggleEnabled(CommandSender sender, String[] args) {
        if (!requireSetup(sender)) {
            return;
        }
        if (args.length < 2) {
            plugin.getMessages().send(sender, "general.usage");
            return;
        }
        Arena arena = arenaOrError(sender, args[1]);
        if (arena == null) {
            return;
        }
        if (args.length >= 3) {
            arena.setEnabled(Boolean.parseBoolean(args[2]));
        } else {
            arena.setEnabled(!arena.isEnabled());
        }
        plugin.getArenaManager().save(arena);
        plugin.getMessages().send(sender, arena.isEnabled() ? "setup.enabled" : "setup.disabled", arena.getName());
    }

    private void save(CommandSender sender, String[] args) {
        if (!requireSetup(sender)) {
            return;
        }
        if (args.length < 2) {
            plugin.getMessages().send(sender, "general.usage");
            return;
        }
        Arena arena = arenaOrError(sender, args[1]);
        if (arena == null) {
            return;
        }
        if (plugin.getSettings().isAutoDetectChests()) {
            plugin.getChestDetectionService().detect(arena, added -> {
                if (added > 0) {
                    plugin.getMessages().send(sender, "setup.chests-detected", added, arena.getChests().size());
                }
                plugin.getArenaManager().save(arena);
                plugin.getMessages().send(sender, "setup.saved", arena.getName());
            });
            return;
        }
        plugin.getArenaManager().save(arena);
        plugin.getMessages().send(sender, "setup.saved", arena.getName());
    }

    private void delete(CommandSender sender, String[] args) {
        if (!requireSetup(sender)) {
            return;
        }
        if (args.length < 2) {
            plugin.getMessages().send(sender, "general.usage");
            return;
        }
        Arena arena = arenaOrError(sender, args[1]);
        if (arena == null) {
            return;
        }
        if (plugin.getGameManager().getGame(arena) != null) {
            plugin.getMessages().send(sender, "general.game-running", arena.getName());
            return;
        }
        plugin.getArenaManager().delete(arena.getName());
        plugin.getMessages().send(sender, "setup.deleted", arena.getName());
    }

    private void start(CommandSender sender, String[] args) {
        if (!requireSetup(sender)) {
            return;
        }
        if (args.length < 2) {
            plugin.getMessages().send(sender, "general.usage");
            return;
        }
        Arena arena = arenaOrError(sender, args[1]);
        if (arena == null) {
            return;
        }
        Game game = plugin.getGameManager().getGame(arena);
        if (game == null) {
            plugin.getMessages().send(sender, "general.arena-not-ready", arena.getName());
            return;
        }
        game.forceStart(sender instanceof Player player ? player : null);
    }

    private void testMap(CommandSender sender, String[] args) {
        if (!requireSetup(sender)) {
            return;
        }
        if (args.length < 2) {
            plugin.getMessages().send(sender, "general.usage");
            return;
        }
        Player player = (Player) sender;
        boolean created = false;
        Arena arena = plugin.getArenaManager().get(args[1]);
        if (arena == null) {
            arena = plugin.getArenaManager().create(args[1], "");
            created = true;
        }
        String worldName = args.length >= 3 ? args[2] : plugin.getArenaWorldService().defaultWorldName(arena);
        World world = plugin.getArenaWorldService().getOrCreateVoidWorld(worldName);
        if (world == null) {
            if (created) {
                plugin.getArenaManager().delete(arena.getName());
            }
            plugin.getMessages().send(player, "setup.world-conflict", worldName, arena.getName());
            return;
        }
        Location waiting = TestArenaBuilder.build(plugin, arena, world);
        player.teleport(waiting);
        plugin.getMessages().send(player, "setup.testmap-created", arena.getName());
    }

    private void setServer(CommandSender sender, String[] args) {
        if (!requireSetup(sender)) {
            return;
        }
        if (args.length < 3) {
            plugin.getMessages().send(sender, "general.usage");
            return;
        }
        Arena arena = arenaOrError(sender, args[1]);
        if (arena == null) {
            return;
        }
        String server = args[2].equalsIgnoreCase("-") || args[2].equalsIgnoreCase("local") ? "" : args[2];
        arena.setServer(server);
        plugin.getArenaManager().save(arena);
        plugin.getMessages().send(sender, "setup.server-set", arena.getName(),
                server.isEmpty() ? "local" : server);
    }

    private void setReset(CommandSender sender, String[] args) {
        if (!requireSetup(sender)) {
            return;
        }
        if (args.length < 3) {
            plugin.getMessages().send(sender, "general.usage");
            return;
        }
        Arena arena = arenaOrError(sender, args[1]);
        if (arena == null) {
            return;
        }
        boolean value = Boolean.parseBoolean(args[2]);
        arena.setResetMode(value ? ResetMode.BLOCKS : ResetMode.OFF);
        plugin.getArenaManager().save(arena);
        plugin.getMessages().send(sender, "setup.reset-set", arena.getName(), value ? "on" : "off");
    }

    private void setResetMode(CommandSender sender, String[] args) {
        if (!requireSetup(sender)) {
            return;
        }
        if (args.length < 3) {
            plugin.getMessages().send(sender, "general.usage");
            return;
        }
        Arena arena = arenaOrError(sender, args[1]);
        if (arena == null) {
            return;
        }
        ResetMode mode;
        if (args[2].equalsIgnoreCase("default")) {
            mode = null;
        } else {
            mode = ResetMode.parse(args[2]);
            if (mode == null) {
                plugin.getMessages().send(sender, "setup.resetmode-invalid", args[2]);
                return;
            }
        }
        arena.setResetMode(mode);
        plugin.getArenaManager().save(arena);
        plugin.getMessages().send(sender, "setup.resetmode-set", arena.getName(),
                mode == null ? "default" : mode.getConfigValue());
    }

    private void setRanked(CommandSender sender, String[] args) {
        if (!requireSetup(sender)) {
            return;
        }
        if (args.length < 3) {
            plugin.getMessages().send(sender, "general.usage");
            return;
        }
        Arena arena = arenaOrError(sender, args[1]);
        if (arena == null) {
            return;
        }
        Boolean value;
        if (args[2].equalsIgnoreCase("default")) {
            value = null;
        } else if (args[2].equalsIgnoreCase("true") || args[2].equalsIgnoreCase("on")) {
            value = true;
        } else if (args[2].equalsIgnoreCase("false") || args[2].equalsIgnoreCase("off")) {
            value = false;
        } else {
            plugin.getMessages().send(sender, "setup.ranked-invalid", args[2]);
            return;
        }
        arena.setRanked(value);
        plugin.getArenaManager().save(arena);
        plugin.getMessages().send(sender, "setup.ranked-set", arena.getName(),
                value == null ? "default" : (value ? "Ranked" : "Unranked"));
    }

    private void savePreset(CommandSender sender, String[] args) {
        if (!requireSetup(sender)) {
            return;
        }
        if (args.length < 2) {
            plugin.getMessages().send(sender, "general.usage");
            return;
        }
        Arena arena = arenaOrError(sender, args[1]);
        if (arena == null) {
            return;
        }
        Game game = plugin.getGameManager().getGame(arena);
        if (game != null && (game.getState() == GameState.RUNNING || game.getState() == GameState.ENDING)) {
            plugin.getMessages().send(sender, "setup.preset-save-running", arena.getName());
            return;
        }
        if (plugin.getPresetService().savePreset(arena)) {
            plugin.getMessages().send(sender, "setup.preset-saved", arena.getName());
        } else {
            plugin.getMessages().send(sender, "setup.preset-save-failed", arena.getName());
        }
    }

    private void reset(CommandSender sender, String[] args) {
        if (!requireSetup(sender)) {
            return;
        }
        if (args.length < 2) {
            plugin.getMessages().send(sender, "general.usage");
            return;
        }
        Arena arena = arenaOrError(sender, args[1]);
        if (arena == null) {
            return;
        }
        Game game = plugin.getGameManager().getGame(arena);
        if (game != null && (game.getState() == GameState.RUNNING || game.getState() == GameState.ENDING)) {
            plugin.getMessages().send(sender, "setup.reset-running", arena.getName());
            return;
        }
        if (arena.getEffectiveResetMode(plugin.getSettings()) == ResetMode.PRESET) {
            if (!plugin.getPresetService().hasPreset(arena)) {
                plugin.getMessages().send(sender, "setup.preset-missing", arena.getName());
                return;
            }
            if (plugin.getPresetService().regenerate(arena) != null) {
                plugin.getMessages().send(sender, "setup.reset-done", arena.getName());
                teleportToArenaSpawn(sender, arena, true);
            } else {
                plugin.getMessages().send(sender, "general.arena-not-ready", arena.getName());
            }
            return;
        }
        if (plugin.getArenaResetService().reset(arena)) {
            plugin.getMessages().send(sender, "setup.reset-done", arena.getName());
            teleportToArenaSpawn(sender, arena, false);
        } else {
            plugin.getMessages().send(sender, "general.arena-not-ready", arena.getName());
        }
    }

    private void teleportToArenaSpawn(CommandSender sender, Arena arena, boolean force) {
        if (!(sender instanceof Player player)) {
            return;
        }
        Location waiting = arena.getWaitingSpawn();
        if (waiting == null || waiting.getWorld() == null) {
            return;
        }
        if (!force && !player.getWorld().equals(waiting.getWorld())) {
            return;
        }
        player.teleport(waiting);
    }

    private void setVoid(CommandSender sender, String[] args) {
        if (!requireSetup(sender)) {
            return;
        }
        if (args.length < 3) {
            plugin.getMessages().send(sender, "general.usage");
            return;
        }
        Arena arena = arenaOrError(sender, args[1]);
        if (arena == null) {
            return;
        }
        int value;
        try {
            value = Integer.parseInt(args[2]);
        } catch (NumberFormatException exception) {
            plugin.getMessages().send(sender, "setup.invalid-number", args[2]);
            return;
        }
        arena.setVoidY(value);
        plugin.getArenaManager().save(arena);
        plugin.getMessages().send(sender, "setup.void-set", arena.getName(), value);
    }

    private void setLobby(CommandSender sender) {        if (!requireSetup(sender)) {
            return;
        }
        Player player = (Player) sender;
        plugin.getConfig().set("lobby.location", LocationUtil.serialize(player.getLocation()));
        plugin.saveConfig();
        plugin.getSettings().reload();
        plugin.getMessages().send(player, "setup.setlobby");
    }

    private void reload(CommandSender sender) {
        if (!sender.hasPermission("skywars.admin")) {
            plugin.getMessages().send(sender, "general.no-permission");
            return;
        }
        plugin.reloadAll();
        plugin.getMessages().send(sender, "general.reloaded");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> result = new ArrayList<>();
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            for (String sub : SUBCOMMANDS) {
                if (sub.startsWith(prefix)) {
                    result.add(sub);
                }
            }
            return result;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (args.length == 2) {
            String prefix = args[1].toLowerCase(Locale.ROOT);
            switch (sub) {
                case "join", "setup", "setupgui", "setwaiting", "setspectator", "addspawn",
                        "addchest", "detectchests", "settype", "setmin", "setmax", "enable", "save", "delete", "start",
                        "testmap", "setvoid", "setserver", "setreset", "setresetmode", "setranked", "savepreset", "reset" -> {
                    for (Arena arena : plugin.getArenaManager().getArenas()) {
                        if (arena.getName().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                            result.add(arena.getName());
                        }
                    }
                }
                case "stats" -> {
                    for (Player player : Bukkit.getOnlinePlayers()) {
                        if (player.getName().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                            result.add(player.getName());
                        }
                    }
                }
                case "statsreset" -> {
                    if ("all".startsWith(prefix)) {
                        result.add("all");
                    }
                    for (Player player : Bukkit.getOnlinePlayers()) {
                        if (player.getName().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                            result.add(player.getName());
                        }
                    }
                }
                default -> {
                }
            }
            return result;
        }
        if (args.length == 3) {
            String prefix = args[2].toLowerCase(Locale.ROOT);
            if (sub.equals("addspawn")) {
                for (TeamColor team : TeamColor.values()) {
                    if (team.name().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                        result.add(team.name().toLowerCase(Locale.ROOT));
                    }
                }
            } else if (sub.equals("settype")) {
                for (GameType type : GameType.values()) {
                    if (type.name().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                        result.add(type.name().toLowerCase(Locale.ROOT));
                    }
                }
            } else if (sub.equals("enable")) {
                for (String option : Arrays.asList("true", "false")) {
                    if (option.startsWith(prefix)) {
                        result.add(option);
                    }
                }
            } else if (sub.equals("setreset")) {
                for (String option : Arrays.asList("true", "false")) {
                    if (option.startsWith(prefix)) {
                        result.add(option);
                    }
                }
            } else if (sub.equals("setresetmode")) {
                for (String option : Arrays.asList("preset", "blocks", "off", "default")) {
                    if (option.startsWith(prefix)) {
                        result.add(option);
                    }
                }
            } else if (sub.equals("setranked")) {
                for (String option : Arrays.asList("true", "false", "default")) {
                    if (option.startsWith(prefix)) {
                        result.add(option);
                    }
                }
            } else if (sub.equals("setserver")) {
                if ("-".startsWith(prefix)) {
                    result.add("-");
                }
            }
        }
        return result;
    }
}
