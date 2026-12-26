package com.beachbox.item.util;

import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.EquippableComponent;

import java.util.Locale;

/** The four armor slots an arbitrary item can be made wearable in (/bi armor set). */
public enum ArmorSlot {
    HEAD(EquipmentSlot.HEAD, "Head", "head", "helmet", "hat"),
    CHEST(EquipmentSlot.CHEST, "Chest", "chest", "chestplate", "body"),
    LEGS(EquipmentSlot.LEGS, "Legs", "legs", "leggings", "pants"),
    FEET(EquipmentSlot.FEET, "Feet", "feet", "boots", "shoes");

    public final EquipmentSlot slot;
    public final String display;
    private final String[] aliases;

    ArmorSlot(EquipmentSlot slot, String display, String... aliases) {
        this.slot = slot;
        this.display = display;
        this.aliases = aliases;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static ArmorSlot parse(String raw) {
        if (raw == null) return null;
        String s = raw.trim().toLowerCase(Locale.ROOT);
        for (ArmorSlot a : values()) {
            for (String alias : a.aliases) if (alias.equals(s)) return a;
            if (a.name().equalsIgnoreCase(s)) return a;
        }
        return null;
    }

    /** head -> chest -> legs -> feet -> none (null) -> head ... */
    public static ArmorSlot next(ArmorSlot current) {
        if (current == null) return HEAD;
        ArmorSlot[] all = values();
        int i = current.ordinal() + 1;
        return i >= all.length ? null : all[i];
    }

    public ItemStack get(PlayerInventory inv) {
        return switch (this) {
            case HEAD -> inv.getHelmet();
            case CHEST -> inv.getChestplate();
            case LEGS -> inv.getLeggings();
            case FEET -> inv.getBoots();
        };
    }

    public void set(PlayerInventory inv, ItemStack item) {
        switch (this) {
            case HEAD -> inv.setHelmet(item);
            case CHEST -> inv.setChestplate(item);
            case LEGS -> inv.setLeggings(item);
            case FEET -> inv.setBoots(item);
        }
    }

    /**
     * Gives the item the vanilla "equippable" component so it can be worn natively (right click, shift click and
     * dragging into the armor slot). Falls back silently on servers without the component API - the plugin's own
     * right-click equip keeps working there.
     */
    public void applyTo(ItemMeta meta) {
        try {
            EquippableComponent eq = meta.getEquippable();
            eq.setSlot(slot);
            eq.setSwappable(true);
            eq.setDispensable(true);
            eq.setDamageOnHurt(false);
            meta.setEquippable(eq);
        } catch (Throwable ignored) {
            // component API not available on this version
        }
    }

    public static void clearFrom(ItemMeta meta) {
        try {
            meta.setEquippable(null);
        } catch (Throwable ignored) {
            // component API not available on this version
        }
    }
}
