package de.felix.skywars.game;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;

import java.util.LinkedHashMap;
import java.util.Map;

public class BlockTracker {

    private static final int MAX_TRACKED_BLOCKS = 250_000;

    private final Map<String, SavedBlock> blocks = new LinkedHashMap<>();

    public void record(Block block) {
        if (block == null) {
            return;
        }
        record(block, block.getBlockData());
    }

    public void record(Block block, BlockData originalData) {
        if (block == null || originalData == null) {
            return;
        }
        World world = block.getWorld();
        if (world == null || blocks.size() >= MAX_TRACKED_BLOCKS) {
            return;
        }
        String key = world.getName() + "," + block.getX() + "," + block.getY() + "," + block.getZ();
        if (blocks.containsKey(key)) {
            return;
        }
        blocks.put(key, new SavedBlock(world.getName(), block.getX(), block.getY(), block.getZ(), originalData));
    }

    public int size() {
        return blocks.size();
    }

    public boolean isEmpty() {
        return blocks.isEmpty();
    }

    public int restore() {
        int restored = 0;
        for (SavedBlock saved : blocks.values()) {
            World world = Bukkit.getWorld(saved.worldName());
            if (world == null) {
                continue;
            }
            try {
                world.getBlockAt(saved.x(), saved.y(), saved.z()).setBlockData(saved.data(), false);
                restored++;
            } catch (Exception ignored) {
            }
        }
        blocks.clear();
        return restored;
    }

    public void clear() {
        blocks.clear();
    }

    private record SavedBlock(String worldName, int x, int y, int z, BlockData data) {
    }
}
