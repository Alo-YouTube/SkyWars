package de.felix.skywars.command;

import de.felix.skywars.SkyWarsPlugin;
import de.felix.skywars.stats.PlayerStats;
import de.felix.skywars.stats.StatsPrinter;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class StatsCommand implements CommandExecutor {

    private final SkyWarsPlugin plugin;

    public StatsCommand(SkyWarsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        return show(sender, args.length > 0 ? args[0] : null);
    }

    public boolean show(CommandSender sender, String targetName) {
        if (targetName != null && (targetName.equalsIgnoreCase("top")
                || targetName.equalsIgnoreCase("list") || targetName.equalsIgnoreCase("liste"))) {
            StatsPrinter.sendTop(plugin, sender, 10);
            return true;
        }
        if (targetName != null && (targetName.equalsIgnoreCase("week") || targetName.equalsIgnoreCase("weekly")
                || targetName.equalsIgnoreCase("topweek"))) {
            StatsPrinter.sendTopWeek(plugin, sender, 10);
            return true;
        }
        if (targetName != null && (targetName.equalsIgnoreCase("elo") || targetName.equalsIgnoreCase("ranked")
                || targetName.equalsIgnoreCase("topelo"))) {
            StatsPrinter.sendTopElo(plugin, sender, 10);
            return true;
        }
        PlayerStats stats;
        if (targetName == null) {
            if (!(sender instanceof Player player)) {
                plugin.getMessages().send(sender, "general.player-only");
                return true;
            }
            stats = plugin.getStatsManager().getOrCreate(player.getUniqueId(), player.getName());
        } else {
            stats = plugin.getStatsManager().getByName(targetName);
            if (stats == null) {
                Player online = Bukkit.getPlayerExact(targetName);
                if (online != null) {
                    stats = plugin.getStatsManager().getOrCreate(online.getUniqueId(), online.getName());
                }
            }
            if (stats == null) {
                plugin.getMessages().send(sender, "stats.player-not-found", targetName);
                return true;
            }
        }
        StatsPrinter.send(plugin, sender, stats);
        return true;
    }
}
