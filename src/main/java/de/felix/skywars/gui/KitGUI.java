package de.felix.skywars.gui;

import de.felix.skywars.SkyWarsPlugin;
import de.felix.skywars.game.Game;
import de.felix.skywars.game.SWPlayer;
import de.felix.skywars.kit.Kit;
import de.felix.skywars.util.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class KitGUI extends AbstractGui {

    private static final int[] KIT_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };
    private static final int PREV_SLOT = 45;
    private static final int PAGE_SLOT = 49;
    private static final int NEXT_SLOT = 53;

    private final Game game;
    private final Player player;
    private final List<Kit> kits;
    private final Map<Integer, Kit> slotKits = new HashMap<>();
    private int page;

    public KitGUI(SkyWarsPlugin plugin, Game game, Player player) {
        super(plugin, 54, plugin.getMessages().raw("gui.kit-title"));
        this.game = game;
        this.player = player;
        this.kits = new ArrayList<>(plugin.getKitManager().getKits());
        build();
    }

    private void build() {
        inventory.clear();
        slotKits.clear();
        fill(Material.GRAY_STAINED_GLASS_PANE);

        int pages = getPageCount();
        if (page >= pages) {
            page = pages - 1;
        }
        if (page < 0) {
            page = 0;
        }

        SWPlayer swp = game.getSWPlayer(player);
        String selected = swp == null ? null : swp.getKitId();
        String locale = plugin.getMessages().getLocale();
        int start = page * KIT_SLOTS.length;

        for (int i = 0; i < KIT_SLOTS.length; i++) {
            int index = start + i;
            if (index >= kits.size()) {
                break;
            }
            Kit kit = kits.get(index);
            List<String> lore = new ArrayList<>(kit.getLore(locale));
            lore.add("");
            if (kit.getId().equalsIgnoreCase(selected)) {
                lore.add(plugin.getMessages().raw("gui.kit-selected"));
            } else {
                lore.add(plugin.getMessages().raw("gui.kit-click"));
            }
            ItemStack item = new ItemBuilder(kit.getIcon())
                    .name("&b" + kit.getName(locale))
                    .lore(lore)
                    .build();
            inventory.setItem(KIT_SLOTS[i], item);
            slotKits.put(KIT_SLOTS[i], kit);
        }

        if (page > 0) {
            inventory.setItem(PREV_SLOT, new ItemBuilder(Material.ARROW)
                    .name(plugin.getMessages().raw("gui.kit-prev"))
                    .build());
        }
        if (page < pages - 1) {
            inventory.setItem(NEXT_SLOT, new ItemBuilder(Material.ARROW)
                    .name(plugin.getMessages().raw("gui.kit-next"))
                    .build());
        }
        inventory.setItem(PAGE_SLOT, new ItemBuilder(Material.PAPER)
                .name(plugin.getMessages().raw("gui.kit-page", page + 1, pages))
                .build());
    }

    private int getPageCount() {
        return Math.max(1, (kits.size() + KIT_SLOTS.length - 1) / KIT_SLOTS.length);
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player clicker)) {
            return;
        }
        int slot = event.getRawSlot();
        if (slot == PREV_SLOT) {
            if (page > 0) {
                page--;
                build();
            }
            return;
        }
        if (slot == NEXT_SLOT) {
            if (page < getPageCount() - 1) {
                page++;
                build();
            }
            return;
        }

        Kit kit = slotKits.get(slot);
        if (kit == null) {
            return;
        }
        SWPlayer swp = game.getSWPlayer(clicker);
        if (swp == null) {
            return;
        }
        swp.setKitId(kit.getId());
        plugin.getMessages().send(clicker, "kit.selected", kit.getName(plugin.getMessages().getLocale()));
        clicker.closeInventory();
    }
}
