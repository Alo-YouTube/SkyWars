package de.felix.skywars.gui;

import de.felix.skywars.SkyWarsPlugin;
import de.felix.skywars.arena.Arena;
import de.felix.skywars.game.Game;
import de.felix.skywars.game.GameManager;
import de.felix.skywars.util.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.ArrayList;
import java.util.List;

public class ArenaGUI extends AbstractGui {

    private final List<Arena> arenas;

    public ArenaGUI(SkyWarsPlugin plugin) {
        super(plugin, 54, plugin.getMessages().raw("gui.arena-title"));
        this.arenas = new ArrayList<>(plugin.getArenaManager().getArenas());
        build();
    }

    private void build() {
        inventory.clear();
        fill(Material.GRAY_STAINED_GLASS_PANE);
        String locale = plugin.getMessages().getLocale();
        int slot = 0;
        for (Arena arena : arenas) {
            if (slot >= 45) {
                break;
            }
            Game game = plugin.getGameManager().getGame(arena);
            int online = game == null ? 0 : game.getOnlinePlayerCount();
            boolean remote = arena.hasServer() && plugin.getSettings().isProxyEnabled();
            boolean joinable = plugin.getArenaManager().isPlayable(arena);
            List<String> lore = new ArrayList<>();
            lore.add(plugin.getMessages().raw("gui.arena-item-mode", arena.getType().getDisplay(locale)));
            lore.add(plugin.getMessages().raw("gui.arena-item-players", online, arena.getEffectiveMaxPlayers(plugin.getSettings())));
            if (remote) {
                lore.add(plugin.getMessages().raw("status.remote", arena.getServer()));
            }
            lore.add(joinable ? plugin.getMessages().raw("gui.arena-item-ready")
                    : plugin.getMessages().raw("gui.arena-item-not-ready"));
            lore.add("");
            lore.add(plugin.getMessages().raw("gui.arena-item-click"));
            inventory.setItem(slot++, new ItemBuilder(joinable ? Material.GRASS_BLOCK : Material.DIRT)
                    .name(plugin.getMessages().raw("gui.arena-item", arena.getName()))
                    .lore(lore)
                    .build());
        }
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= arenas.size()) {
            return;
        }
        Arena arena = arenas.get(slot);
        GameManager.JoinResult result = plugin.getGameManager().join(player, arena);
        JoinFeedback.send(plugin, player, result, arena);
        if (result == GameManager.JoinResult.SUCCESS) {
            player.closeInventory();
        }
    }
}
