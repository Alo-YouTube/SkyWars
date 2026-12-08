package de.felix.skywars.stats;

public enum Rank {

    DIAMOND("P", "Diamond", "#1E3A8A", 3.00),
    GOLD("G", "Gold", "#FFD700", 2.00),
    BRONZE("B", "Bronze", "#CD7F32", 1.25),
    KUPFER("K", "Kupfer", "#B87333", 0.75),
    UNRANKED("U", "Unranked", "#9E9E9E", Double.NEGATIVE_INFINITY);

    private final String tag;
    private final String displayName;
    private final String color;
    private final double minKdr;

    Rank(String tag, String displayName, String color, double minKdr) {
        this.tag = tag;
        this.displayName = displayName;
        this.color = color;
        this.minKdr = minKdr;
    }

    public String getTag() {
        return "{" + tag + "}";
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDisplay() {
        return "&" + color + getTag() + " " + displayName;
    }

    public double getMinKdr() {
        return minKdr;
    }

    public static Rank of(PlayerStats stats) {
        if (stats == null) {
            return UNRANKED;
        }
        if (stats.getGames() <= 0) {
            return KUPFER;
        }
        double kdr = stats.getKdrValue();
        for (Rank rank : values()) {
            if (rank != UNRANKED && kdr >= rank.minKdr) {
                return rank;
            }
        }
        return UNRANKED;
    }
}
