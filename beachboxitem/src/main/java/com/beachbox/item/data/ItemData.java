package com.beachbox.item.data;

import com.beachbox.item.lore.LoreBuilder;
import com.beachbox.item.stat.StatType;
import com.beachbox.item.util.ArmorSlot;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * Everything BeachBoxItem stores on an item (persistent data container): stats, effects, skills,
 * description lore and actions.
 */
public final class ItemData {

    private static NamespacedKey kStats;
    private static NamespacedKey kEffects;
    private static NamespacedKey kSkills;
    private static NamespacedKey kSkillCooldowns;
    private static NamespacedKey kLore;
    private static NamespacedKey kLoreBefore;
    private static NamespacedKey kLoreAfter;
    private static NamespacedKey kCooldown;
    private static NamespacedKey kManaged;
    private static NamespacedKey kArmorSlot;
    private static final Map<ActionTrigger, NamespacedKey> K_ACTIONS = new EnumMap<>(ActionTrigger.class);

    public final Map<StatType, Double> stats = new EnumMap<>(StatType.class);
    /** potion effect key (e.g. "speed") -> level (1 = level I). */
    public final Map<String, Integer> effects = new LinkedHashMap<>();
    /** skill id -> level. */
    public final Map<String, Integer> skills = new LinkedHashMap<>();
    /** skill id -> custom cooldown in seconds (overrides the config / default). */
    public final Map<String, Double> skillCooldowns = new LinkedHashMap<>();
    /** raw description lines (with &amp; codes). */
    public final List<String> lore = new ArrayList<>();
    /** description lines rendered directly above the stats section. */
    public final List<String> loreBefore = new ArrayList<>();
    /** description lines rendered directly below the stats section. */
    public final List<String> loreAfter = new ArrayList<>();
    public final Map<ActionTrigger, List<String>> actions = new EnumMap<>(ActionTrigger.class);
    public double actionCooldown = 0;
    /** armor slot name (HEAD/CHEST/LEGS/FEET) when the item was made wearable, otherwise null. */
    public String armorSlot = null;

    public static void init(Plugin plugin) {
        kStats = new NamespacedKey(plugin, "stats");
        kEffects = new NamespacedKey(plugin, "effects");
        kSkills = new NamespacedKey(plugin, "skills");
        kSkillCooldowns = new NamespacedKey(plugin, "skill_cooldowns");
        kLore = new NamespacedKey(plugin, "lore");
        kLoreBefore = new NamespacedKey(plugin, "lore_before");
        kLoreAfter = new NamespacedKey(plugin, "lore_after");
        kCooldown = new NamespacedKey(plugin, "action_cooldown");
        kManaged = new NamespacedKey(plugin, "managed");
        kArmorSlot = new NamespacedKey(plugin, "armor_slot");
        for (ActionTrigger t : ActionTrigger.values()) {
            K_ACTIONS.put(t, new NamespacedKey(plugin, "action_" + t.id()));
        }
    }

    // ------------------------------------------------------------------------------------------ read

    public static ItemData read(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return new ItemData();
        ItemMeta meta = item.getItemMeta();
        return meta == null ? new ItemData() : read(meta);
    }

    public static ItemData read(ItemMeta meta) {
        ItemData d = new ItemData();
        PersistentDataContainer pdc = meta.getPersistentDataContainer();

        String s = pdc.get(kStats, PersistentDataType.STRING);
        if (s != null && !s.isEmpty()) {
            for (String part : s.split(";")) {
                String[] kv = part.split("=", 2);
                if (kv.length != 2) continue;
                StatType t = StatType.fromId(kv[0]);
                if (t == null) continue;
                try {
                    d.stats.put(t, Double.parseDouble(kv[1]));
                } catch (NumberFormatException ignored) {
                    // skip corrupt value
                }
            }
        }
        readIntMap(pdc.get(kEffects, PersistentDataType.STRING), d.effects);
        readIntMap(pdc.get(kSkills, PersistentDataType.STRING), d.skills);
        readDoubleMap(pdc.get(kSkillCooldowns, PersistentDataType.STRING), d.skillCooldowns);

        String l = pdc.get(kLore, PersistentDataType.STRING);
        if (l != null && !l.isEmpty()) {
            for (String line : l.split("\n", -1)) d.lore.add(line);
        }
        String lb = pdc.get(kLoreBefore, PersistentDataType.STRING);
        if (lb != null && !lb.isEmpty()) {
            for (String line : lb.split("\n", -1)) d.loreBefore.add(line);
        }
        String la = pdc.get(kLoreAfter, PersistentDataType.STRING);
        if (la != null && !la.isEmpty()) {
            for (String line : la.split("\n", -1)) d.loreAfter.add(line);
        }
        for (ActionTrigger t : ActionTrigger.values()) {
            String a = pdc.get(K_ACTIONS.get(t), PersistentDataType.STRING);
            if (a != null && !a.isEmpty()) {
                List<String> cmds = new ArrayList<>();
                for (String c : a.split("\n")) if (!c.isBlank()) cmds.add(c);
                if (!cmds.isEmpty()) d.actions.put(t, cmds);
            }
        }
        d.armorSlot = pdc.get(kArmorSlot, PersistentDataType.STRING);
        Double cd = pdc.get(kCooldown, PersistentDataType.DOUBLE);
        d.actionCooldown = cd == null ? 0 : cd;
        return d;
    }

    /** Fast path used in combat: only the stat map. */
    public static Map<StatType, Double> readStats(ItemStack item) {
        Map<StatType, Double> out = new EnumMap<>(StatType.class);
        if (item == null || !item.hasItemMeta()) return out;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return out;
        String s = meta.getPersistentDataContainer().get(kStats, PersistentDataType.STRING);
        if (s == null || s.isEmpty()) return out;
        for (String part : s.split(";")) {
            String[] kv = part.split("=", 2);
            if (kv.length != 2) continue;
            StatType t = StatType.fromId(kv[0]);
            if (t == null) continue;
            try {
                out.put(t, Double.parseDouble(kv[1]));
            } catch (NumberFormatException ignored) {
                // skip
            }
        }
        return out;
    }

    /** Level of one skill on an item (0 when missing). Cheap: only the skill string is parsed. */
    public static int skillLevel(ItemStack item, String id) {
        if (item == null || !item.hasItemMeta()) return 0;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return 0;
        String s = meta.getPersistentDataContainer().get(kSkills, PersistentDataType.STRING);
        if (s == null || s.isEmpty()) return 0;
        for (String part : s.split(";")) {
            String[] kv = part.split("=", 2);
            if (kv.length == 2 && kv[0].equals(id)) {
                try {
                    return Integer.parseInt(kv[1]);
                } catch (NumberFormatException ignored) {
                    return 0;
                }
            }
        }
        return 0;
    }

    /** The armor slot an item was made wearable in, or null. */
    public static ArmorSlot armorSlotOf(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return null;
        String s = meta.getPersistentDataContainer().get(kArmorSlot, PersistentDataType.STRING);
        return s == null ? null : ArmorSlot.parse(s);
    }

    private static void readIntMap(String s, Map<String, Integer> out) {
        if (s == null || s.isEmpty()) return;
        for (String part : s.split(";")) {
            String[] kv = part.split("=", 2);
            if (kv.length != 2) continue;
            try {
                out.put(kv[0], Integer.parseInt(kv[1]));
            } catch (NumberFormatException ignored) {
                // skip
            }
        }
    }

    // ----------------------------------------------------------------------------------------- write

    public void write(ItemMeta meta) {
        PersistentDataContainer pdc = meta.getPersistentDataContainer();

        StringBuilder sb = new StringBuilder();
        for (Map.Entry<StatType, Double> e : stats.entrySet()) {
            if (sb.length() > 0) sb.append(';');
            sb.append(e.getKey().name()).append('=').append(e.getValue());
        }
        put(pdc, kStats, sb.toString());
        put(pdc, kEffects, joinInts(effects));
        put(pdc, kSkills, joinInts(skills));
        put(pdc, kSkillCooldowns, joinDoubles(skillCooldowns));
        put(pdc, kLore, String.join("\n", lore));
        put(pdc, kLoreBefore, String.join("\n", loreBefore));
        put(pdc, kLoreAfter, String.join("\n", loreAfter));
        for (ActionTrigger t : ActionTrigger.values()) {
            List<String> cmds = actions.get(t);
            put(pdc, K_ACTIONS.get(t), cmds == null ? "" : String.join("\n", cmds));
        }
        put(pdc, kArmorSlot, armorSlot == null ? "" : armorSlot);
        if (actionCooldown > 0) pdc.set(kCooldown, PersistentDataType.DOUBLE, actionCooldown);
        else pdc.remove(kCooldown);
    }

    private static String joinInts(Map<String, Integer> map) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Integer> e : map.entrySet()) {
            if (sb.length() > 0) sb.append(';');
            sb.append(e.getKey()).append('=').append(e.getValue());
        }
        return sb.toString();
    }

    private static void readDoubleMap(String s, Map<String, Double> out) {
        if (s == null || s.isEmpty()) return;
        for (String part : s.split(";")) {
            String[] kv = part.split("=", 2);
            if (kv.length != 2) continue;
            try {
                out.put(kv[0], Double.parseDouble(kv[1]));
            } catch (NumberFormatException ignored) {
                // skip corrupt value
            }
        }
    }

    private static String joinDoubles(Map<String, Double> map) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Double> e : map.entrySet()) {
            if (sb.length() > 0) sb.append(';');
            sb.append(e.getKey()).append('=').append(e.getValue());
        }
        return sb.toString();
    }

    private static void put(PersistentDataContainer pdc, NamespacedKey key, String value) {
        if (value == null || value.isEmpty()) pdc.remove(key);
        else pdc.set(key, PersistentDataType.STRING, value);
    }

    // ------------------------------------------------------------------------------------- editing

    /**
     * Reads the data of an item, lets {@code fn} modify it (and the meta), saves everything and rebuilds the lore.
     *
     * @return false when the item cannot hold meta (air)
     */
    public static boolean edit(ItemStack item, BiConsumer<ItemMeta, ItemData> fn) {
        if (item == null || item.getType().isAir()) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        ItemData d = read(meta);
        boolean managed = meta.getPersistentDataContainer().has(managedKey(), PersistentDataType.BYTE);
        if (!managed && meta.hasLore() && d.lore.isEmpty() && meta.getLore() != null) {
            d.lore.addAll(meta.getLore());
        }
        fn.accept(meta, d);
        d.write(meta);
        meta.getPersistentDataContainer().set(managedKey(), PersistentDataType.BYTE, (byte) 1);
        LoreBuilder.apply(meta, d);
        item.setItemMeta(meta);
        return true;
    }

    private static NamespacedKey managedKey() {
        return kManaged;
    }

    public boolean isEmpty() {
        return stats.isEmpty() && effects.isEmpty() && skills.isEmpty() && skillCooldowns.isEmpty()
                && lore.isEmpty() && loreBefore.isEmpty() && loreAfter.isEmpty() && actions.isEmpty() && armorSlot == null;
    }
}
