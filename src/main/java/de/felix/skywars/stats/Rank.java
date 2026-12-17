package de.felix.skywars.stats;

public enum Rank {

    LEGEND("L", "Legend", "#8A2BE2", 1),
    CHAMPION("C", "Champion", "#33CCFF", 3),
    MASTER("M", "Master", "#FF0000", 5),
    ELITE("E", "Elite", "#FF66CC", 10),
    PRO("P", "Pro", "#32CD32", 20),
    NONE("", "Unranked", "#9E9E9E", Integer.MAX_VALUE);

    private final String tag;
    private final String displayName;
    private final String color;
    private final int maxPosition;

    Rank(String tag, String displayName, String color, int maxPosition) {
        this.tag = tag;
        this.displayName = displayName;
        this.color = color;
        this.maxPosition = maxPosition;
    }

    public String getTag() {
        return tag.isEmpty() ? "" : "{" + tag + "}";
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDisplay() {
        String prefix = "&" + color;
        if (tag.isEmpty()) {
            return prefix + displayName;
        }
        return prefix + getTag() + " " + displayName;
    }

    public int getMaxPosition() {
        return maxPosition;
    }

    public static Rank forPosition(int position) {
        if (position <= 0) {
            return NONE;
        }
        for (Rank rank : values()) {
            if (rank != NONE && position <= rank.maxPosition) {
                return rank;
            }
        }
        return NONE;
    }
}
