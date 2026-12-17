package de.felix.skywars.stats;

import java.util.Locale;
import java.util.UUID;

public class PlayerStats {

    private final UUID uuid;
    private String name;
    private int kills;
    private int deaths;
    private int wins;
    private int losses;
    private int games;
    private int weeklyKills;
    private int weeklyDeaths;
    private int weeklyWins;
    private int weeklyLosses;
    private int weeklyGames;
    private String weekKey;
    private int elo = 1000;
    private int rankedGames;

    public PlayerStats(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name;
    }

    public UUID getUuid() {
        return uuid;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name != null && !name.isBlank()) {
            this.name = name;
        }
    }

    public int getKills() {
        return kills;
    }

    public void setKills(int kills) {
        this.kills = Math.max(0, kills);
    }

    public int getDeaths() {
        return deaths;
    }

    public void setDeaths(int deaths) {
        this.deaths = Math.max(0, deaths);
    }

    public int getWins() {
        return wins;
    }

    public void setWins(int wins) {
        this.wins = Math.max(0, wins);
    }

    public int getLosses() {
        return losses;
    }

    public void setLosses(int losses) {
        this.losses = Math.max(0, losses);
    }

    public int getGames() {
        return games;
    }

    public void setGames(int games) {
        this.games = Math.max(0, games);
    }

    public int getElo() {
        return elo;
    }

    public void setElo(int elo) {
        this.elo = Math.max(0, elo);
    }

    public int getRankedGames() {
        return rankedGames;
    }

    public void setRankedGames(int rankedGames) {
        this.rankedGames = Math.max(0, rankedGames);
    }

    public void addRankedGame() {
        this.rankedGames++;
    }

    public String getKdr() {
        return String.format(Locale.US, "%.2f", getKdrValue());
    }

    public double getKdrValue() {
        return deaths == 0 ? kills : (double) kills / (double) deaths;
    }

    public int getWeeklyKills() {
        return weeklyKills;
    }

    public void setWeeklyKills(int weeklyKills) {
        this.weeklyKills = Math.max(0, weeklyKills);
    }

    public int getWeeklyDeaths() {
        return weeklyDeaths;
    }

    public void setWeeklyDeaths(int weeklyDeaths) {
        this.weeklyDeaths = Math.max(0, weeklyDeaths);
    }

    public int getWeeklyWins() {
        return weeklyWins;
    }

    public void setWeeklyWins(int weeklyWins) {
        this.weeklyWins = Math.max(0, weeklyWins);
    }

    public int getWeeklyLosses() {
        return weeklyLosses;
    }

    public void setWeeklyLosses(int weeklyLosses) {
        this.weeklyLosses = Math.max(0, weeklyLosses);
    }

    public int getWeeklyGames() {
        return weeklyGames;
    }

    public void setWeeklyGames(int weeklyGames) {
        this.weeklyGames = Math.max(0, weeklyGames);
    }

    public String getWeekKey() {
        return weekKey;
    }

    public void setWeekKey(String weekKey) {
        this.weekKey = weekKey;
    }

    public String getWeeklyKdr() {
        return String.format(Locale.US, "%.2f", getWeeklyKdrValue());
    }

    public double getWeeklyKdrValue() {
        return weeklyDeaths == 0 ? weeklyKills : (double) weeklyKills / (double) weeklyDeaths;
    }

    public void resetWeek(String weekKey) {
        this.weekKey = weekKey;
        this.weeklyKills = 0;
        this.weeklyDeaths = 0;
        this.weeklyWins = 0;
        this.weeklyLosses = 0;
        this.weeklyGames = 0;
    }
}
