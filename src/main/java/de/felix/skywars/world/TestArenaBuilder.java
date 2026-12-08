package de.felix.skywars.world;

import de.felix.skywars.SkyWarsPlugin;
import de.felix.skywars.arena.Arena;
import de.felix.skywars.arena.GameType;
import de.felix.skywars.arena.ResetMode;
import de.felix.skywars.arena.TeamColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.block.Block;

public final class TestArenaBuilder {

    private static final TeamColor[] TEAMS = {
            TeamColor.RED, TeamColor.BLUE, TeamColor.GREEN, TeamColor.YELLOW
    };
    private static final int[][] DIRECTIONS = {
            {34, 0}, {0, 34}, {-34, 0}, {0, -34}
    };

    private TestArenaBuilder() {
    }

    public static Location build(SkyWarsPlugin plugin, Arena arena, World world) {
        int centerX = 0;
        int centerZ = 0;
        int baseY = Math.min(world.getMaxHeight() - 30, Math.max(world.getMinHeight() + 40, 150));

        world.setTime(1000L);
        world.setStorm(false);
        world.setThundering(false);

        for (TeamColor team : TeamColor.values()) {
            arena.getSpawns(team).clear();
        }
        arena.clearChests();

        buildIsland(world, centerX, baseY, centerZ, 7);

        int[][] centerChests = {{3, 0}, {0, 3}, {-3, 0}, {0, -3}};
        for (int[] offset : centerChests) {
            placeChest(world, centerX + offset[0], baseY + 1, centerZ + offset[1], arena);
        }

        for (int i = 0; i < TEAMS.length; i++) {
            int islandX = centerX + DIRECTIONS[i][0];
            int islandZ = centerZ + DIRECTIONS[i][1];
            buildIsland(world, islandX, baseY, islandZ, 5);

            placeChest(world, islandX + 2, baseY + 1, islandZ, arena);
            arena.addSpawn(TEAMS[i], new Location(world,
                    islandX + 0.5, baseY + 1.0, islandZ + 0.5, 0f, 0f));
        }

        Location waiting = new Location(world, centerX + 0.5, baseY + 1.0, centerZ + 0.5, 0f, 0f);
        arena.setWaitingSpawn(waiting);
        arena.setSpectatorSpawn(new Location(world, centerX + 0.5, baseY + 12.0, centerZ + 0.5, 0f, 0f));
        arena.setWorldName(world.getName());
        arena.setType(GameType.SOLO);
        arena.setMinPlayers(1);
        arena.setMaxTeams(4);
        arena.setVoidY(baseY - 25);
        arena.setResetMode(ResetMode.BLOCKS);
        arena.setServer("");
        arena.setEnabled(true);
        arena.setSetup(true);

        world.setSpawnLocation(centerX, baseY + 1, centerZ);
        WorldBorder border = world.getWorldBorder();
        border.setCenter(centerX, centerZ);
        border.setSize(400);
        world.save();

        plugin.getArenaManager().save(arena);
        return waiting;
    }

    private static void buildIsland(World world, int centerX, int baseY, int centerZ, int radius) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius) {
                    continue;
                }
                setBlock(world, centerX + dx, baseY, centerZ + dz, Material.GRASS_BLOCK);
                setBlock(world, centerX + dx, baseY - 1, centerZ + dz, Material.DIRT);
                setBlock(world, centerX + dx, baseY - 2, centerZ + dz, Material.DIRT);
                setBlock(world, centerX + dx, baseY - 3, centerZ + dz, Material.STONE);
                for (int y = baseY + 1; y <= baseY + 7; y++) {
                    setBlock(world, centerX + dx, y, centerZ + dz, Material.AIR);
                }
            }
        }
    }

    private static void placeChest(World world, int x, int y, int z, Arena arena) {
        Block block = world.getBlockAt(x, y, z);
        block.setType(Material.CHEST, false);
        arena.addChest(block.getLocation());
    }

    private static void setBlock(World world, int x, int y, int z, Material material) {
        if (y < world.getMinHeight() || y >= world.getMaxHeight()) {
            return;
        }
        Block block = world.getBlockAt(x, y, z);
        if (block.getType() != material) {
            block.setType(material, false);
        }
    }
}
