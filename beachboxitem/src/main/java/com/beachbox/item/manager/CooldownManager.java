package com.beachbox.item.manager;

import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Simple per-player named cooldowns. */
public final class CooldownManager {

    private final Map<UUID, Map<String, Long>> map = new ConcurrentHashMap<>();

    /** Remaining cooldown in seconds (0 when ready). */
    public double remaining(Player p, String key) {
        Map<String, Long> m = map.get(p.getUniqueId());
        if (m == null) return 0;
        Long until = m.get(key);
        if (until == null) return 0;
        long left = until - System.currentTimeMillis();
        if (left <= 0) {
            m.remove(key);
            return 0;
        }
        return left / 1000.0;
    }

    public boolean ready(Player p, String key) {
        return remaining(p, key) <= 0;
    }

    public void set(Player p, String key, double seconds) {
        if (seconds <= 0) return;
        map.computeIfAbsent(p.getUniqueId(), k -> new ConcurrentHashMap<>())
                .put(key, System.currentTimeMillis() + (long) (seconds * 1000));
    }

    public void clear(UUID id) {
        map.remove(id);
    }

    public void clearAll(Player p) {
        map.remove(p.getUniqueId());
    }
}
