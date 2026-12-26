package com.beachbox.item.stat;

import org.bukkit.Material;

public enum StatCategory {
    OFFENSIVE("Offensive", Material.IRON_SWORD, "Damage, criticals, leech and penetration."),
    DEFENSIVE("Defensive", Material.SHIELD, "Armor, reductions, blocking, dodging and health."),
    ELEMENTAL("Elemental", Material.BLAZE_POWDER, "Elemental damage and elemental defense."),
    MOVEMENT("Movement & Attributes", Material.LEATHER_BOOTS, "Speed, jumping, reach and body attributes."),
    MINING("Mining (Pickaxe)", Material.DIAMOND_PICKAXE, "Pickaxe stats: fortune, double drops, silk touch, haste and reach."),
    UTILITY("Utility", Material.EXPERIENCE_BOTTLE, "Experience, autosmelt, consumables and more."),
    SKILL("Skills & Mana", Material.NETHER_STAR, "Mana pool, regeneration and cooldowns."),
    REQUIREMENT("Requirements", Material.ENCHANTING_TABLE, "Restrictions needed to use the item.");

    private final String display;
    private final Material icon;
    private final String description;

    StatCategory(String display, Material icon, String description) {
        this.display = display;
        this.icon = icon;
        this.description = description;
    }

    public String display() {
        return display;
    }

    public Material icon() {
        return icon;
    }

    public String description() {
        return description;
    }
}
