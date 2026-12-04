package de.felix.skywars.loot;

import de.felix.skywars.SkyWarsPlugin;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

public class LootManager {

    public static final String TIER_NORMAL = "normal";
    public static final String TIER_OP = "op";

    private final SkyWarsPlugin plugin;
    private final Random random = new Random();
    private final Map<String, List<LootItem>> tiers = new HashMap<>();
    private int minItems = 5;
    private int maxItems = 10;

    public LootManager(SkyWarsPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        tiers.clear();
        File file = new File(plugin.getDataFolder(), "loot.yml");
        if (!file.exists()) {
            plugin.saveResource("loot.yml", false);
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        minItems = Math.max(1, config.getInt("chest.min-items", 5));
        maxItems = Math.max(minItems, config.getInt("chest.max-items", 10));

        ConfigurationSection tierRoot = config.getConfigurationSection("tiers");
        if (tierRoot == null) {
            registerFallback();
            return;
        }
        for (String tier : tierRoot.getKeys(false)) {
            List<LootItem> items = new ArrayList<>();
            List<?> raw = config.getList("tiers." + tier + ".items");
            if (raw == null) {
                continue;
            }
            for (Object entry : raw) {
                LootItem item = parseEntry(entry, tier);
                if (item != null) {
                    items.add(item);
                }
            }
            if (!items.isEmpty()) {
                tiers.put(tier.toLowerCase(Locale.ROOT), items);
            }
        }
        if (tiers.isEmpty()) {
            registerFallback();
        }
        plugin.getLogger().info("Loaded " + tiers.size() + " loot tier(s) from loot.yml.");
    }

    private LootItem parseEntry(Object entry, String tier) {
        if (entry instanceof String text) {
            return parseStringEntry(text, tier);
        }
        if (entry instanceof Map<?, ?> map) {
            Object materialName = map.get("material");
            if (materialName == null) {
                return null;
            }
            Material material = matchMaterial(String.valueOf(materialName));
            if (material == null) {
                plugin.getLogger().warning("Unknown loot material '" + materialName + "' in tier " + tier);
                return null;
            }
            int weight = toInt(map.get("weight"), 10);
            int min = toInt(map.get("min"), 1);
            int max = toInt(map.get("max"), min);
            return new LootItem(material, weight, min, max);
        }
        return null;
    }

    private LootItem parseStringEntry(String text, String tier) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String[] parts = text.split("\\s*/\\s*");
        int weight = 10;
        int materialIndex = 0;
        if (parts.length >= 2 && parts[0].trim().matches("\\d+%?")) {
            weight = toInt(parts[0].trim().replace("%", ""), 10);
            materialIndex = 1;
        }
        if (parts.length <= materialIndex) {
            return null;
        }
        Material material = matchMaterial(parts[materialIndex].trim());
        if (material == null) {
            plugin.getLogger().warning("Unknown loot material '" + parts[materialIndex].trim()
                    + "' in tier " + tier);
            return null;
        }
        int min = 1;
        int max = 1;
        if (parts.length > materialIndex + 1) {
            String amount = parts[materialIndex + 1].trim();
            String[] range = amount.split("-");
            min = toInt(range[0], 1);
            max = range.length > 1 ? toInt(range[1], min) : min;
        }
        return new LootItem(material, weight, min, max);
    }

    private Material matchMaterial(String input) {
        Material material = Material.matchMaterial(input);
        if (material == null) {
            material = Material.matchMaterial(input.toUpperCase(Locale.ROOT));
        }
        return material;
    }

    private int toInt(Object value, int fallback) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    private void registerFallback() {
        List<LootItem> normal = new ArrayList<>();
        normal.add(new LootItem(Material.STONE_SWORD, 10, 1, 1));
        normal.add(new LootItem(Material.OAK_PLANKS, 15, 16, 32));
        normal.add(new LootItem(Material.COOKED_BEEF, 10, 2, 5));
        normal.add(new LootItem(Material.IRON_CHESTPLATE, 5, 1, 1));
        tiers.put(TIER_NORMAL, normal);
        List<LootItem> op = new ArrayList<>(normal);
        op.add(new LootItem(Material.DIAMOND_SWORD, 10, 1, 1));
        op.add(new LootItem(Material.DIAMOND_CHESTPLATE, 8, 1, 1));
        op.add(new LootItem(Material.ENDER_PEARL, 8, 1, 3));
        tiers.put(TIER_OP, op);
    }

    public boolean fillChest(Block block, String tier) {
        if (!(block.getState() instanceof Chest chest)) {
            return false;
        }
        String key = tier == null ? TIER_NORMAL : tier.toLowerCase(Locale.ROOT);
        List<LootItem> items = tiers.get(key);
        if (items == null || items.isEmpty()) {
            items = tiers.get(TIER_NORMAL);
        }
        if (items == null || items.isEmpty()) {
            return false;
        }
        Inventory inventory = chest.getBlockInventory();
        inventory.clear();

        int totalWeight = 0;
        for (LootItem item : items) {
            totalWeight += item.getWeight();
        }

        int amount = minItems + random.nextInt(maxItems - minItems + 1);
        int size = inventory.getSize();
        boolean[] used = new boolean[size];
        int placed = 0;
        int attempts = 0;
        while (placed < amount && attempts < amount * 20) {
            attempts++;
            LootItem picked = pick(items, totalWeight);
            if (picked == null) {
                break;
            }
            int slot = findFreeSlot(used);
            if (slot < 0) {
                break;
            }
            used[slot] = true;
            ItemStack stack = picked.create(random);
            inventory.setItem(slot, stack);
            placed++;
        }
        chest.update(true, false);
        return placed > 0;
    }

    private LootItem pick(List<LootItem> items, int totalWeight) {
        if (totalWeight <= 0) {
            return null;
        }
        int roll = random.nextInt(totalWeight);
        for (LootItem item : items) {
            roll -= item.getWeight();
            if (roll < 0) {
                return item;
            }
        }
        return items.get(items.size() - 1);
    }

    private int findFreeSlot(boolean[] used) {
        List<Integer> free = new ArrayList<>();
        for (int i = 0; i < used.length; i++) {
            if (!used[i]) {
                free.add(i);
            }
        }
        if (free.isEmpty()) {
            return -1;
        }
        return free.get(random.nextInt(free.size()));
    }
}
