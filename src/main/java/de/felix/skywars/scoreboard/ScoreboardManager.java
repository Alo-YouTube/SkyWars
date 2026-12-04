package de.felix.skywars.scoreboard;

import de.felix.skywars.SkyWarsPlugin;
import de.felix.skywars.arena.GameState;
import de.felix.skywars.game.Game;
import de.felix.skywars.util.Chat;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;

import java.util.ArrayList;
import java.util.List;

public class ScoreboardManager {

    private final SkyWarsPlugin plugin;

    public ScoreboardManager(SkyWarsPlugin plugin) {
        this.plugin = plugin;
    }

    public void update(Player player, Game game) {
        org.bukkit.scoreboard.ScoreboardManager manager = Bukkit.getScoreboardManager();
        if (manager == null) {
            return;
        }
        String header = plugin.getMessages().raw("board.header");
        List<String> lines = new ArrayList<>();

        lines.add(header);
        lines.add("&7");
        lines.add(plugin.getMessages().raw("board.label.map"));
        lines.add("&f" + game.getArena().getName());
        lines.add("&7");

        if (game.getState() == GameState.RUNNING || game.getState() == GameState.ENDING) {
            lines.add(plugin.getMessages().raw("board.label.kills"));
            lines.add("&c" + game.getKills(player));
            lines.add("&7");
            lines.add(plugin.getMessages().raw("board.label.players"));
            lines.add("&a" + game.getAlivePlayerCount() + "/"
                    + game.getArena().getEffectiveMaxPlayers(plugin.getSettings()));
            lines.add("&7");
            lines.add(plugin.getMessages().raw("board.label.kit"));
            lines.add("&6" + game.getKitDisplay(player));
        } else {
            lines.add(plugin.getMessages().raw("board.label.players"));
            lines.add("&a" + game.getOnlinePlayerCount() + "/"
                    + game.getArena().getEffectiveMinPlayers(plugin.getSettings()));
            lines.add("&7");
            lines.add(plugin.getMessages().raw("board.label.kit"));
            lines.add("&6" + game.getKitDisplay(player));
            lines.add("&7");
            lines.add(plugin.getMessages().raw("board.waiting"));
        }

        lines.add(header);
        lines.add(plugin.getMessages().raw("board.footer"));

        Scoreboard board = manager.getNewScoreboard();
        Objective objective = board.registerNewObjective("skywars", "dummy");
        objective.setDisplayName(plugin.getMessages().raw("board.brand"));
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);

        ChatColor[] colors = ChatColor.values();
        int score = lines.size();
        for (int i = 0; i < lines.size(); i++) {
            String entry = Chat.color(colors[i % colors.length].toString() + ChatColor.RESET + lines.get(i));
            objective.getScore(entry).setScore(score - i);
        }
        player.setScoreboard(board);
    }
}
