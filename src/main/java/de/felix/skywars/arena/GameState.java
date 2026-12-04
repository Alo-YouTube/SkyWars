package de.felix.skywars.arena;

public enum GameState {

    WAITING,
    STARTING,
    RUNNING,
    ENDING;

    public String getMessageKey() {
        return "status." + name().toLowerCase(java.util.Locale.ROOT);
    }
}
