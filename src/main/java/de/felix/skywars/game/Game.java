package de.felix.skywars.game;

import de.felix.skywars.SkyWarsPlugin;
import de.felix.skywars.arena.Arena;
import de.felix.skywars.arena.GameState;
import de.felix.skywars.arena.ResetMode;
import de.felix.skywars.arena.TeamColor;
import de.felix.skywars.config.Settings;
import de.felix.skywars.gui.KitGUI;
import de.felix.skywars.kit.Kit;
import de.felix.skywars.stats.PlayerStats;
import de.felix.skywars.util.ItemBuilder;
import de.felix.skywars.util.TimeUtil;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;

public class Game {

    private final SkyWarsPlugin plugin;
    private final Arena arena;
    private final Map<UUID, SWPlayer> players = new LinkedHashMap<>();
    private final Map<UUID, String> timeVotes = new HashMap<>();
    private final Map<UUID, String> weatherVotes = new HashMap<>();
    private final Map<UUID, String> lootVotes = new HashMap<>();
    private final List<UUID> eliminationOrder = new ArrayList<>();

    private GameState state = GameState.WAITING;
    private BukkitTask task;
    private BukkitTask chestFillTask;
    private int countdown;
    private long startTime;
    private String lootTier = "normal";
    private int initialAliveTeams = 1;

    public Game(SkyWarsPlugin plugin, Arena arena) {
        this.plugin = plugin;
        this.arena = arena;
        this.countdown = plugin.getSettings().getWaitingCountdown();
        this.task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
    }

    public Arena getArena() {
        return arena;
    }

    public GameState getState() {
        return state;
    }

    public int getCountdown() {
        return countdown;
    }

    public Map<UUID, SWPlayer> getPlayers() {
        return players;
    }

    public SWPlayer getSWPlayer(Player player) {
        return players.get(player.getUniqueId());
    }

    public boolean isInGame(Player player) {
        return players.containsKey(player.getUniqueId());
    }

    public int getOnlinePlayerCount() {
        int count = 0;
        for (SWPlayer swp : players.values()) {
            if (!swp.isSpectator()) {
                count++;
            }
        }
        return count;
    }

    public int getAlivePlayerCount() {
        int count = 0;
        for (SWPlayer swp : players.values()) {
            if (swp.isAlive()) {
                count++;
            }
        }
        return count;
    }

    public int getTeamCount() {
        Set<TeamColor> teams = new HashSet<>();
        for (SWPlayer swp : players.values()) {
            if (swp.getTeam() != null) {
                teams.add(swp.getTeam());
            }
        }
        return teams.size();
    }

    public int getAliveTeamCount() {
        Set<TeamColor> teams = new HashSet<>();
        for (SWPlayer swp : players.values()) {
            if (swp.isAlive() && swp.getTeam() != null) {
                teams.add(swp.getTeam());
            }
        }
        return teams.size();
    }

    public int getKills(Player player) {
        SWPlayer swp = players.get(player.getUniqueId());
        return swp == null ? 0 : swp.getKills();
    }

    public String getKitDisplay(Player player) {
        SWPlayer swp = players.get(player.getUniqueId());
        Kit kit = plugin.getKitManager().getKit(swp == null ? null : swp.getKitId());
        return kit.getName(plugin.getMessages().getLocale());
    }

    public int getElapsedSeconds() {
        if (state != GameState.RUNNING) {
            return 0;
        }
        return (int) ((System.currentTimeMillis() - startTime) / 1000L);
    }

    public String getStatusText() {
        return plugin.getMessages().raw(state.getMessageKey());
    }

    public String getFormattedTime() {
        return TimeUtil.format(getElapsedSeconds());
    }

    public boolean join(Player player) {
        if (state == GameState.RUNNING || state == GameState.ENDING) {
            return false;
        }
        if (players.containsKey(player.getUniqueId())) {
            return false;
        }
        if (players.size() >= arena.getEffectiveMaxPlayers(plugin.getSettings())) {
            return false;
        }
        TeamColor team = findTeam();
        if (team == null) {
            return false;
        }
        SWPlayer swp = new SWPlayer(player.getUniqueId(), player.getName());
        swp.setTeam(team);
        swp.saveState(player);
        players.put(player.getUniqueId(), swp);

        player.getInventory().clear();
        player.getInventory().setArmorContents(new ItemStack[4]);
        giveLobbyItems(player);
        player.setGameMode(GameMode.ADVENTURE);
        player.setHealth(20.0);
        player.setFoodLevel(20);
        player.setSaturation(20f);
        player.setFireTicks(0);
        for (PotionEffect effect : new ArrayList<>(player.getActivePotionEffects())) {
            player.removePotionEffect(effect.getType());
        }

        Location waiting = arena.getWaitingSpawn();
        if (waiting != null) {
            player.teleport(waiting);
        }

        int max = arena.getEffectiveMaxPlayers(plugin.getSettings());
        broadcast("game.join-broadcast", player.getName(), getOnlinePlayerCount(), max);
        plugin.getMessages().send(player, "game.joined", arena.getName(), getOnlinePlayerCount(), max);

        if (plugin.getSettings().isKitMenuOnJoin()) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                Player online = Bukkit.getPlayer(player.getUniqueId());
                if (online != null && players.containsKey(player.getUniqueId()) && state != GameState.RUNNING) {
                    new KitGUI(plugin, this, online).open(online);
                }
            }, 2L);
        }
        updateScoreboards();
        return true;
    }

    private void giveLobbyItems(Player player) {
        if (plugin.getSettings().isAllowKits()) {
            player.getInventory().setItem(0, new ItemBuilder(Material.CHEST)
                    .name(plugin.getMessages().raw("lobby.kit-name"))
                    .lore(plugin.getMessages().raw("lobby.kit-lore"))
                    .build());
        }
        player.getInventory().setItem(4, createRulesBook());
        player.getInventory().setItem(8, new ItemBuilder(Material.BARRIER)
                .name(plugin.getMessages().raw("lobby.leave-name"))
                .lore(plugin.getMessages().raw("lobby.leave-lore"))
                .build());
    }

    private ItemStack createRulesBook() {
        ItemStack book = new ItemStack(Material.WRITTEN_BOOK);
        if (book.getItemMeta() instanceof BookMeta meta) {
            meta.setTitle(plugin.getMessages().raw("lobby.rules-title"));
            meta.setAuthor("WolkenServer");
            List<String> pages = plugin.getMessages().rawList("lobby.rules-pages");
            if (pages.isEmpty()) {
                pages = List.of(plugin.getMessages().raw("lobby.rules-fallback"));
            }
            meta.setPages(pages);
            book.setItemMeta(meta);
        }
        return book;
    }

    private TeamColor findTeam() {
        int maxTeams = arena.getEffectiveMaxTeams(plugin.getSettings());
        int teamSize = arena.getType().getTeamSize();
        TeamColor[] colors = TeamColor.values();

        TeamColor partial = null;
        int partialCount = Integer.MAX_VALUE;
        TeamColor empty = null;
        for (int i = 0; i < maxTeams && i < colors.length; i++) {
            TeamColor color = colors[i];
            int count = countTeam(color);
            if (count > 0 && count < teamSize && count < partialCount) {
                partial = color;
                partialCount = count;
            }
            if (count == 0 && empty == null) {
                empty = color;
            }
        }
        return partial != null ? partial : empty;
    }

    private int countTeam(TeamColor team) {
        int count = 0;
        for (SWPlayer swp : players.values()) {
            if (swp.getTeam() == team) {
                count++;
            }
        }
        return count;
    }

    public void leave(Player player, boolean sendToLobby) {
        SWPlayer swp = players.remove(player.getUniqueId());
        if (swp == null) {
            return;
        }
        if (state == GameState.RUNNING && swp.isAlive()) {
            swp.setAlive(false);
            swp.setSpectator(true);
            eliminationOrder.add(player.getUniqueId());
            plugin.getStatsManager().addDeath(player.getUniqueId(), player.getName());
            checkWin();
        }
        Player online = Bukkit.getPlayer(player.getUniqueId());
        if (online != null) {
            swp.restore(online);
            resetBoard(online);
            if (sendToLobby) {
                sendToLobby(online, false);
            } else {
                plugin.getMessages().send(online, "game.left");
            }
        }
        updateScoreboards();
    }

    private void tick() {
        try {
            if (state == GameState.WAITING || state == GameState.STARTING) {
                tickWaiting();
            } else if (state == GameState.RUNNING) {
                checkWin();
            }
            updateScoreboards();
        } catch (Exception exception) {
            plugin.getLogger().log(Level.WARNING, "Error while ticking arena " + arena.getName(), exception);
        }
    }

    private void tickWaiting() {
        Settings settings = plugin.getSettings();
        int online = getOnlinePlayerCount();
        int min = arena.getEffectiveMinPlayers(settings);

        if (online < min) {
            if (state == GameState.STARTING) {
                state = GameState.WAITING;
                countdown = settings.getWaitingCountdown();
                broadcast("game.cancelled");
            }
            return;
        }

        if (state == GameState.WAITING) {
            state = GameState.STARTING;
            countdown = settings.getWaitingCountdown();
            broadcast("game.starting", countdown);
        }

        countdown--;
        if (countdown <= 0) {
            startGame();
            return;
        }
        if (countdown <= 10 || countdown % 10 == 0) {
            broadcast("game.countdown", countdown);
        }
    }

    public void forceStart(Player starter) {
        if (state == GameState.RUNNING || state == GameState.ENDING) {
            plugin.getMessages().send(starter, "game.already-started");
            return;
        }
        if (players.isEmpty()) {
            return;
        }
        broadcast("game.force-start");
        startGame();
    }

    private void startGame() {
        if (state == GameState.RUNNING) {
            return;
        }
        state = GameState.RUNNING;
        startTime = System.currentTimeMillis();
        countdown = 0;
        eliminationOrder.clear();
        applyVotes();

        Map<TeamColor, Integer> indices = new HashMap<>();
        for (SWPlayer swp : new ArrayList<>(players.values())) {
            Player player = Bukkit.getPlayer(swp.getUuid());
            if (player == null) {
                continue;
            }
            player.closeInventory();
            prepareForGame(player);
            int index = indices.merge(swp.getTeam(), 1, Integer::sum) - 1;
            Location spawn = arena.getSpawn(swp.getTeam(), index);
            if (spawn == null) {
                spawn = arena.getWaitingSpawn();
            }
            if (spawn != null) {
                player.teleport(spawn);
            }
            swp.setAlive(true);
            swp.setSpectator(false);
            plugin.getKitManager().getKit(swp.getKitId()).apply(player);
        }
        initialAliveTeams = getAliveTeamCount();
        scheduleChestFill();
        broadcast("game.started");
        updateScoreboards();
    }

    private void prepareForGame(Player player) {
        player.getInventory().clear();
        player.getInventory().setArmorContents(new ItemStack[4]);
        player.setGameMode(GameMode.SURVIVAL);
        player.setHealth(20.0);
        player.setFoodLevel(20);
        player.setSaturation(20f);
        player.setFireTicks(0);
        player.setExp(0);
        player.setLevel(0);
        player.setAllowFlight(false);
        player.setFlying(false);
        player.setInvulnerable(false);
        for (PotionEffect effect : new ArrayList<>(player.getActivePotionEffects())) {
            player.removePotionEffect(effect.getType());
        }
    }

    private void applyVotes() {
        Settings settings = plugin.getSettings();
        String time = winningOption(timeVotes, "day");
        String weather = winningOption(weatherVotes, "clear");
        lootTier = winningOption(lootVotes, "normal");

        if (!settings.isApplyVotes()) {
            return;
        }
        World world = Bukkit.getWorld(arena.getWorldName());
        if (world == null && arena.getWaitingSpawn() != null) {
            world = arena.getWaitingSpawn().getWorld();
        }
        if (world == null) {
            return;
        }
        switch (time) {
            case "night" -> world.setTime(18000L);
            case "sunset" -> world.setTime(12500L);
            default -> world.setTime(1000L);
        }
        switch (weather) {
            case "rain" -> {
                world.setStorm(true);
                world.setWeatherDuration(20 * 60 * 15);
            }
            case "thunder" -> {
                world.setStorm(true);
                world.setThundering(true);
                world.setWeatherDuration(20 * 60 * 15);
                world.setThunderDuration(20 * 60 * 15);
            }
            default -> {
                world.setStorm(false);
                world.setThundering(false);
            }
        }
    }

    private String winningOption(Map<UUID, String> votes, String fallback) {
        if (votes.isEmpty()) {
            return fallback;
        }
        Map<String, Integer> counts = new HashMap<>();
        for (String option : votes.values()) {
            counts.merge(option, 1, Integer::sum);
        }
        String best = fallback;
        int bestCount = 0;
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            if (entry.getValue() > bestCount) {
                best = entry.getKey();
                bestCount = entry.getValue();
            }
        }
        return best;
    }

    private void scheduleChestFill() {
        int delaySeconds = Math.max(0, plugin.getSettings().getChestFillDelaySeconds());
        if (delaySeconds <= 0) {
            fillChests();
            return;
        }
        chestFillTask = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            chestFillTask = null;
            if (state == GameState.RUNNING) {
                fillChests();
            }
        }, delaySeconds * 20L);
    }

    private void fillChests() {
        int filled = 0;
        for (Location location : arena.getChests()) {
            if (location.getWorld() == null) {
                continue;
            }
            if (plugin.getLootManager().fillChest(location.getBlock(), lootTier)) {
                filled++;
            }
        }
        plugin.getLogger().info("Filled " + filled + " of " + arena.getChests().size()
                + " chest(s) for arena '" + arena.getName() + "' with loot tier '" + lootTier + "'.");
    }

    public void handleDeath(Player victim, Player killer) {
        SWPlayer swp = players.get(victim.getUniqueId());
        if (swp == null || !swp.isAlive()) {
            return;
        }
        swp.setAlive(false);
        swp.setSpectator(true);
        eliminationOrder.add(victim.getUniqueId());
        plugin.getStatsManager().addDeath(victim.getUniqueId(), victim.getName());

        if (killer != null && !killer.getUniqueId().equals(victim.getUniqueId())) {
            SWPlayer killerSwp = players.get(killer.getUniqueId());
            if (killerSwp != null && killerSwp.isAlive()) {
                killerSwp.addKill();
                plugin.getStatsManager().addKill(killer.getUniqueId(), killer.getName());
                plugin.getMessages().send(killer, "game.kill", victim.getName());
            }
        }
        checkWin();
    }

    public void sendToSpectator(Player player) {
        if (state == GameState.RUNNING) {
            Location spectator = arena.getSpectatorSpawn();
            if (spectator != null) {
                player.teleport(spectator);
            }
            player.setGameMode(GameMode.SPECTATOR);
            plugin.getMessages().send(player, "game.spectator");
        }
    }

    private void checkWin() {
        if (state != GameState.RUNNING) {
            return;
        }
        Set<TeamColor> aliveTeams = new HashSet<>();
        for (SWPlayer swp : players.values()) {
            if (swp.isAlive() && swp.getTeam() != null) {
                aliveTeams.add(swp.getTeam());
            }
        }
        if (aliveTeams.isEmpty()) {
            endGame(null);
            return;
        }
        if (initialAliveTeams <= 1) {
            return;
        }
        if (aliveTeams.size() <= 1) {
            endGame(aliveTeams.iterator().next());
        }
    }

    private void endGame(TeamColor winner) {
        if (state == GameState.ENDING) {
            return;
        }
        state = GameState.ENDING;
        cancelTask();
        plugin.getArenaResetService().clearDroppedItems(arena);

        if (winner == null) {
            broadcast("game.no-winner");
        } else {
            broadcast("game.winner", winner.getColoredName(plugin.getMessages().getLocale()));
        }

        for (SWPlayer swp : players.values()) {
            plugin.getStatsManager().addGame(swp.getUuid(), swp.getName());
            if (winner != null && swp.getTeam() == winner) {
                plugin.getStatsManager().addWin(swp.getUuid(), swp.getName());
            } else {
                plugin.getStatsManager().addLoss(swp.getUuid(), swp.getName());
            }
        }
        applyRankedElo(winner);

        Bukkit.getScheduler().runTaskLater(plugin, this::finish, Math.max(1, plugin.getSettings().getEndDelaySeconds()) * 20L);
    }

    private void applyRankedElo(TeamColor winner) {
        if (players.size() < 2 || !arena.isEffectiveRanked(plugin.getSettings())) {
            return;
        }
        Map<UUID, Integer> placements = computePlacements(winner);
        int total = players.size();
        int kFactor = plugin.getSettings().getEloKFactor();
        Map<UUID, Integer> elos = new HashMap<>();
        for (SWPlayer swp : players.values()) {
            elos.put(swp.getUuid(), plugin.getStatsManager().getOrCreate(swp.getUuid(), swp.getName()).getElo());
        }
        for (SWPlayer swp : players.values()) {
            int placement = placements.getOrDefault(swp.getUuid(), total);
            double actual = total <= 1 ? 0.5 : (double) (total - placement) / (double) (total - 1);
            int playerElo = elos.get(swp.getUuid());
            int sum = 0;
            int count = 0;
            for (Map.Entry<UUID, Integer> entry : elos.entrySet()) {
                if (entry.getKey().equals(swp.getUuid())) {
                    continue;
                }
                sum += entry.getValue();
                count++;
            }
            double average = count == 0 ? playerElo : (double) sum / count;
            double expected = 1.0 / (1.0 + Math.pow(10.0, (average - playerElo) / 400.0));
            int delta = (int) Math.round(kFactor * (actual - expected));
            PlayerStats stats = plugin.getStatsManager().getOrCreate(swp.getUuid(), swp.getName());
            int before = stats.getElo();
            plugin.getStatsManager().addElo(swp.getUuid(), swp.getName(), delta);
            Player online = Bukkit.getPlayer(swp.getUuid());
            if (online != null) {
                plugin.getMessages().send(online, "game.elo-change", before, stats.getElo(),
                        (delta >= 0 ? "+" : "") + delta);
            }
        }
    }

    private Map<UUID, Integer> computePlacements(TeamColor winner) {
        Map<UUID, Integer> placements = new HashMap<>();
        int next = 1;
        if (winner != null) {
            for (SWPlayer swp : players.values()) {
                if (swp.getTeam() == winner) {
                    placements.put(swp.getUuid(), next);
                }
            }
            next = placements.size() + 1;
        }
        List<UUID> ordered = new ArrayList<>(eliminationOrder);
        Collections.reverse(ordered);
        for (UUID id : ordered) {
            if (!players.containsKey(id) || placements.containsKey(id)) {
                continue;
            }
            placements.put(id, next++);
        }
        for (SWPlayer swp : players.values()) {
            if (!placements.containsKey(swp.getUuid())) {
                placements.put(swp.getUuid(), next++);
            }
        }
        return placements;
    }

    private void finish() {
        for (SWPlayer swp : new ArrayList<>(players.values())) {
            Player player = Bukkit.getPlayer(swp.getUuid());
            if (player != null) {
                swp.restore(player);
                resetBoard(player);
                sendToLobby(player, true);
            }
        }
        players.clear();
        resetMap();
        plugin.getGameManager().removeGame(this);
    }

    public void resetMap() {
        ResetMode mode = arena.getEffectiveResetMode(plugin.getSettings());
        switch (mode) {
            case BLOCKS -> plugin.getArenaResetService().reset(arena);
            case PRESET -> plugin.getPresetService().discard(arena);
            case OFF -> plugin.getLogger().info("Reset skipped for arena '" + arena.getName()
                    + "' (reset-mode=off).");
        }
    }

    public void sendToLobby(Player player, boolean fromGameEnd) {
        Settings settings = plugin.getSettings();
        if (settings.isProxyEnabled()) {
            if (fromGameEnd && !settings.isProxySendOnGameEnd()) {
                return;
            }
            if (plugin.getProxyService().sendToLobby(player)) {
                plugin.getMessages().send(player, "proxy.sent");
                return;
            }
            plugin.getMessages().send(player, "proxy.unavailable");
        }
        teleportToLocalLobby(player);
    }

    private void teleportToLocalLobby(Player player) {
        Location lobby = plugin.getSettings().getLobbyLocation();
        if (lobby != null) {
            player.teleport(lobby);
        } else {
            plugin.getMessages().send(player, "game.lobby-missing");
        }
    }

    private void resetBoard(Player player) {
        if (Bukkit.getScoreboardManager() != null) {
            player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
        }
    }

    private void updateScoreboards() {
        if (!plugin.getSettings().isScoreboard()) {
            return;
        }
        for (SWPlayer swp : players.values()) {
            Player player = Bukkit.getPlayer(swp.getUuid());
            if (player != null) {
                plugin.getScoreboardManager().update(player, this);
            }
        }
    }

    public void broadcast(String key, Object... placeholders) {
        for (SWPlayer swp : players.values()) {
            Player player = Bukkit.getPlayer(swp.getUuid());
            if (player != null) {
                plugin.getMessages().send(player, key, placeholders);
            }
        }
    }

    public void vote(Player player, String type, String option) {
        UUID uuid = player.getUniqueId();
        switch (type) {
            case "time" -> timeVotes.put(uuid, option);
            case "weather" -> weatherVotes.put(uuid, option);
            case "loot" -> lootVotes.put(uuid, option);
            default -> {
                return;
            }
        }
        plugin.getMessages().send(player, "vote.cast", plugin.getMessages().raw("vote." + type + "-" + option));
    }

    public String getVote(Player player, String type) {
        UUID uuid = player.getUniqueId();
        return switch (type) {
            case "time" -> timeVotes.get(uuid);
            case "weather" -> weatherVotes.get(uuid);
            case "loot" -> lootVotes.get(uuid);
            default -> null;
        };
    }

    public int countVotes(String type, String option) {
        Map<UUID, String> votes = switch (type) {
            case "time" -> timeVotes;
            case "weather" -> weatherVotes;
            case "loot" -> lootVotes;
            default -> null;
        };
        if (votes == null) {
            return 0;
        }
        int count = 0;
        for (String value : votes.values()) {
            if (value.equalsIgnoreCase(option)) {
                count++;
            }
        }
        return count;
    }

    public String getLootTier() {
        return lootTier;
    }

    public void shutdown() {
        cancelTask();
        for (SWPlayer swp : new ArrayList<>(players.values())) {
            Player player = Bukkit.getPlayer(swp.getUuid());
            if (player != null) {
                swp.restore(player);
                resetBoard(player);
                Location lobby = plugin.getSettings().getLobbyLocation();
                if (lobby != null) {
                    player.teleport(lobby);
                }
            }
        }
        players.clear();
        resetMap();
        state = GameState.ENDING;
    }

    public void stopTask() {
        cancelTask();
    }

    private void cancelTask() {
        if (chestFillTask != null && !chestFillTask.isCancelled()) {
            chestFillTask.cancel();
        }
        chestFillTask = null;
        if (task != null && !task.isCancelled()) {
            task.cancel();
        }
    }

    public List<Player> getOnlinePlayers() {
        List<Player> result = new ArrayList<>();
        for (SWPlayer swp : players.values()) {
            Player player = Bukkit.getPlayer(swp.getUuid());
            if (player != null) {
                result.add(player);
            }
        }
        return result;
    }
}
