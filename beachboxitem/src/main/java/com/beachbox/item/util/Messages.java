package com.beachbox.item.util;

import com.beachbox.item.BeachBoxItem;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Loads plugins/BeachBoxItem/language.yml and resolves messages with placeholders.
 * Every player facing chat / action bar text comes from that file.
 */
public final class Messages {

    private final BeachBoxItem plugin;
    private FileConfiguration cfg;

    public Messages(BeachBoxItem plugin) {
        this.plugin = plugin;
        reload();
    }

    /** (Re)loads language.yml, creating it from the jar on first run. */
    public void reload() {
        File file = new File(plugin.getDataFolder(), "language.yml");
        if (!file.exists()) {
            try {
                plugin.saveResource("language.yml", false);
            } catch (Throwable ignored) {
                // fall through to an empty configuration
            }
        }
        cfg = YamlConfiguration.loadConfiguration(file);
    }

    /** Resolved (coloured) message for a key. Unknown keys return the key itself. */
    public String get(String key, String... placeholders) {
        String raw = cfg.getString(key);
        if (raw == null) return key;
        return apply(Text.color(raw), placeholders);
    }

    /** Same as {@link #get} but the result is converted to small caps (action bars). */
    public String getSmall(String key, String... placeholders) {
        return Text.smallCaps(get(key, placeholders));
    }

    /** Coloured lines of a YAML list key (used for the help text). */
    public List<String> list(String key, String... placeholders) {
        List<String> out = new ArrayList<>();
        for (String line : cfg.getStringList(key)) out.add(apply(Text.color(line), placeholders));
        return out;
    }

    /** Sends a message from language.yml to a sender. */
    public void send(CommandSender to, String key, String... placeholders) {
        to.sendMessage(get(key, placeholders));
    }

    /** Coloured prefix, resolved without recursing into {@link #apply}. */
    private String prefixValue() {
        String p = cfg.getString("prefix");
        return p == null ? "" : Text.color(p);
    }

    private String apply(String message, String... placeholders) {
        String out = message.replace("{prefix}", prefixValue());
        for (int i = 0; i + 1 < placeholders.length; i += 2) {
            String value = placeholders[i + 1];
            out = out.replace("{" + placeholders[i] + "}", value == null ? "" : value);
        }
        return out;
    }
}
