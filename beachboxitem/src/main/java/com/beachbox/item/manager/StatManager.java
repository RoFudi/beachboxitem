package com.beachbox.item.manager;

import com.beachbox.item.data.ItemData;
import com.beachbox.item.stat.StatType;
import com.beachbox.item.stat.Stats;
import org.bukkit.Material;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;

import java.util.EnumMap;
import java.util.Map;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Computes (and briefly caches) the total stats of entities. */
public final class StatManager {

    private static final long TTL_MS = 100;

    private record Snapshot(long time, Stats stats) {
    }

    private final Map<UUID, Snapshot> cache = new ConcurrentHashMap<>();

    public Stats of(LivingEntity entity) {
        if (entity instanceof Player p) {
            Snapshot s = cache.get(p.getUniqueId());
            long now = System.currentTimeMillis();
            if (s != null && now - s.time < TTL_MS) return s.stats;
            Stats fresh = compute(entity);
            cache.put(p.getUniqueId(), new Snapshot(now, fresh));
            return fresh;
        }
        return compute(entity);
    }

    /** Always recalculates (used by the periodic player task). */
    public Stats refresh(Player p) {
        Stats fresh = compute(p);
        cache.put(p.getUniqueId(), new Snapshot(System.currentTimeMillis(), fresh));
        return fresh;
    }

    public void invalidate(UUID id) {
        cache.remove(id);
    }

    public Stats compute(LivingEntity e) {
        EntityEquipment eq = e.getEquipment();
        if (eq == null) return Stats.EMPTY;
        Map<StatType, Double> total = new EnumMap<>(StatType.class);

        add(e, eq.getItemInMainHand(), true, total);
        add(e, eq.getItemInOffHand(), true, total);
        ItemStack[] armor = eq.getArmorContents();
        if (armor != null) {
            for (ItemStack it : armor) add(e, it, false, total);
        }
        return total.isEmpty() ? Stats.EMPTY : new Stats(total);
    }

    private void add(LivingEntity owner, ItemStack item, boolean hand, Map<StatType, Double> total) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return;
        if (hand && isArmor(item.getType())) return;
        Map<StatType, Double> stats = ItemData.readStats(item);
        if (stats.isEmpty()) return;
        Double req = stats.get(StatType.REQUIRED_LEVEL);
        if (req != null && owner instanceof Player p && p.getLevel() < req) return;
        for (Map.Entry<StatType, Double> en : stats.entrySet()) {
            if (en.getKey() == StatType.REQUIRED_LEVEL) continue;
            total.merge(en.getKey(), en.getValue(), Double::sum);
        }
    }

    /** True when the player meets the REQUIRED_LEVEL of the item (or the item has none). */
    public boolean canUse(Player p, ItemStack item) {
        if (item == null || !item.hasItemMeta()) return true;
        Double req = ItemData.readStats(item).get(StatType.REQUIRED_LEVEL);
        return req == null || p.getLevel() >= req;
    }

    public static boolean isPickaxe(ItemStack item) {
        return item != null && !item.getType().isAir() && item.getType().name().endsWith("_PICKAXE");
    }

    public static boolean isArmor(Material m) {
        String n = m.name().toLowerCase(Locale.ROOT);
        return n.endsWith("_helmet") || n.endsWith("_chestplate") || n.endsWith("_leggings")
                || n.endsWith("_boots") || n.equals("elytra") || n.equals("turtle_helmet");
    }
}
