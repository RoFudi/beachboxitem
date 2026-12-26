package com.beachbox.item.util;

import org.bukkit.entity.Entity;

import java.util.Set;

/** Entity classification by type name (robust against enum changes between versions). */
public final class Mobs {

    private static final Set<String> UNDEAD = Set.of(
            "ZOMBIE", "SKELETON", "WITHER_SKELETON", "ZOMBIE_VILLAGER", "HUSK", "DROWNED", "STRAY", "PHANTOM",
            "ZOMBIFIED_PIGLIN", "WITHER", "SKELETON_HORSE", "ZOMBIE_HORSE", "ZOGLIN", "BOGGED", "PIGLIN_ZOMBIE",
            "CAMEL_HUSK", "PARCHED", "ZOMBIE_NAUTILUS");

    private static final Set<String> BOSSES = Set.of("WITHER", "ENDER_DRAGON", "WARDEN", "ELDER_GUARDIAN");

    private Mobs() {
    }

    public static boolean isUndead(Entity e) {
        return UNDEAD.contains(e.getType().name());
    }

    public static boolean isBoss(Entity e) {
        return BOSSES.contains(e.getType().name());
    }
}
