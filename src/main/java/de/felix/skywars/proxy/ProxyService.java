package de.felix.skywars.proxy;

import de.felix.skywars.SkyWarsPlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;

public class ProxyService {

    private static final String CHANNEL = "BungeeCord";

    private final SkyWarsPlugin plugin;
    private boolean registered;

    public ProxyService(SkyWarsPlugin plugin) {
        this.plugin = plugin;
    }

    public void refresh() {
        if (plugin.getSettings().isProxyEnabled()) {
            register();
        } else {
            unregister();
        }
    }

    public void register() {
        if (registered) {
            return;
        }
        try {
            Bukkit.getMessenger().registerOutgoingPluginChannel(plugin, CHANNEL);
            registered = true;
        } catch (Exception exception) {
            plugin.getLogger().warning("Could not register proxy channel: " + exception.getMessage());
        }
    }

    public void unregister() {
        if (!registered) {
            return;
        }
        try {
            Bukkit.getMessenger().unregisterOutgoingPluginChannel(plugin, CHANNEL);
        } catch (Exception ignored) {
        }
        registered = false;
    }

    public boolean isRegistered() {
        return registered;
    }

    public boolean sendToLobby(Player player) {
        return sendConnect(player, plugin.getSettings().getProxyLobbyServer());
    }

    public boolean sendConnect(Player player, String server) {
        if (!plugin.getSettings().isProxyEnabled()) {
            return false;
        }
        if (player == null || !player.isOnline()) {
            return false;
        }
        if (server == null || server.isBlank()) {
            return false;
        }
        if (!registered) {
            register();
        }
        if (!registered) {
            return false;
        }
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeUTF("Connect");
            out.writeUTF(server);
            player.sendPluginMessage(plugin, CHANNEL, bytes.toByteArray());
            return true;
        } catch (IOException | IllegalStateException exception) {
            plugin.getLogger().warning("Could not send player " + player.getName() + " to '" + server + "': "
                    + exception.getMessage());
            return false;
        }
    }
}
