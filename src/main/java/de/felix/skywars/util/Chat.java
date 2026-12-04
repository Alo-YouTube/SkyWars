package de.felix.skywars.util;

import org.bukkit.ChatColor;

public final class Chat {

    private Chat() {
    }

    public static String color(String input) {
        return input == null ? "" : ChatColor.translateAlternateColorCodes('&', input);
    }

    public static String strip(String input) {
        return ChatColor.stripColor(color(input));
    }
}
