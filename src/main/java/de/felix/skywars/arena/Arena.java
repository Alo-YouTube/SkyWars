package de.felix.skywars.arena;

import de.felix.skywars.config.Settings;
import de.felix.skywars.util.LocationUtil;
import org.bukkit.Location;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Arena {

    private final String name;
    private String worldName;
    private GameType type;
    private boolean enabled;
    private boolean setup;
    private Location waitingSpawn;
    private Location spectatorSpawn;
    private int minPlayers;
    private int maxTeams;
    private int voidY;
    private ResetMode resetMode;
    private Boolean ranked;
    private String server;
    private final Map<TeamColor, List<Location>> teamSpawns;
    private final List<Location> chests;

    public Arena(String name, String worldName) {
        this.name = name;
        this.worldName = worldName;
        this.type = GameType.SOLO;
        this.enabled = false;
        this.setup = false;
        this.minPlayers = 0;
        this.maxTeams = 0;
        this.resetMode = null;
        this.server = "";
        this.teamSpawns = new EnumMap<>(TeamColor.class);
        this.chests = new ArrayList<>();
    }

    public String getName() {
        return name;
    }

    public String getWorldName() {
        return worldName;
    }

    public void setWorldName(String worldName) {
        this.worldName = worldName;
    }

    public GameType getType() {
        return type;
    }

    public void setType(GameType type) {
        this.type = type;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isSetup() {
        return setup;
    }

    public void setSetup(boolean setup) {
        this.setup = setup;
    }

    public Location getWaitingSpawn() {
        return waitingSpawn;
    }

    public void setWaitingSpawn(Location waitingSpawn) {
        this.waitingSpawn = waitingSpawn;
    }

    public Location getSpectatorSpawn() {
        return spectatorSpawn;
    }

    public void setSpectatorSpawn(Location spectatorSpawn) {
        this.spectatorSpawn = spectatorSpawn;
    }

    public int getMinPlayers() {
        return minPlayers;
    }

    public void setMinPlayers(int minPlayers) {
        this.minPlayers = Math.max(0, minPlayers);
    }

    public int getMaxTeams() {
        return maxTeams;
    }

    public void setMaxTeams(int maxTeams) {
        this.maxTeams = Math.max(0, Math.min(TeamColor.values().length, maxTeams));
    }

    public int getVoidY() {
        return voidY;
    }

    public void setVoidY(int voidY) {
        this.voidY = voidY;
    }

    public ResetMode getResetMode() {
        return resetMode;
    }

    public void setResetMode(ResetMode resetMode) {
        this.resetMode = resetMode;
    }

    public ResetMode getEffectiveResetMode(Settings settings) {
        if (resetMode != null) {
            return resetMode;
        }
        return settings == null ? ResetMode.BLOCKS : settings.getResetMode();
    }

    public Boolean getRanked() {
        return ranked;
    }

    public void setRanked(Boolean ranked) {
        this.ranked = ranked;
    }

    public boolean isEffectiveRanked(Settings settings) {
        if (ranked != null) {
            return ranked;
        }
        return settings != null && settings.isDefaultRanked();
    }

    public String getServer() {
        return server == null ? "" : server;
    }

    public void setServer(String server) {
        this.server = server == null ? "" : server;
    }

    public boolean hasServer() {
        return server != null && !server.isBlank();
    }

    public int getEffectiveMinPlayers(Settings settings) {
        if (minPlayers > 0) {
            return minPlayers;
        }
        return type == GameType.DUO ? settings.getMinPlayersDuo() : settings.getMinPlayersSolo();
    }

    public int getEffectiveMaxTeams(Settings settings) {
        int configured = maxTeams > 0 ? maxTeams : settings.getMaxTeams();
        return Math.max(1, Math.min(TeamColor.values().length, configured));
    }

    public int getEffectiveMaxPlayers(Settings settings) {
        return getEffectiveMaxTeams(settings) * type.getTeamSize();
    }

    public List<Location> getSpawns(TeamColor team) {
        return teamSpawns.computeIfAbsent(team, key -> new ArrayList<>());
    }

    public void addSpawn(TeamColor team, Location location) {
        getSpawns(team).add(location);
    }

    public boolean removeLastSpawn(TeamColor team) {
        List<Location> spawns = teamSpawns.get(team);
        if (spawns == null || spawns.isEmpty()) {
            return false;
        }
        spawns.remove(spawns.size() - 1);
        return true;
    }

    public int getSpawnCount(TeamColor team) {
        List<Location> spawns = teamSpawns.get(team);
        return spawns == null ? 0 : spawns.size();
    }

    public int getTotalSpawns() {
        int total = 0;
        for (List<Location> spawns : teamSpawns.values()) {
            total += spawns.size();
        }
        return total;
    }

    public boolean hasAnySpawn() {
        return getTotalSpawns() > 0;
    }

    public Location getSpawn(TeamColor team, int index) {
        List<Location> spawns = teamSpawns.get(team);
        if (spawns != null && !spawns.isEmpty()) {
            return spawns.get(Math.min(index, spawns.size() - 1));
        }
        for (List<Location> others : teamSpawns.values()) {
            if (!others.isEmpty()) {
                return others.get(Math.min(index, others.size() - 1));
            }
        }
        return waitingSpawn;
    }

    public Map<TeamColor, List<Location>> getTeamSpawns() {
        return teamSpawns;
    }

    public List<Location> getChests() {
        return chests;
    }

    public Set<String> getWorldNames() {
        Set<String> names = new HashSet<>();
        addWorldName(names, worldName);
        addLocationWorld(names, waitingSpawn);
        addLocationWorld(names, spectatorSpawn);
        for (List<Location> spawns : teamSpawns.values()) {
            for (Location spawn : spawns) {
                addLocationWorld(names, spawn);
            }
        }
        for (Location chest : chests) {
            addLocationWorld(names, chest);
        }
        return names;
    }

    private static void addWorldName(Set<String> names, String worldName) {
        if (worldName != null && !worldName.isBlank()) {
            names.add(worldName);
        }
    }

    private static void addLocationWorld(Set<String> names, Location location) {
        if (location != null && location.getWorld() != null) {
            addWorldName(names, location.getWorld().getName());
        }
    }

    public void addChest(Location location) {
        String key = LocationUtil.blockKey(location);
        for (Location existing : chests) {
            if (LocationUtil.blockKey(existing).equals(key)) {
                return;
            }
        }
        chests.add(LocationUtil.blockLocation(location));
    }

    public void clearChests() {
        chests.clear();
    }

    public void clearSpawns() {
        teamSpawns.clear();
    }

    public boolean isReady() {
        return enabled && waitingSpawn != null && spectatorSpawn != null && hasAnySpawn() && !chests.isEmpty();
    }

    public List<String> getMissingSetupParts() {
        List<String> missing = new ArrayList<>();
        if (!enabled) {
            missing.add("enabled");
        }
        if (waitingSpawn == null) {
            missing.add("waiting-spawn");
        }
        if (spectatorSpawn == null) {
            missing.add("spectator-spawn");
        }
        if (!hasAnySpawn()) {
            missing.add("team-spawns");
        }
        if (chests.isEmpty()) {
            missing.add("chests");
        }
        return missing;
    }
}
