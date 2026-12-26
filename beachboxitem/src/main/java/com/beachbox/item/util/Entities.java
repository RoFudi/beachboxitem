package com.beachbox.item.util;

import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.LivingEntity;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/** Small helpers around living entities. */
public final class Entities {

    private Entities() {
    }

    public static double attr(LivingEntity e, String key, double fallback) {
        Attribute a = Registries.attribute(key);
        if (a == null) return fallback;
        AttributeInstance inst = e.getAttribute(a);
        return inst == null ? fallback : inst.getValue();
    }

    public static double maxHealth(LivingEntity e) {
        return attr(e, "max_health", 20);
    }

    public static void heal(LivingEntity e, double amount) {
        if (e.isDead() || amount <= 0) return;
        e.setHealth(Math.max(0.1, Math.min(maxHealth(e), e.getHealth() + amount)));
    }

    public static void effect(LivingEntity e, String id, int ticks, int amplifier) {
        PotionEffectType t = Registries.effect(id);
        if (t == null) return;
        e.addPotionEffect(new PotionEffect(t, Math.max(1, ticks), Math.max(0, amplifier), false, true, true));
    }

    public static Location center(LivingEntity e) {
        return e.getBoundingBox().getCenter().toLocation(e.getWorld());
    }
}
