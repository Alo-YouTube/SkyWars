package de.felix.skywars.gui;

import de.felix.skywars.SkyWarsPlugin;
import de.felix.skywars.arena.Arena;
import de.felix.skywars.game.GameManager;
import org.bukkit.entity.Player;

public final class JoinFeedback {

    private JoinFeedback() {
    }

    public static void send(SkyWarsPlugin plugin, Player player, GameManager.JoinResult result, Arena arena) {
        switch (result) {
            case SUCCESS -> {
            }
            case ALREADY_IN_GAME -> plugin.getMessages().send(player, "general.already-in-game");
            case ARENA_NOT_READY -> plugin.getMessages().send(player, "general.arena-not-ready", arena.getName());
            case ARENA_FULL -> plugin.getMessages().send(player, "general.arena-full", arena.getName());
            case GAME_RUNNING -> plugin.getMessages().send(player, "general.game-running", arena.getName());
            case NO_ARENA -> plugin.getMessages().send(player, "general.no-arena");
            case SENT_TO_SERVER -> plugin.getMessages().send(player, "game.sending-to-server", arena.getServer());
        }
    }
}
