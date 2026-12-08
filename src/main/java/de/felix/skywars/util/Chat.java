package de.felix.skywars.util;

import org.bukkit.ChatColor;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Chat {

    private static final Pattern HEX = Pattern.compile("&#([0-9A-Fa-f]{6})");

    private Chat() {
    }

    public static String color(String input) {
        return input == null ? "" : ChatColor.translateAlternateColorCodes('&', translateHex(input));
    }

    public static String strip(String input) {
        return ChatColor.stripColor(color(input));
    }

    private static String translateHex(String input) {
        Matcher matcher = HEX.matcher(input);
        StringBuffer buffer = new StringBuffer();
        while (matcher.find()) {
            StringBuilder replacement = new StringBuilder("\u00a7x");
            for (char digit : matcher.group(1).toCharArray()) {
                replacement.append('\u00a7').append(digit);
            }
            matcher.appendReplacement(buffer, Matcher.quoteReplacement(replacement.toString()));
        }
        matcher.appendTail(buffer);
        return buffer.toString();
    }
}
