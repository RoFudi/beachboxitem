package com.beachbox.item.stat;

import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.plugin.Plugin;

import java.util.EnumMap;
import java.util.Map;

/**
 * Stats that are backed by a vanilla attribute. The value of such a stat is the raw vanilla value: it is added to the
 * attribute as is (ADD_NUMBER), exactly like an item attribute modifier or /attribute would do - armor 1 is one armor
 * point, movement_speed 0.02 raises the vanilla 0.1 walking speed to 0.12, and so on.
 * Attributes are looked up through the registry by key so the plugin keeps working when attributes are added between
 * Minecraft versions.
 */
public final class StatAttributes {

    public static final class Binding {
        private final String attributeId;
        private NamespacedKey modifierKey;
        private Attribute attribute;
        private boolean resolved;

        Binding(String attributeId) {
            this.attributeId = attributeId;
        }

        /** Vanilla attribute key, e.g. "armor". */
        public String attributeId() {
            return attributeId;
        }

        /** Registry lookup, cached. May return null when the attribute does not exist on this version. */
        public Attribute attribute() {
            if (!resolved) {
                resolved = true;
                try {
                    attribute = Registry.ATTRIBUTE.get(NamespacedKey.minecraft(attributeId));
                } catch (Throwable ignored) {
                    attribute = null;
                }
            }
            return attribute;
        }

        public AttributeModifier.Operation operation() {
            return AttributeModifier.Operation.ADD_NUMBER;
        }

        /** Always 1: stat values are vanilla values. */
        public double scale() {
            return 1.0;
        }

        public NamespacedKey modifierKey() {
            return modifierKey;
        }
    }

    private static final Map<StatType, Binding> BINDINGS = new EnumMap<>(StatType.class);

    private StatAttributes() {
    }

    private static void vanilla(StatType t, String attr) {
        BINDINGS.put(t, new Binding(attr));
    }

    public static void init(Plugin plugin) {
        BINDINGS.clear();
        vanilla(StatType.ATTACK_DAMAGE, "attack_damage");
        vanilla(StatType.ATTACK_SPEED, "attack_speed");
        vanilla(StatType.KNOCKBACK, "attack_knockback");
        vanilla(StatType.RANGE, "entity_interaction_range");
        vanilla(StatType.SWEEPING_EDGE, "sweeping_damage_ratio");
        vanilla(StatType.ARMOR, "armor");
        vanilla(StatType.ARMOR_TOUGHNESS, "armor_toughness");
        vanilla(StatType.KNOCKBACK_RESISTANCE, "knockback_resistance");
        vanilla(StatType.EXPLOSION_KNOCKBACK_RESISTANCE, "explosion_knockback_resistance");
        vanilla(StatType.MAX_HEALTH, "max_health");
        vanilla(StatType.MAX_ABSORPTION, "max_absorption");
        vanilla(StatType.MOVEMENT_SPEED, "movement_speed");
        vanilla(StatType.SNEAKING_SPEED, "sneaking_speed");
        vanilla(StatType.JUMP_STRENGTH, "jump_strength");
        vanilla(StatType.STEP_HEIGHT, "step_height");
        vanilla(StatType.SAFE_FALL_DISTANCE, "safe_fall_distance");
        vanilla(StatType.GRAVITY, "gravity");
        vanilla(StatType.WATER_MOVEMENT_EFFICIENCY, "water_movement_efficiency");
        vanilla(StatType.MOVEMENT_EFFICIENCY, "movement_efficiency");
        vanilla(StatType.OXYGEN_BONUS, "oxygen_bonus");
        vanilla(StatType.BURNING_TIME, "burning_time");
        vanilla(StatType.SCALE, "scale");
        vanilla(StatType.BLOCK_INTERACTION_RANGE, "block_interaction_range");
        vanilla(StatType.MINING_SPEED, "block_break_speed");
        vanilla(StatType.MINING_EFFICIENCY, "mining_efficiency");
        vanilla(StatType.SUBMERGED_MINING_SPEED, "submerged_mining_speed");
        vanilla(StatType.LUCK, "luck");
        vanilla(StatType.MINING_REACH, "block_interaction_range");

        for (Map.Entry<StatType, Binding> e : BINDINGS.entrySet()) {
            e.getValue().modifierKey = new NamespacedKey(plugin, "stat_" + e.getKey().id());
        }
    }

    public static Map<StatType, Binding> all() {
        return BINDINGS;
    }

    public static boolean isAttributeStat(StatType t) {
        return BINDINGS.containsKey(t);
    }

    /** Server-wide sanity check used for diagnostics only. */
    public static int resolvedCount() {
        int n = 0;
        for (Binding b : BINDINGS.values()) if (b.attribute() != null) n++;
        return n;
    }

    @SuppressWarnings("unused")
    private static void keep() {
        Registry<Attribute> r = Registry.ATTRIBUTE;
    }
}
