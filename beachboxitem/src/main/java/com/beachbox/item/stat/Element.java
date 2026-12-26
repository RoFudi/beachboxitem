package com.beachbox.item.stat;

/** Elemental damage types and the stats that belong to them. */
public enum Element {
    FIRE(StatType.FIRE_DAMAGE, StatType.FIRE_DEFENSE),
    ICE(StatType.ICE_DAMAGE, StatType.ICE_DEFENSE),
    THUNDER(StatType.THUNDER_DAMAGE, StatType.THUNDER_DEFENSE),
    WIND(StatType.WIND_DAMAGE, StatType.WIND_DEFENSE),
    EARTH(StatType.EARTH_DAMAGE, StatType.EARTH_DEFENSE),
    WATER(StatType.WATER_DAMAGE, StatType.WATER_DEFENSE),
    LIGHT(StatType.LIGHT_DAMAGE, StatType.LIGHT_DEFENSE),
    DARK(StatType.DARK_DAMAGE, StatType.DARK_DEFENSE),
    POISON(StatType.POISON_DAMAGE, StatType.POISON_DEFENSE);

    public final StatType damage;
    public final StatType defense;

    Element(StatType damage, StatType defense) {
        this.damage = damage;
        this.defense = defense;
    }
}
