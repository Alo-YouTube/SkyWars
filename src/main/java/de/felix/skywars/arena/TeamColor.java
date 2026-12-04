package de.felix.skywars.arena;

import org.bukkit.ChatColor;
import org.bukkit.Material;

public enum TeamColor {

    RED("Rot", "Red", ChatColor.RED, Material.RED_WOOL),
    BLUE("Blau", "Blue", ChatColor.BLUE, Material.BLUE_WOOL),
    GREEN("Grün", "Green", ChatColor.GREEN, Material.GREEN_WOOL),
    YELLOW("Gelb", "Yellow", ChatColor.YELLOW, Material.YELLOW_WOOL),
    ORANGE("Orange", "Orange", ChatColor.GOLD, Material.ORANGE_WOOL),
    PURPLE("Lila", "Purple", ChatColor.DARK_PURPLE, Material.PURPLE_WOOL),
    PINK("Pink", "Pink", ChatColor.LIGHT_PURPLE, Material.PINK_WOOL),
    CYAN("Türkis", "Cyan", ChatColor.DARK_AQUA, Material.CYAN_WOOL),
    GRAY("Grau", "Gray", ChatColor.DARK_GRAY, Material.GRAY_WOOL),
    LIME("Hellgrün", "Lime", ChatColor.GREEN, Material.LIME_WOOL),
    MAGENTA("Magenta", "Magenta", ChatColor.LIGHT_PURPLE, Material.MAGENTA_WOOL),
    WHITE("Weiß", "White", ChatColor.WHITE, Material.WHITE_WOOL);

    private final String german;
    private final String english;
    private final ChatColor color;
    private final Material wool;

    TeamColor(String german, String english, ChatColor color, Material wool) {
        this.german = german;
        this.english = english;
        this.color = color;
        this.wool = wool;
    }

    public String getDisplay(String locale) {
        return "en".equalsIgnoreCase(locale) ? english : german;
    }

    public ChatColor getColor() {
        return color;
    }

    public Material getWool() {
        return wool;
    }

    public String getColoredName(String locale) {
        return color + getDisplay(locale);
    }

    public static TeamColor parse(String input) {
        if (input == null) {
            return null;
        }
        for (TeamColor team : values()) {
            if (team.name().equalsIgnoreCase(input) || team.english.equalsIgnoreCase(input) || team.german.equalsIgnoreCase(input)) {
                return team;
            }
        }
        return null;
    }
}
