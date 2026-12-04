package de.felix.skywars.gui;

import de.felix.skywars.SkyWarsPlugin;
import de.felix.skywars.arena.Arena;
import de.felix.skywars.arena.TeamColor;
import de.felix.skywars.util.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.Arrays;

public class SetupTeamGUI extends AbstractGui {

    private final Arena arena;

    public SetupTeamGUI(SkyWarsPlugin plugin, Arena arena) {
        super(plugin, 27, plugin.getMessages().raw("gui.setup-team-title", arena.getName()));
        this.arena = arena;
        build();
    }

    private void build() {
        inventory.clear();
        fill(Material.GRAY_STAINED_GLASS_PANE);
        String locale = plugin.getMessages().getLocale();
        TeamColor[] colors = TeamColor.values();
        for (int i = 0; i < colors.length && i < 18; i++) {
            TeamColor team = colors[i];
            inventory.setItem(i, new ItemBuilder(team.getWool())
                    .name(plugin.getMessages().raw("gui.setup-team-item", team.getColoredName(locale)))
                    .lore(Arrays.asList(
                            plugin.getMessages().raw("gui.setup-team-lore1", arena.getSpawnCount(team)),
                            plugin.getMessages().raw("gui.setup-team-lore2"),
                            plugin.getMessages().raw("gui.setup-team-lore3")))
                    .amount(Math.max(1, Math.min(64, arena.getSpawnCount(team))))
                    .build());
        }
        inventory.setItem(22, new ItemBuilder(Material.ARROW)
                .name(plugin.getMessages().raw("gui.setup-back"))
                .build());
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        int slot = event.getRawSlot();
        if (slot == 22) {
            new SetupGUI(plugin, arena).open(player);
            return;
        }
        TeamColor[] colors = TeamColor.values();
        if (slot < 0 || slot >= colors.length) {
            return;
        }
        TeamColor team = colors[slot];
        if (event.isRightClick()) {
            if (arena.removeLastSpawn(team)) {
                plugin.getMessages().send(player, "setup.spawn-removed", team.getColoredName(plugin.getMessages().getLocale()));
            }
        } else {
            arena.addSpawn(team, player.getLocation().clone());
            plugin.getMessages().send(player, "setup.spawn-set",
                    team.getColoredName(plugin.getMessages().getLocale()),
                    arena.getSpawnCount(team));
        }
        plugin.getArenaManager().save(arena);
        build();
    }
}
