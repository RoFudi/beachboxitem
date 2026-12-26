package com.beachbox.item.data;

import java.util.Locale;

/** Triggers that can run commands from an item (/bi action ...). */
public enum ActionTrigger {
    RIGHT_CLICK("Right click (air or block)"),
    LEFT_CLICK("Left click (air or block)"),
    SHIFT_RIGHT_CLICK("Sneak + right click"),
    SHIFT_LEFT_CLICK("Sneak + left click"),
    HIT_ENTITY("Hitting an entity"),
    SWAP_HAND("Pressing the swap-hand key (F)"),
    CONSUME("Eating or drinking the item");

    private final String description;

    ActionTrigger(String description) {
        this.description = description;
    }

    public String description() {
        return description;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static ActionTrigger fromId(String raw) {
        if (raw == null) return null;
        String s = raw.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        for (ActionTrigger t : values()) if (t.name().equals(s)) return t;
        return null;
    }
}
