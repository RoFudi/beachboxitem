package com.beachbox.item.combat;

/**
 * Marks damage dealt by the plugin itself (skills, shockwaves, reflections) so the combat listener does not
 * apply melee stat bonuses to it a second time.
 */
public final class DamageGuard {

    public enum Mode {
        NONE, SKILL, INTERNAL
    }

    private static final ThreadLocal<Mode> MODE = ThreadLocal.withInitial(() -> Mode.NONE);

    private DamageGuard() {
    }

    public static Mode mode() {
        return MODE.get();
    }

    public static void run(Mode mode, Runnable r) {
        Mode old = MODE.get();
        MODE.set(mode);
        try {
            r.run();
        } finally {
            MODE.set(old);
        }
    }
}
