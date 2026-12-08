package de.felix.skywars.arena;

import java.util.Locale;

public enum ResetMode {

    PRESET,
    BLOCKS,
    OFF;

    public static ResetMode parse(String input) {
        if (input == null) {
            return null;
        }
        return switch (input.trim().toLowerCase(Locale.ROOT)) {
            case "preset", "world", "template", "regenerate" -> PRESET;
            case "blocks", "block", "classic", "tracking" -> BLOCKS;
            case "off", "false", "none", "disabled" -> OFF;
            default -> null;
        };
    }

    public String getConfigValue() {
        return name().toLowerCase(Locale.ROOT);
    }
}
