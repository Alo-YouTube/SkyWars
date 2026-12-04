package de.felix.skywars.kit;

import de.felix.skywars.SkyWarsPlugin;
import de.felix.skywars.util.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class KitManager {

    public static final String DEFAULT_KIT = "starter";

    private final SkyWarsPlugin plugin;
    private final Map<String, Kit> kits = new LinkedHashMap<>();
    private String defaultKit = DEFAULT_KIT;

    public KitManager(SkyWarsPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        kits.clear();
        defaultKit = DEFAULT_KIT;

        File file = new File(plugin.getDataFolder(), "kits.yml");
        if (!file.exists()) {
            plugin.saveResource("kits.yml", false);
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        defaultKit = config.getString("default-kit", DEFAULT_KIT).toLowerCase(Locale.ROOT);

        ConfigurationSection root = config.getConfigurationSection("kits");
        if (root != null) {
            for (String id : root.getKeys(false)) {
                ConfigurationSection section = root.getConfigurationSection(id);
                if (section == null) {
                    continue;
                }
                Kit kit = loadKit(id.toLowerCase(Locale.ROOT), section);
                if (kit != null) {
                    register(kit);
                }
            }
        }

        if (kits.isEmpty()) {
            plugin.getLogger().warning("No kits found in kits.yml, using built-in defaults.");
            registerFallback();
        }
        if (!kits.containsKey(defaultKit)) {
            defaultKit = kits.containsKey(DEFAULT_KIT) ? DEFAULT_KIT : kits.keySet().iterator().next();
        }
        plugin.getLogger().info("Loaded " + kits.size() + " kit(s) from kits.yml.");
    }

    private Kit loadKit(String id, ConfigurationSection section) {
        String nameDe = section.getString("name-de", section.getString("name", id));
        String nameEn = section.getString("name-en", section.getString("name", id));
        Material icon = matchMaterial(section.getString("icon", "minecraft:stone_sword"));
        if (icon == null) {
            icon = Material.STONE_SWORD;
        }

        List<String> loreDe = section.getStringList("lore-de");
        List<String> loreEn = section.getStringList("lore-en");
        if (loreDe.isEmpty()) {
            loreDe = section.getStringList("lore");
        }
        if (loreEn.isEmpty()) {
            loreEn = section.getStringList("lore");
        }

        Kit.Builder builder = Kit.builder(id, nameDe, nameEn, icon)
                .loreDe(loreDe.toArray(new String[0]))
                .loreEn(loreEn.toArray(new String[0]));

        List<?> rawItems = section.getList("items");
        if (rawItems != null) {
            for (Object raw : rawItems) {
                ItemStack stack = parseItem(raw);
                if (stack != null) {
                    builder.add(stack);
                }
            }
        }

        ConfigurationSection armor = section.getConfigurationSection("armor");
        if (armor != null) {
            builder.armor(
                    parseItem(armor.get("helmet")),
                    parseItem(armor.get("chestplate")),
                    parseItem(armor.get("leggings")),
                    parseItem(armor.get("boots")));
        }
        return builder.build();
    }

    private ItemStack parseItem(Object raw) {
        if (raw == null) {
            return null;
        }
        if (raw instanceof String value) {
            if (value.isBlank() || value.equalsIgnoreCase("none") || value.equalsIgnoreCase("air")) {
                return null;
            }
            Material material = matchMaterial(value);
            return material == null ? null : new ItemBuilder(material).build();
        }
        if (raw instanceof ConfigurationSection section) {
            return buildItem(
                    section.getString("material"),
                    toInt(section.get("amount"), 1),
                    section.getString("name"),
                    section.getStringList("lore"),
                    section.getConfigurationSection("enchantments"),
                    section.getBoolean("unbreakable", false),
                    section.getBoolean("glow", false));
        }
        if (raw instanceof Map<?, ?> map) {
            Object loreRaw = map.get("lore");
            List<String> lore = new ArrayList<>();
            if (loreRaw instanceof List<?> list) {
                for (Object line : list) {
                    lore.add(String.valueOf(line));
                }
            } else if (loreRaw != null) {
                lore.add(String.valueOf(loreRaw));
            }
            Object enchantments = map.get("enchantments");
            Map<?, ?> enchantMap = enchantments instanceof Map<?, ?> enchants ? enchants : Collections.emptyMap();
            Object name = map.get("name");
            Object material = map.get("material");
            return buildItem(
                    material == null ? null : String.valueOf(material),
                    toInt(map.get("amount"), 1),
                    name == null ? null : String.valueOf(name),
                    lore,
                    enchantMap,
                    toBoolean(map.get("unbreakable")),
                    toBoolean(map.get("glow")));
        }
        return null;
    }

    private ItemStack buildItem(String materialName, int amount, String name, List<String> lore,
                                Map<?, ?> enchantments, boolean unbreakable, boolean glow) {
        Material material = matchMaterial(materialName);
        if (material == null) {
            plugin.getLogger().warning("Unknown kit material '" + materialName + "'.");
            return null;
        }
        int stackSize = Math.max(1, Math.min(amount, material.getMaxStackSize()));
        ItemBuilder builder = new ItemBuilder(material, stackSize);
        if (name != null && !name.isBlank()) {
            builder.name(name);
        }
        if (lore != null && !lore.isEmpty()) {
            builder.lore(lore);
        }
        if (enchantments != null) {
            for (Map.Entry<?, ?> entry : enchantments.entrySet()) {
                Enchantment enchantment = findEnchantment(String.valueOf(entry.getKey()));
                if (enchantment == null) {
                    plugin.getLogger().warning("Unknown kit enchantment '" + entry.getKey() + "'.");
                    continue;
                }
                builder.enchant(enchantment, Math.max(1, toInt(entry.getValue(), 1)));
            }
        }
        if (unbreakable) {
            builder.unbreakable();
        }
        if (glow) {
            builder.glow();
        }
        return builder.build();
    }

    private ItemStack buildItem(String materialName, int amount, String name, List<String> lore,
                                ConfigurationSection enchantments, boolean unbreakable, boolean glow) {
        return buildItem(materialName, amount, name, lore,
                enchantments == null ? Collections.emptyMap() : enchantments.getValues(false),
                unbreakable, glow);
    }

    private Enchantment findEnchantment(String input) {
        if (input == null || input.isBlank()) {
            return null;
        }
        String key = input.toLowerCase(Locale.ROOT).replace("minecraft:", "");
        Enchantment enchantment = Registry.ENCHANTMENT.get(NamespacedKey.minecraft(key));
        if (enchantment != null) {
            return enchantment;
        }
        return Enchantment.getByName(input.toUpperCase(Locale.ROOT));
    }

    private Material matchMaterial(String input) {
        if (input == null || input.isBlank()) {
            return null;
        }
        Material material = Material.matchMaterial(input);
        if (material == null) {
            material = Material.matchMaterial(input.toUpperCase(Locale.ROOT));
        }
        if (material == null || material.isAir()) {
            return null;
        }
        return material;
    }

    private int toInt(Object value, int fallback) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    private boolean toBoolean(Object value) {
        if (value instanceof Boolean bool) {
            return bool;
        }
        return value != null && Boolean.parseBoolean(String.valueOf(value));
    }

    private void registerFallback() {
        register(Kit.builder("starter", "Starter", "Starter", Material.STONE_SWORD)
                .loreDe("&7Ein einfaches Starterset.", "&7Perfekt für den Anfang.")
                .loreEn("&7A simple starter kit.", "&7Perfect for the beginning.")
                .add(new ItemBuilder(Material.STONE_SWORD).build())
                .add(Material.OAK_PLANKS, 16)
                .add(Material.COOKED_BEEF, 8)
                .build());

        register(Kit.builder("knight", "Ritter", "Knight", Material.IRON_SWORD)
                .loreDe("&7Ein scharfes Eisenschwert", "&7und eine eiserne Brustplatte.")
                .loreEn("&7A sharp iron sword", "&7and an iron chestplate.")
                .add(new ItemBuilder(Material.IRON_SWORD).enchant(Enchantment.SHARPNESS, 1).build())
                .add(Material.COOKED_BEEF, 6)
                .armor(null, new ItemBuilder(Material.IRON_CHESTPLATE).build(), null, null)
                .build());

        register(Kit.builder("archer", "Bogenschütze", "Archer", Material.BOW)
                .loreDe("&7Ein starker Bogen mit", "&7vielen Pfeilen.")
                .loreEn("&7A powerful bow with", "&7plenty of arrows.")
                .add(new ItemBuilder(Material.BOW).enchant(Enchantment.POWER, 1).build())
                .add(Material.ARROW, 24)
                .add(Material.STONE_SWORD)
                .armor(null, new ItemBuilder(Material.LEATHER_CHESTPLATE).build(), null, null)
                .build());

        register(Kit.builder("tank", "Panzer", "Tank", Material.IRON_CHESTPLATE)
                .loreDe("&7Viel Rüstung, wenig Tempo.", "&7Du hältst einiges aus.")
                .loreEn("&7Lots of armor, less speed.", "&7You can take a beating.")
                .add(new ItemBuilder(Material.STONE_SWORD).build())
                .add(Material.GOLDEN_APPLE, 1)
                .armor(new ItemBuilder(Material.IRON_HELMET).build(),
                        new ItemBuilder(Material.IRON_CHESTPLATE).build(),
                        new ItemBuilder(Material.IRON_LEGGINGS).build(),
                        new ItemBuilder(Material.IRON_BOOTS).build())
                .build());

        register(Kit.builder("pyro", "Pyromane", "Pyro", Material.FLINT_AND_STEEL)
                .loreDe("&7Feuer und Lava sind deine Freunde.", "&7Vorsicht vor dem eigenen Brand!")
                .loreEn("&7Fire and lava are your friends.", "&7Watch out for your own flames!")
                .add(new ItemBuilder(Material.FLINT_AND_STEEL).build())
                .add(Material.LAVA_BUCKET, 2)
                .add(new ItemBuilder(Material.STONE_SWORD).build())
                .add(Material.COOKED_BEEF, 6)
                .armor(null, new ItemBuilder(Material.CHAINMAIL_CHESTPLATE).build(), null, null)
                .build());

        register(Kit.builder("ender", "Ender", "Ender", Material.ENDER_PEARL)
                .loreDe("&7Enderperlen für schnelle", "&7Positionswechsel.")
                .loreEn("&7Ender pearls for quick", "&7position changes.")
                .add(Material.ENDER_PEARL, 4)
                .add(new ItemBuilder(Material.STONE_SWORD).build())
                .add(Material.OAK_PLANKS, 16)
                .armor(null, new ItemBuilder(Material.LEATHER_CHESTPLATE).build(), null, null)
                .build());

        register(Kit.builder("healer", "Heiler", "Healer", Material.GOLDEN_APPLE)
                .loreDe("&7Goldene Äpfel, um länger", "&7im Kampf zu überleben.")
                .loreEn("&7Golden apples to survive", "&7longer in combat.")
                .add(Material.GOLDEN_APPLE, 4)
                .add(Material.ENCHANTED_GOLDEN_APPLE, 1)
                .add(new ItemBuilder(Material.STONE_SWORD).build())
                .add(Material.COOKED_BEEF, 8)
                .armor(null, new ItemBuilder(Material.LEATHER_CHESTPLATE).build(), null, null)
                .build());
    }

    private void register(Kit kit) {
        kits.put(kit.getId().toLowerCase(Locale.ROOT), kit);
    }

    public String getDefaultKitId() {
        return defaultKit;
    }

    public Kit getKit(String id) {
        if (id == null) {
            return kits.get(defaultKit);
        }
        Kit kit = kits.get(id.toLowerCase(Locale.ROOT));
        return kit == null ? kits.get(defaultKit) : kit;
    }

    public boolean exists(String id) {
        return id != null && kits.containsKey(id.toLowerCase(Locale.ROOT));
    }

    public Collection<Kit> getKits() {
        return kits.values();
    }
}
