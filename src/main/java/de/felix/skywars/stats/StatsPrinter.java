package de.felix.skywars.stats;

import de.felix.skywars.SkyWarsPlugin;
import de.felix.skywars.config.Messages;
import org.bukkit.command.CommandSender;

public final class StatsPrinter {

    private StatsPrinter() {
    }

    public static void send(SkyWarsPlugin plugin, CommandSender sender, PlayerStats stats) {
        Messages messages = plugin.getMessages();
        sender.sendMessage(messages.raw("stats.header"));
        sender.sendMessage(messages.raw("stats.line", messages.raw("stats.player"), stats.getName()));
        sender.sendMessage(messages.raw("stats.line", messages.raw("stats.kills"), stats.getKills()));
        sender.sendMessage(messages.raw("stats.line", messages.raw("stats.deaths"), stats.getDeaths()));
        sender.sendMessage(messages.raw("stats.line", messages.raw("stats.wins"), stats.getWins()));
        sender.sendMessage(messages.raw("stats.line", messages.raw("stats.losses"), stats.getLosses()));
        sender.sendMessage(messages.raw("stats.line", messages.raw("stats.games"), stats.getGames()));
        sender.sendMessage(messages.raw("stats.line", messages.raw("stats.kdr"), stats.getKdr()));
    }
}
