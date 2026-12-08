package de.felix.skywars.config;

import de.felix.skywars.SkyWarsPlugin;
import de.felix.skywars.util.Chat;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class Messages {

    private final SkyWarsPlugin plugin;
    private FileConfiguration config;
    private String locale;

    public Messages(SkyWarsPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        File file = new File(plugin.getDataFolder(), "messages.yml");
        if (!file.exists()) {
            plugin.saveResource("messages.yml", false);
        }
        config = YamlConfiguration.loadConfiguration(file);
        applyDefaults(file);
        String configured = config.getString("locale", "de");
        locale = "en".equalsIgnoreCase(configured) ? "en" : "de";
    }

    private void applyDefaults(File file) {
        try (InputStream stream = plugin.getResource("messages.yml")) {
            if (stream == null) {
                return;
            }
            YamlConfiguration defaults = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(stream, StandardCharsets.UTF_8));
            boolean changed = false;
            for (String key : defaults.getKeys(true)) {
                if (defaults.isConfigurationSection(key) || config.contains(key)) {
                    continue;
                }
                config.set(key, defaults.get(key));
                changed = true;
            }
            if (changed) {
                config.save(file);
            }
        } catch (IOException exception) {
            plugin.getLogger().warning("Could not update messages.yml defaults: " + exception.getMessage());
        }
    }

    public String getLocale() {
        return locale;
    }

    public String getPrefix() {
        return Chat.color(config.getString("prefix." + locale, ""));
    }

    public String raw(String key, Object... placeholders) {
        String value = config.getString(locale + "." + key);
        if (value == null) {
            value = config.getString("de." + key);
        }
        if (value == null) {
            value = key;
        }
        return Chat.color(fill(value, placeholders));
    }

    public String get(String key, Object... placeholders) {
        return getPrefix() + raw(key, placeholders);
    }

    public void send(CommandSender sender, String key, Object... placeholders) {
        sender.sendMessage(get(key, placeholders));
    }

    public void sendRaw(CommandSender sender, String key, Object... placeholders) {
        sender.sendMessage(raw(key, placeholders));
    }

    private String fill(String value, Object... placeholders) {
        if (placeholders == null || placeholders.length == 0) {
            return value;
        }
        String result = value;
        for (int i = 0; i < placeholders.length; i++) {
            result = result.replace("{" + i + "}", String.valueOf(placeholders[i]));
        }
        return result;
    }

    public List<String> rawList(String key) {
        List<String> values = config.getStringList(locale + "." + key);
        if (values == null || values.isEmpty()) {
            values = config.getStringList("de." + key);
        }
        if (values == null || values.isEmpty()) {
            return List.of();
        }
        List<String> colored = new ArrayList<>();
        for (String line : values) {
            colored.add(Chat.color(line));
        }
        return colored;
    }
}
