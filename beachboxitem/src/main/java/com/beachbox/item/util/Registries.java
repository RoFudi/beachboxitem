package com.beachbox.item.util;

import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Version tolerant registry lookups (effects, enchantments, attributes, particles). */
public final class Registries {

    private static final Map<String, Particle> PARTICLES = new ConcurrentHashMap<>();
    private static final Map<String, Boolean> PARTICLE_MISSING = new ConcurrentHashMap<>();

    private Registries() {
    }

    // ---------------------------------------------------------------------------------- effects

    @SuppressWarnings("deprecation")
    private static Registry<PotionEffectType> effectRegistry() {
        try {
            return Registry.EFFECT;
        } catch (Throwable t) {
            return Registry.MOB_EFFECT;
        }
    }

    public static PotionEffectType effect(String key) {
        if (key == null) return null;
        try {
            return effectRegistry().get(NamespacedKey.minecraft(key.toLowerCase(Locale.ROOT).replace(' ', '_')));
        } catch (Throwable t) {
            return null;
        }
    }

    public static List<PotionEffectType> effects() {
        List<PotionEffectType> list = new ArrayList<>();
        for (PotionEffectType t : effectRegistry()) list.add(t);
        list.sort(Comparator.comparing(Registries::effectKey));
        return list;
    }

    public static String effectKey(PotionEffectType t) {
        return t.getKey().getKey();
    }

    // ------------------------------------------------------------------------------ enchantments

    public static Enchantment enchantment(String key) {
        if (key == null) return null;
        String k = key.toLowerCase(Locale.ROOT).replace(' ', '_');
        if (k.startsWith("minecraft:")) k = k.substring("minecraft:".length());
        try {
            return Registry.ENCHANTMENT.get(NamespacedKey.minecraft(k));
        } catch (Throwable t) {
            return null;
        }
    }

    /** All enchantments (vanilla first, sorted by key). */
    public static List<Enchantment> enchantments() {
        List<Enchantment> list = new ArrayList<>();
        for (Enchantment e : Registry.ENCHANTMENT) list.add(e);
        list.sort(Comparator.comparing((Enchantment e) -> !e.getKey().getNamespace().equals("minecraft"))
                .thenComparing(e -> e.getKey().getKey()));
        return list;
    }

    public static String enchantKey(Enchantment e) {
        return e.getKey().getKey();
    }

    // ------------------------------------------------------------------------------- attributes

    public static Attribute attribute(String key) {
        try {
            return Registry.ATTRIBUTE.get(NamespacedKey.minecraft(key));
        } catch (Throwable t) {
            return null;
        }
    }

    // --------------------------------------------------------------------------------- particles

    /** Looks a particle up by its vanilla id (e.g. "end_rod"). Returns null when unavailable. */
    public static Particle particle(String id) {
        Particle p = PARTICLES.get(id);
        if (p != null) return p;
        if (PARTICLE_MISSING.containsKey(id)) return null;
        try {
            p = Registry.PARTICLE_TYPE.get(NamespacedKey.minecraft(id));
        } catch (Throwable ignored) {
            p = null;
        }
        if (p == null) {
            try {
                p = Particle.valueOf(id.toUpperCase(Locale.ROOT));
            } catch (Throwable ignored) {
                p = null;
            }
        }
        if (p == null) {
            PARTICLE_MISSING.put(id, Boolean.TRUE);
            return null;
        }
        PARTICLES.put(id, p);
        return p;
    }
}
