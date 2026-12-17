package de.felix.skywars.gui;

import de.felix.skywars.SkyWarsPlugin;
import de.felix.skywars.arena.Arena;
import de.felix.skywars.arena.GameType;
import de.felix.skywars.arena.ResetMode;
import de.felix.skywars.arena.TeamColor;
import de.felix.skywars.util.Chat;
import de.felix.skywars.util.ItemBuilder;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class SetupGUI extends AbstractGui {

    private final Arena arena;

    public SetupGUI(SkyWarsPlugin plugin, Arena arena) {
        super(plugin, 54, plugin.getMessages().raw("gui.setup-title", arena.getName()));
        this.arena = arena;
        build();
    }

    private void build() {
        inventory.clear();
        fill(Material.GRAY_STAINED_GLASS_PANE);

        String locale = plugin.getMessages().getLocale();
        List<String> infoLore = new ArrayList<>();
        infoLore.add("&7Arena: &f" + arena.getName());
        infoLore.add("&7Welt: &f" + arena.getWorldName());
        infoLore.add("&7Typ: &f" + arena.getType().getDisplay(locale));
        infoLore.add("&7Team-Spawns: &f" + arena.getTotalSpawns());
        infoLore.add("&7Chests: &f" + arena.getChests().size());
        if (arena.hasServer()) {
            infoLore.add("&7Server: &f" + arena.getServer());
        }
        infoLore.add(arena.isReady() ? "&aBereit" : "&cNicht bereit");
        inventory.setItem(4, new ItemBuilder(Material.NETHER_STAR)
                .name(plugin.getMessages().raw("gui.setup-info", arena.getName()))
                .lore(infoLore)
                .build());

        inventory.setItem(10, new ItemBuilder(Material.COMPASS)
                .name(plugin.getMessages().raw("gui.setup-waiting"))
                .lore("&7" + locString(arena.getWaitingSpawn()))
                .build());
        inventory.setItem(11, new ItemBuilder(Material.ENDER_EYE)
                .name(plugin.getMessages().raw("gui.setup-spectator"))
                .lore("&7" + locString(arena.getSpectatorSpawn()))
                .build());

        inventory.setItem(12, new ItemBuilder(arena.isEnabled() ? Material.LIME_DYE : Material.GRAY_DYE)
                .name(arena.isEnabled()
                        ? plugin.getMessages().raw("gui.setup-enabled")
                        : plugin.getMessages().raw("gui.setup-disabled"))
                .build());

        inventory.setItem(13, new ItemBuilder(arena.getType() == GameType.SOLO ? Material.IRON_SWORD : Material.DIAMOND_SWORD)
                .name(plugin.getMessages().raw("gui.setup-type", arena.getType().getDisplay(locale)))
                .lore("&eKlick: Modus wechseln")
                .build());

        inventory.setItem(14, new ItemBuilder(Material.REDSTONE)
                .name(plugin.getMessages().raw("gui.setup-min", arena.getMinPlayers()))
                .lore("&7Effektiv: &f" + arena.getEffectiveMinPlayers(plugin.getSettings()),
                        plugin.getMessages().raw("gui.setup-left-right"))
                .build());

        inventory.setItem(15, new ItemBuilder(Material.REPEATER)
                .name(plugin.getMessages().raw("gui.setup-max", arena.getMaxTeams()))
                .lore("&7Effektiv: &f" + arena.getEffectiveMaxTeams(plugin.getSettings()),
                        plugin.getMessages().raw("gui.setup-left-right"))
                .build());

        inventory.setItem(19, new ItemBuilder(Material.WHITE_WOOL)
                .name(plugin.getMessages().raw("gui.setup-teams"))
                .lore("&7Spawns: &f" + arena.getTotalSpawns())
                .build());

        inventory.setItem(20, new ItemBuilder(Material.CHEST)
                .name(plugin.getMessages().raw("gui.setup-addchest"))
                .lore("&7Aktuell: &f" + arena.getChests().size())
                .build());
        inventory.setItem(21, new ItemBuilder(Material.LAVA_BUCKET)
                .name(plugin.getMessages().raw("gui.setup-clearchests"))
                .build());

        inventory.setItem(22, new ItemBuilder(Material.EMERALD_BLOCK)
                .name(plugin.getMessages().raw("gui.setup-save"))
                .build());

        inventory.setItem(23, new ItemBuilder(Material.LEVER)
                .name(plugin.getMessages().raw("gui.setup-reset-mode",
                        arena.getEffectiveResetMode(plugin.getSettings()).getConfigValue()))
                .lore(plugin.getMessages().raw("gui.setup-reset-lore"))
                .build());

        boolean ranked = arena.isEffectiveRanked(plugin.getSettings());
        inventory.setItem(24, new ItemBuilder(ranked ? Material.DIAMOND : Material.COAL)
                .name(plugin.getMessages().raw("gui.setup-ranked", ranked ? "Ranked" : "Unranked"))
                .lore(plugin.getMessages().raw("gui.setup-ranked-lore"))
                .build());

        inventory.setItem(28, new ItemBuilder(Material.FEATHER)
                .name(plugin.getMessages().raw("gui.setup-tpwaiting"))
                .build());
        inventory.setItem(29, new ItemBuilder(Material.FEATHER)
                .name(plugin.getMessages().raw("gui.setup-tpspectator"))
                .build());

        inventory.setItem(30, new ItemBuilder(Material.BARRIER)
                .name(plugin.getMessages().raw("gui.setup-delete"))
                .build());
        inventory.setItem(31, new ItemBuilder(Material.ARROW)
                .name(plugin.getMessages().raw("gui.setup-close"))
                .build());

        List<String> summary = new ArrayList<>();
        summary.add("&7Welt: &f" + arena.getWorldName());
        summary.add("&7Spawns: &f" + arena.getTotalSpawns());
        summary.add("&7Chests: &f" + arena.getChests().size());
        summary.add("&7Min: &f" + arena.getEffectiveMinPlayers(plugin.getSettings()));
        summary.add("&7Max Teams: &f" + arena.getEffectiveMaxTeams(plugin.getSettings()));
        summary.add("&7Auto-Reset: &f" + arena.getEffectiveResetMode(plugin.getSettings()).getConfigValue());
        summary.add("&7Ranked: &f" + (arena.isEffectiveRanked(plugin.getSettings()) ? "Ranked" : "Unranked"));
        if (arena.hasServer()) {
            summary.add("&7Server: &f" + arena.getServer());
        }
        List<String> missing = arena.getMissingSetupParts();
        summary.add(missing.isEmpty() ? "&aAlles eingerichtet" : "&cFehlt: &7" + String.join(", ", missing));
        inventory.setItem(40, new ItemBuilder(Material.PAPER)
                .name(plugin.getMessages().raw("gui.setup-summary"))
                .lore(summary)
                .build());
    }

    private String locString(Location location) {
        if (location == null) {
            return "&cnicht gesetzt";
        }
        return location.getWorld().getName() + " " + location.getBlockX() + ", " + location.getBlockY() + ", " + location.getBlockZ();
    }

    private void refresh() {
        build();
    }

    private ResetMode nextResetMode(ResetMode current) {
        if (current == null) {
            return ResetMode.PRESET;
        }
        return switch (current) {
            case PRESET -> ResetMode.BLOCKS;
            case BLOCKS -> ResetMode.OFF;
            case OFF -> null;
        };
    }

    private void persist() {
        plugin.getArenaManager().save(arena);
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        int slot = event.getRawSlot();
        switch (slot) {
            case 10 -> {
                arena.setWaitingSpawn(player.getLocation().clone());
                arena.setWorldName(player.getWorld().getName());
                plugin.getMessages().send(player, "setup.waiting-set");
                persist();
                refresh();
            }
            case 11 -> {
                arena.setSpectatorSpawn(player.getLocation().clone());
                plugin.getMessages().send(player, "setup.spectator-set");
                persist();
                refresh();
            }
            case 12 -> {
                arena.setEnabled(!arena.isEnabled());
                plugin.getMessages().send(player, arena.isEnabled() ? "setup.enabled" : "setup.disabled", arena.getName());
                persist();
                refresh();
            }
            case 13 -> {
                arena.setType(arena.getType() == GameType.SOLO ? GameType.DUO : GameType.SOLO);
                plugin.getMessages().send(player, "setup.type-set", arena.getName(),
                        arena.getType().getDisplay(plugin.getMessages().getLocale()));
                persist();
                refresh();
            }
            case 14 -> {
                int delta = event.isRightClick() ? -1 : 1;
                if (event.isShiftClick()) {
                    delta *= 5;
                }
                arena.setMinPlayers(Math.max(0, Math.min(100, arena.getMinPlayers() + delta)));
                plugin.getMessages().send(player, "setup.min-set",
                        arena.getMinPlayers() == 0 ? "auto" : String.valueOf(arena.getMinPlayers()));
                persist();
                refresh();
            }
            case 15 -> {
                int delta = event.isRightClick() ? -1 : 1;
                if (event.isShiftClick()) {
                    delta *= 5;
                }
                arena.setMaxTeams(Math.max(0, arena.getMaxTeams() + delta));
                plugin.getMessages().send(player, "setup.max-set",
                        arena.getMaxTeams() == 0 ? "auto" : String.valueOf(arena.getMaxTeams()));
                persist();
                refresh();
            }
            case 19 -> new SetupTeamGUI(plugin, arena).open(player);
            case 20 -> addChest(player);
            case 21 -> {
                arena.clearChests();
                plugin.getMessages().send(player, "setup.chests-cleared");
                persist();
                refresh();
            }
            case 22 -> {
                if (plugin.getSettings().isAutoDetectChests()) {
                    plugin.getChestDetectionService().detect(arena, added -> {
                        persist();
                        if (!player.isOnline()) {
                            return;
                        }
                        if (added > 0) {
                            plugin.getMessages().send(player, "setup.chests-detected", added, arena.getChests().size());
                        }
                        plugin.getMessages().send(player, "setup.saved", arena.getName());
                    });
                    return;
                }
                persist();
                plugin.getMessages().send(player, "setup.saved", arena.getName());
            }
            case 23 -> {
                arena.setResetMode(nextResetMode(arena.getResetMode()));
                persist();
                refresh();
            }
            case 24 -> {
                boolean current = arena.getRanked() != null
                        ? arena.getRanked()
                        : plugin.getSettings().isDefaultRanked();
                arena.setRanked(!current);
                plugin.getMessages().send(player, "setup.ranked-set", arena.getName(),
                        arena.isEffectiveRanked(plugin.getSettings()) ? "Ranked" : "Unranked");
                persist();
                refresh();
            }
            case 28 -> {
                if (arena.getWaitingSpawn() == null) {
                    plugin.getMessages().send(player, "setup.not-ready", arena.getName(), "waiting-spawn");
                } else {
                    player.teleport(arena.getWaitingSpawn());
                }
            }
            case 29 -> {
                if (arena.getSpectatorSpawn() == null) {
                    plugin.getMessages().send(player, "setup.not-ready", arena.getName(), "spectator-spawn");
                } else {
                    player.teleport(arena.getSpectatorSpawn());
                }
            }
            case 30 -> {
                if (plugin.getGameManager().getGame(arena) != null) {
                    plugin.getMessages().send(player, "general.game-running", arena.getName());
                    return;
                }
                plugin.getArenaManager().delete(arena.getName());
                plugin.getMessages().send(player, "setup.deleted", arena.getName());
                player.closeInventory();
            }
            case 31 -> player.closeInventory();
            default -> {
            }
        }
    }

    private void addChest(Player player) {
        Block target = player.getTargetBlockExact(6);
        Block block = null;
        if (target != null && isChest(target.getType())) {
            block = target;
        }
        if (block == null) {
            Block below = player.getLocation().subtract(0, 1, 0).getBlock();
            if (isChest(below.getType())) {
                block = below;
            }
        }
        if (block == null) {
            plugin.getMessages().send(player, "setup.chest-required");
            return;
        }
        arena.addChest(block.getLocation());
        plugin.getMessages().send(player, "setup.chest-added", arena.getChests().size());
        persist();
        refresh();
    }

    private boolean isChest(Material material) {
        return material == Material.CHEST || material == Material.TRAPPED_CHEST;
    }
}
