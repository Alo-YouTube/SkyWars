package de.felix.skywars.loot;

import de.felix.skywars.util.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.Random;

public class LootItem {

    private final Material material;
    private final int weight;
    private final int minAmount;
    private final int maxAmount;

    public LootItem(Material material, int weight, int minAmount, int maxAmount) {
        this.material = material;
        this.weight = Math.max(1, weight);
        this.minAmount = Math.max(1, minAmount);
        this.maxAmount = Math.max(this.minAmount, maxAmount);
    }

    public int getWeight() {
        return weight;
    }

    public ItemStack create(Random random) {
        int amount = minAmount + random.nextInt(maxAmount - minAmount + 1);
        Material type = material;
        if (type == null || type.isAir()) {
            type = Material.STONE;
        }
        amount = Math.min(amount, Math.max(1, type.getMaxStackSize()));
        return new ItemBuilder(type, amount).build();
    }
}
