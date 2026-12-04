package de.felix.skywars.game;

import de.felix.skywars.SkyWarsPlugin;
import de.felix.skywars.arena.Arena;
import de.felix.skywars.arena.GameState;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class GameManager {

    public enum JoinResult {
        SUCCESS,
        ALREADY_IN_GAME,
        ARENA_NOT_READY,
        ARENA_FULL,
        GAME_RUNNING,
        NO_ARENA,
        SENT_TO_SERVER
    }

    private final SkyWarsPlugin plugin;
    private final Map<String, Game> gamesByArena = new LinkedHashMap<>();
    private final Map<UUID, Game> gamesByPlayer = new LinkedHashMap<>();

    public GameManager(SkyWarsPlugin plugin) {
        this.plugin = plugin;
    }

    public Game getGame(Player player) {
        return gamesByPlayer.get(player.getUniqueId());
    }

    public Game getGame(Arena arena) {
        return arena == null ? null : gamesByArena.get(arena.getName().toLowerCase(Locale.ROOT));
    }

    public Collection<Game> getGames() {
        return gamesByArena.values();
    }

    public boolean isPlaying(Player player) {
        return gamesByPlayer.containsKey(player.getUniqueId());
    }

    public JoinResult join(Player player, Arena arena) {
        if (isPlaying(player)) {
            return JoinResult.ALREADY_IN_GAME;
        }
        if (arena.hasServer() && plugin.getSettings().isProxyEnabled()) {
            plugin.getProxyService().sendConnect(player, arena.getServer());
            return JoinResult.SENT_TO_SERVER;
        }
        if (plugin.getArenaWorldService().ensureWorld(arena) == null) {
            return JoinResult.ARENA_NOT_READY;
        }
        if (!arena.isReady()) {
            return JoinResult.ARENA_NOT_READY;
        }
        String key = arena.getName().toLowerCase(Locale.ROOT);
        Game game = gamesByArena.get(key);
        if (game != null && (game.getState() == GameState.RUNNING || game.getState() == GameState.ENDING)) {
            return JoinResult.GAME_RUNNING;
        }
        if (game == null) {
            game = new Game(plugin, arena);
            gamesByArena.put(key, game);
        }
        if (!game.join(player)) {
            if (game.getPlayers().isEmpty() && game.getState() == GameState.WAITING) {
                removeGame(game);
            }
            return JoinResult.ARENA_FULL;
        }
        gamesByPlayer.put(player.getUniqueId(), game);
        return JoinResult.SUCCESS;
    }

    public JoinResult joinBest(Player player) {
        if (isPlaying(player)) {
            return JoinResult.ALREADY_IN_GAME;
        }
        Arena arena = findBestArena();
        if (arena == null) {
            return JoinResult.NO_ARENA;
        }
        return join(player, arena);
    }

    public Arena findBestArena() {
        Arena best = null;
        int bestCount = -1;
        for (Arena arena : plugin.getArenaManager().getPlayableArenas()) {
            Game game = getGame(arena);
            if (game != null && (game.getState() == GameState.RUNNING || game.getState() == GameState.ENDING)) {
                continue;
            }
            int online = game == null ? 0 : game.getOnlinePlayerCount();
            int max = arena.getEffectiveMaxPlayers(plugin.getSettings());
            if (online >= max) {
                continue;
            }
            if (online > bestCount) {
                best = arena;
                bestCount = online;
            }
        }
        return best;
    }

    public boolean leave(Player player, boolean sendToLobby) {
        Game game = gamesByPlayer.remove(player.getUniqueId());
        if (game == null) {
            return false;
        }
        GameState previous = game.getState();
        game.leave(player, sendToLobby);
        if (game.getPlayers().isEmpty() && game.getState() != GameState.ENDING) {
            if (previous == GameState.RUNNING || game.getState() == GameState.RUNNING) {
                game.resetMap();
            }
            removeGame(game);
        }
        return true;
    }

    public void removeGame(Game game) {
        String key = game.getArena().getName().toLowerCase(Locale.ROOT);
        gamesByArena.remove(key, game);
        for (Map.Entry<UUID, Game> entry : new ArrayList<>(gamesByPlayer.entrySet())) {
            if (entry.getValue() == game) {
                gamesByPlayer.remove(entry.getKey(), game);
            }
        }
        game.stopTask();
    }

    public boolean isResetTrackingActive(String worldName) {
        if (worldName == null || worldName.isBlank()) {
            return false;
        }
        for (Game game : gamesByArena.values()) {
            if ((game.getState() != GameState.RUNNING && game.getState() != GameState.ENDING)
                    || !game.getArena().isReset()) {
                continue;
            }
            String arenaWorld = game.getArena().getWorldName();
            if (arenaWorld == null || arenaWorld.isBlank()) {
                Location waiting = game.getArena().getWaitingSpawn();
                if (waiting != null && waiting.getWorld() != null) {
                    arenaWorld = waiting.getWorld().getName();
                }
            }
            if (arenaWorld != null && worldName.equalsIgnoreCase(arenaWorld)) {
                return true;
            }
        }
        return false;
    }

    public void shutdown() {
        List<Game> games = new ArrayList<>(gamesByArena.values());
        for (Game game : games) {
            game.shutdown();
        }
        gamesByArena.clear();
        gamesByPlayer.clear();
    }
}
