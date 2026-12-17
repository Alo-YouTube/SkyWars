package de.felix.skywars.stats;

import de.felix.skywars.SkyWarsPlugin;
import de.felix.skywars.config.Messages;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class StatsPrinter {

    private StatsPrinter() {
    }

    public static void send(SkyWarsPlugin plugin, CommandSender sender, PlayerStats stats) {
        Messages messages = plugin.getMessages();
        sender.sendMessage(messages.raw("stats.header"));
        sender.sendMessage(messages.raw("stats.line", messages.raw("stats.player"), stats.getName()));
        sender.sendMessage(messages.raw("stats.line", messages.raw("stats.rank"),
                plugin.getStatsManager().rankOf(stats).getDisplay()));
        sender.sendMessage(messages.raw("stats.line", messages.raw("stats.elo"), stats.getElo()));
        sender.sendMessage(messages.raw("stats.line", messages.raw("stats.kills"), stats.getKills()));
        sender.sendMessage(messages.raw("stats.line", messages.raw("stats.deaths"), stats.getDeaths()));
        sender.sendMessage(messages.raw("stats.line", messages.raw("stats.wins"), stats.getWins()));
        sender.sendMessage(messages.raw("stats.line", messages.raw("stats.losses"), stats.getLosses()));
        sender.sendMessage(messages.raw("stats.line", messages.raw("stats.games"), stats.getGames()));
        sender.sendMessage(messages.raw("stats.line", messages.raw("stats.kdr"), stats.getKdr()));
    }

    public static void sendTop(SkyWarsPlugin plugin, CommandSender sender, int limit) {
        Messages messages = plugin.getMessages();
        List<PlayerStats> top = plugin.getStatsManager().topByKdr(limit);
        if (top.isEmpty()) {
            messages.sendRaw(sender, "stats.none");
            return;
        }
        Map<UUID, Rank> ranks = plugin.getStatsManager().rankMap();
        sender.sendMessage(messages.raw("stats.top-header"));
        int position = 1;
        for (PlayerStats stats : top) {
            sender.sendMessage(messages.raw("stats.top-line", position,
                    ranks.getOrDefault(stats.getUuid(), Rank.NONE).getDisplay(),
                    stats.getName(), stats.getKdr(), stats.getWins(), stats.getKills()));
            position++;
        }
    }

    public static void sendTopWeek(SkyWarsPlugin plugin, CommandSender sender, int limit) {
        Messages messages = plugin.getMessages();
        List<PlayerStats> top = plugin.getStatsManager().topByWeeklyWins(limit);
        if (top.isEmpty()) {
            messages.sendRaw(sender, "stats.none");
            return;
        }
        sender.sendMessage(messages.raw("stats.topweek-header"));
        int position = 1;
        for (PlayerStats stats : top) {
            sender.sendMessage(messages.raw("stats.topweek-line", position, stats.getName(),
                    stats.getWeeklyWins(), stats.getWeeklyKills(), stats.getWeeklyKdr()));
            position++;
        }
    }

    public static void sendTopElo(SkyWarsPlugin plugin, CommandSender sender, int limit) {
        Messages messages = plugin.getMessages();
        List<PlayerStats> top = plugin.getStatsManager().topByElo(limit);
        if (top.isEmpty()) {
            messages.sendRaw(sender, "stats.none");
            return;
        }
        sender.sendMessage(messages.raw("stats.elotop-header"));
        int position = 1;
        for (PlayerStats stats : top) {
            sender.sendMessage(messages.raw("stats.elotop-line", position,
                    Rank.forPosition(position).getDisplay(), stats.getName(),
                    stats.getElo(), stats.getWins()));
            position++;
        }
    }
}
