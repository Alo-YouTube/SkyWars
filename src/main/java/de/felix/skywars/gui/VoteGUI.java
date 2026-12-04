package de.felix.skywars.gui;

import de.felix.skywars.SkyWarsPlugin;
import de.felix.skywars.game.Game;
import de.felix.skywars.util.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.Arrays;

public class VoteGUI extends AbstractGui {

    private final Game game;
    private final Player player;

    public VoteGUI(SkyWarsPlugin plugin, Game game, Player player) {
        super(plugin, 45, plugin.getMessages().raw("gui.vote-title"));
        this.game = game;
        this.player = player;
        build();
    }

    private void build() {
        inventory.clear();
        fill(Material.GRAY_STAINED_GLASS_PANE);

        inventory.setItem(10, option(Material.SUNFLOWER, "time", "day"));
        inventory.setItem(11, option(Material.ORANGE_DYE, "time", "sunset"));
        inventory.setItem(12, option(Material.CLOCK, "time", "night"));

        inventory.setItem(20, option(Material.SUNFLOWER, "weather", "clear"));
        inventory.setItem(21, option(Material.WATER_BUCKET, "weather", "rain"));

        inventory.setItem(29, option(Material.CHEST, "loot", "normal"));
        inventory.setItem(30, option(Material.DIAMOND_CHESTPLATE, "loot", "op"));

        inventory.setItem(4, new ItemBuilder(Material.PAPER)
                .name("&b" + plugin.getMessages().raw("gui.vote-title"))
                .lore(Arrays.asList(
                        plugin.getMessages().raw("gui.vote-time"),
                        plugin.getMessages().raw("gui.vote-weather"),
                        plugin.getMessages().raw("gui.vote-loot")))
                .build());
    }

    private org.bukkit.inventory.ItemStack option(Material material, String type, String option) {
        String label = plugin.getMessages().raw("vote." + type + "-" + option);
        int votes = game.countVotes(type, option);
        String current = game.getVote(player, type);
        boolean selected = option.equalsIgnoreCase(current);

        ItemBuilder builder = new ItemBuilder(material)
                .name("&e" + label)
                .lore(Arrays.asList(
                        plugin.getMessages().raw("gui.vote-result", votes),
                        selected ? plugin.getMessages().raw("gui.vote-current", label)
                                : plugin.getMessages().raw("gui.vote-click")));
        if (selected) {
            builder.glow();
        }
        return builder.build();
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player clicker)) {
            return;
        }
        switch (event.getRawSlot()) {
            case 10 -> game.vote(clicker, "time", "day");
            case 11 -> game.vote(clicker, "time", "sunset");
            case 12 -> game.vote(clicker, "time", "night");
            case 20 -> game.vote(clicker, "weather", "clear");
            case 21 -> game.vote(clicker, "weather", "rain");
            case 29 -> game.vote(clicker, "loot", "normal");
            case 30 -> game.vote(clicker, "loot", "op");
            default -> {
                return;
            }
        }
        build();
    }
}
