package de.felix.skywars.arena;

public enum GameType {

    SOLO("Solo", "Solo", 1),
    DUO("Duo", "Duo", 2);

    private final String german;
    private final String english;
    private final int teamSize;

    GameType(String german, String english, int teamSize) {
        this.german = german;
        this.english = english;
        this.teamSize = teamSize;
    }

    public int getTeamSize() {
        return teamSize;
    }

    public String getDisplay(String locale) {
        return "en".equalsIgnoreCase(locale) ? english : german;
    }

    public static GameType parse(String input) {
        if (input == null) {
            return null;
        }
        for (GameType type : values()) {
            if (type.name().equalsIgnoreCase(input)) {
                return type;
            }
        }
        return null;
    }
}
