package com.beachbox.item.stat;

import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** Aggregated stats of an entity (sum over held item, off hand and armor). */
public final class Stats {

    public static final Stats EMPTY = new Stats(new EnumMap<>(StatType.class));

    private final Map<StatType, Double> values;

    public Stats(Map<StatType, Double> values) {
        this.values = values;
    }

    public double get(StatType t) {
        Double d = values.get(t);
        return d == null ? 0 : d;
    }

    public boolean has(StatType t) {
        return get(t) != 0;
    }

    /** Percent stat as a fraction (50 -> 0.5). */
    public double pct(StatType t) {
        return get(t) / 100.0;
    }

    public boolean roll(StatType chance) {
        double c = get(chance);
        return c > 0 && ThreadLocalRandom.current().nextDouble() * 100.0 < c;
    }

    public Map<StatType, Double> raw() {
        return values;
    }

    public boolean isEmpty() {
        return values.isEmpty();
    }
}
