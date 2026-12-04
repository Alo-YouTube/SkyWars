package de.felix.skywars.game;

import de.felix.skywars.arena.TeamColor;
import de.felix.skywars.kit.KitManager;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

public class SWPlayer {

    private final UUID uuid;
    private final String name;
    private TeamColor team;
    private boolean alive = true;
    private boolean spectator = false;
    private int kills = 0;
    private String kitId = KitManager.DEFAULT_KIT;

    private ItemStack[] savedContents = new ItemStack[0];
    private ItemStack[] savedArmor = new ItemStack[0];
    private int savedLevel;
    private float savedExp;
    private GameMode savedGameMode = GameMode.SURVIVAL;
    private Location savedLocation;

    public SWPlayer(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name;
    }

    public UUID getUuid() {
        return uuid;
    }

    public String getName() {
        return name;
    }

    public TeamColor getTeam() {
        return team;
    }

    public void setTeam(TeamColor team) {
        this.team = team;
    }

    public boolean isAlive() {
        return alive;
    }

    public void setAlive(boolean alive) {
        this.alive = alive;
    }

    public boolean isSpectator() {
        return spectator;
    }

    public void setSpectator(boolean spectator) {
        this.spectator = spectator;
    }

    public int getKills() {
        return kills;
    }

    public void addKill() {
        this.kills++;
    }

    public String getKitId() {
        return kitId;
    }

    public void setKitId(String kitId) {
        this.kitId = kitId;
    }

    public void saveState(Player player) {
        this.savedContents = copy(player.getInventory().getContents());
        this.savedArmor = copy(player.getInventory().getArmorContents());
        this.savedLevel = player.getLevel();
        this.savedExp = player.getExp();
        this.savedGameMode = player.getGameMode();
        this.savedLocation = player.getLocation().clone();
    }

    public void restore(Player player) {
        player.getInventory().setContents(copy(savedContents));
        player.getInventory().setArmorContents(copy(savedArmor));
        player.setLevel(savedLevel);
        player.setExp(savedExp);
        player.setGameMode(savedGameMode);
        player.setFireTicks(0);
        player.setHealth(20.0);
        player.setFoodLevel(20);
        player.setSaturation(20f);
        if (savedLocation != null && savedLocation.getWorld() != null) {
            player.teleport(savedLocation);
        }
    }

    private ItemStack[] copy(ItemStack[] source) {
        if (source == null) {
            return new ItemStack[0];
        }
        ItemStack[] result = new ItemStack[source.length];
        for (int i = 0; i < source.length; i++) {
            result[i] = source[i] == null ? null : source[i].clone();
        }
        return result;
    }
}
