package com.beachbox.item.manager;

import com.beachbox.item.BeachBoxItem;
import com.beachbox.item.stat.StatType;
import com.beachbox.item.stat.Stats;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mana pool used by skills.
 * <p>
 * Maximum mana = base ({@code mana.base-max}) + the MAX_MANA stat of the worn / held items + a permanent per-player
 * bonus that admins grant with {@code /mana add}. The bonus is stored in {@code plugins/BeachBoxItem/mana.yml}.
 */
public final class ManaManager {

    private final BeachBoxItem plugin;
    private final File file;
    private final Map<UUID, Double> mana = new ConcurrentHashMap<>();
    private final Map<UUID, Double> bonus = new ConcurrentHashMap<>();

    public ManaManager(BeachBoxItem plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "mana.yml");
        load();
    }

    public boolean enabled() {
        return plugin.getConfig().getBoolean("mana.enabled", true);
    }

    public double base() {
        return plugin.getConfig().getDouble("mana.base-max", 100);
    }

    // ------------------------------------------------------------------------------------ capacity

    public double bonus(UUID id) {
        return bonus.getOrDefault(id, 0.0);
    }

    /** Sets the permanent capacity bonus of a player (also for offline players) and saves it. */
    public void setBonus(UUID id, double value) {
        if (value == 0) bonus.remove(id);
        else bonus.put(id, value);
        save();
    }

    public double max(Player p, Stats s) {
        return Math.max(1, base() + s.get(StatType.MAX_MANA) + bonus(p.getUniqueId()));
    }

    // -------------------------------------------------------------------------------------- current

    public double get(Player p, Stats s) {
        double max = max(p, s);
        return Math.min(max, mana.getOrDefault(p.getUniqueId(), max));
    }

    public boolean has(Player p, Stats s, double cost) {
        return get(p, s) + 1e-6 >= cost;
    }

    public void take(Player p, Stats s, double cost) {
        mana.put(p.getUniqueId(), Math.max(0, get(p, s) - cost));
    }

    public void add(Player p, Stats s, double amount) {
        mana.put(p.getUniqueId(), Math.min(max(p, s), get(p, s) + amount));
    }

    /** Refills the pool completely (/manarepair). */
    public void fill(Player p, Stats s) {
        mana.put(p.getUniqueId(), max(p, s));
    }

    /** Called every 10 ticks (half a second). */
    public void regen(Player p, Stats s) {
        double perSecond = plugin.getConfig().getDouble("mana.base-regen", 2.0) + s.get(StatType.MANA_REGENERATION);
        add(p, s, perSecond * 0.5);
    }

    public void forget(UUID id) {
        mana.remove(id);
    }

    // ------------------------------------------------------------------------------------ storage

    private void load() {
        if (!file.exists()) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection s = y.getConfigurationSection("bonus");
        if (s == null) return;
        for (String key : s.getKeys(false)) {
            try {
                double v = s.getDouble(key);
                if (v != 0) bonus.put(UUID.fromString(key), v);
            } catch (IllegalArgumentException ignored) {
                // skip corrupt entry
            }
        }
    }

    public synchronized void save() {
        YamlConfiguration y = new YamlConfiguration();
        for (Map.Entry<UUID, Double> e : bonus.entrySet()) {
            if (e.getValue() != 0) y.set("bonus." + e.getKey(), e.getValue());
        }
        try {
            plugin.getDataFolder().mkdirs();
            y.save(file);
        } catch (IOException ex) {
            plugin.getLogger().warning("Could not save mana.yml: " + ex.getMessage());
        }
    }
}
