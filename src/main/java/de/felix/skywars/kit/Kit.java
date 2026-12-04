package de.felix.skywars.kit;

import de.felix.skywars.util.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Kit {

    private final String id;
    private final String nameDe;
    private final String nameEn;
    private final Material icon;
    private final List<String> loreDe;
    private final List<String> loreEn;
    private final List<ItemStack> items;
    private ItemStack helmet;
    private ItemStack chestplate;
    private ItemStack leggings;
    private ItemStack boots;

    public Kit(String id, String nameDe, String nameEn, Material icon, List<String> loreDe, List<String> loreEn, List<ItemStack> items) {
        this.id = id;
        this.nameDe = nameDe;
        this.nameEn = nameEn;
        this.icon = icon;
        this.loreDe = loreDe;
        this.loreEn = loreEn;
        this.items = items;
    }

    public String getId() {
        return id;
    }

    public String getName(String locale) {
        return "en".equalsIgnoreCase(locale) ? nameEn : nameDe;
    }

    public Material getIcon() {
        return icon;
    }

    public List<String> getLore(String locale) {
        return "en".equalsIgnoreCase(locale) ? loreEn : loreDe;
    }

    public List<ItemStack> getItems() {
        return items;
    }

    public ItemStack getHelmet() {
        return helmet;
    }

    public ItemStack getChestplate() {
        return chestplate;
    }

    public ItemStack getLeggings() {
        return leggings;
    }

    public ItemStack getBoots() {
        return boots;
    }

    public Kit armor(ItemStack helmet, ItemStack chestplate, ItemStack leggings, ItemStack boots) {
        this.helmet = helmet;
        this.chestplate = chestplate;
        this.leggings = leggings;
        this.boots = boots;
        return this;
    }

    public void apply(Player player) {
        for (ItemStack item : items) {
            player.getInventory().addItem(item.clone());
        }
        if (helmet != null) {
            player.getInventory().setHelmet(helmet.clone());
        }
        if (chestplate != null) {
            player.getInventory().setChestplate(chestplate.clone());
        }
        if (leggings != null) {
            player.getInventory().setLeggings(leggings.clone());
        }
        if (boots != null) {
            player.getInventory().setBoots(boots.clone());
        }
    }

    public static Builder builder(String id, String nameDe, String nameEn, Material icon) {
        return new Builder(id, nameDe, nameEn, icon);
    }

    public static class Builder {

        private final String id;
        private final String nameDe;
        private final String nameEn;
        private final Material icon;
        private List<String> loreDe = new ArrayList<>();
        private List<String> loreEn = new ArrayList<>();
        private final List<ItemStack> items = new ArrayList<>();
        private ItemStack helmet;
        private ItemStack chestplate;
        private ItemStack leggings;
        private ItemStack boots;

        private Builder(String id, String nameDe, String nameEn, Material icon) {
            this.id = id;
            this.nameDe = nameDe;
            this.nameEn = nameEn;
            this.icon = icon;
        }

        public Builder loreDe(String... lines) {
            this.loreDe = Arrays.asList(lines);
            return this;
        }

        public Builder loreEn(String... lines) {
            this.loreEn = Arrays.asList(lines);
            return this;
        }

        public Builder add(ItemStack item) {
            this.items.add(item);
            return this;
        }

        public Builder add(Material material) {
            return add(material, 1);
        }

        public Builder add(Material material, int amount) {
            this.items.add(new ItemBuilder(material, amount).build());
            return this;
        }

        public Builder armor(ItemStack helmet, ItemStack chestplate, ItemStack leggings, ItemStack boots) {
            this.helmet = helmet;
            this.chestplate = chestplate;
            this.leggings = leggings;
            this.boots = boots;
            return this;
        }

        public Kit build() {
            Kit kit = new Kit(id, nameDe, nameEn, icon, loreDe, loreEn, items);
            kit.armor(helmet, chestplate, leggings, boots);
            return kit;
        }
    }
}
