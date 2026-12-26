package com.beachbox.item.stat;

import com.beachbox.item.util.Text;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Every custom stat supported by BeachBoxItem (modelled after the MMOItems stat list).
 * Values are stored on the item and aggregated from the held item, the off hand and worn armor.
 */
public enum StatType {

    // ------------------------------------------------------------------ OFFENSIVE
    ATTACK_DAMAGE(StatCategory.OFFENSIVE, "Attack Damage", Unit.FLAT, 1, Material.IRON_SWORD, "Vanilla attack damage attribute: the value is added as is (1 = +1 damage)."),
    ATTACK_SPEED(StatCategory.OFFENSIVE, "Attack Speed", Unit.FLAT, 0.1, Material.CLOCK, "Vanilla attack speed attribute: the value is added as is."),
    KNOCKBACK(StatCategory.OFFENSIVE, "Attack Knockback", Unit.FLAT, 0.5, Material.PISTON, "Vanilla attack knockback attribute: the value is added as is."),
    CRITICAL_STRIKE_CHANCE(StatCategory.OFFENSIVE, "Critical Strike Chance", Unit.PERCENT, 5, Material.DIAMOND_SWORD, "Chance for weapon attacks to crit."),
    CRITICAL_STRIKE_POWER(StatCategory.OFFENSIVE, "Critical Strike Power", Unit.PERCENT, 10, Material.NETHERITE_SWORD, "Extra damage dealt by weapon crits."),
    SKILL_CRITICAL_STRIKE_CHANCE(StatCategory.OFFENSIVE, "Skill Critical Chance", Unit.PERCENT, 5, Material.BLAZE_ROD, "Chance for skills to crit."),
    SKILL_CRITICAL_STRIKE_POWER(StatCategory.OFFENSIVE, "Skill Critical Power", Unit.PERCENT, 10, Material.END_CRYSTAL, "Extra damage dealt by skill crits."),
    ARMOR_PENETRATION(StatCategory.OFFENSIVE, "Armor Penetration", Unit.PERCENT, 5, Material.SPECTRAL_ARROW, "Ignores a percentage of the target's armor."),
    WEAPON_DAMAGE(StatCategory.OFFENSIVE, "Weapon Damage", Unit.PERCENT, 5, Material.IRON_AXE, "Increases melee and projectile weapon damage."),
    PHYSICAL_DAMAGE(StatCategory.OFFENSIVE, "Physical Damage", Unit.PERCENT, 5, Material.STONE_SWORD, "Increases all physical damage."),
    PROJECTILE_DAMAGE(StatCategory.OFFENSIVE, "Projectile Damage", Unit.PERCENT, 5, Material.BOW, "Increases arrows, tridents and other projectiles."),
    MAGIC_DAMAGE(StatCategory.OFFENSIVE, "Magic Damage", Unit.PERCENT, 5, Material.ENCHANTED_BOOK, "Increases magical (skill) damage."),
    SKILL_DAMAGE(StatCategory.OFFENSIVE, "Skill Damage", Unit.PERCENT, 5, Material.BLAZE_POWDER, "Increases damage dealt by item skills."),
    ABILITY_POWER(StatCategory.OFFENSIVE, "Ability Power", Unit.PERCENT, 5, Material.AMETHYST_SHARD, "Amplifies the power of every skill."),
    PVE_DAMAGE(StatCategory.OFFENSIVE, "PvE Damage", Unit.PERCENT, 5, Material.ZOMBIE_HEAD, "Extra damage against monsters and animals."),
    PVP_DAMAGE(StatCategory.OFFENSIVE, "PvP Damage", Unit.PERCENT, 5, Material.PLAYER_HEAD, "Extra damage against players."),
    UNDEAD_DAMAGE(StatCategory.OFFENSIVE, "Undead Damage", Unit.PERCENT, 5, Material.BONE, "Extra damage against undead monsters."),
    BOSS_DAMAGE(StatCategory.OFFENSIVE, "Boss Damage", Unit.PERCENT, 5, Material.DRAGON_HEAD, "Extra damage against bosses."),
    BLUNT_POWER(StatCategory.OFFENSIVE, "Blunt Power", Unit.FLAT, 0.5, Material.MACE, "Radius (in blocks) of the blunt shockwave."),
    BLUNT_RATING(StatCategory.OFFENSIVE, "Blunt Rating", Unit.PERCENT, 10, Material.ANVIL, "Damage percentage dealt by the blunt shockwave."),
    LIFESTEAL(StatCategory.OFFENSIVE, "Lifesteal", Unit.PERCENT, 2, Material.REDSTONE, "Heals you for a percentage of weapon damage."),
    SPELL_VAMPIRISM(StatCategory.OFFENSIVE, "Spell Vampirism", Unit.PERCENT, 2, Material.FERMENTED_SPIDER_EYE, "Heals you for a percentage of skill damage."),
    RANGE(StatCategory.OFFENSIVE, "Attack Range", Unit.FLAT, 0.5, Material.SPYGLASS, "Vanilla entity interaction range attribute: the value is added as is."),
    SWEEPING_EDGE(StatCategory.OFFENSIVE, "Sweeping Edge", Unit.FLAT, 0.1, Material.GOLDEN_SWORD, "Vanilla sweeping damage ratio attribute (0 to 1)."),

    // ------------------------------------------------------------------ ELEMENTAL
    FIRE_DAMAGE(StatCategory.ELEMENTAL, "Fire Damage", Unit.FLAT, 1, Material.BLAZE_POWDER, "Bonus fire damage that ignites the target."),
    ICE_DAMAGE(StatCategory.ELEMENTAL, "Ice Damage", Unit.FLAT, 1, Material.BLUE_ICE, "Bonus ice damage that chills the target."),
    THUNDER_DAMAGE(StatCategory.ELEMENTAL, "Thunder Damage", Unit.FLAT, 1, Material.LIGHTNING_ROD, "Bonus thunder damage with lightning flashes."),
    WIND_DAMAGE(StatCategory.ELEMENTAL, "Wind Damage", Unit.FLAT, 1, Material.FEATHER, "Bonus wind damage that launches the target."),
    EARTH_DAMAGE(StatCategory.ELEMENTAL, "Earth Damage", Unit.FLAT, 1, Material.GRASS_BLOCK, "Bonus earth damage that slows the target."),
    WATER_DAMAGE(StatCategory.ELEMENTAL, "Water Damage", Unit.FLAT, 1, Material.PRISMARINE_SHARD, "Bonus water damage that extinguishes the target."),
    LIGHT_DAMAGE(StatCategory.ELEMENTAL, "Light Damage", Unit.FLAT, 1, Material.GLOWSTONE_DUST, "Bonus light damage, strong against undead."),
    DARK_DAMAGE(StatCategory.ELEMENTAL, "Dark Damage", Unit.FLAT, 1, Material.ECHO_SHARD, "Bonus dark damage that blinds the target."),
    POISON_DAMAGE(StatCategory.ELEMENTAL, "Poison Damage", Unit.FLAT, 1, Material.SPIDER_EYE, "Bonus poison damage that poisons the target."),
    FIRE_DEFENSE(StatCategory.ELEMENTAL, "Fire Defense", Unit.PERCENT, 5, Material.MAGMA_CREAM, "Reduces incoming fire damage."),
    ICE_DEFENSE(StatCategory.ELEMENTAL, "Ice Defense", Unit.PERCENT, 5, Material.PACKED_ICE, "Reduces incoming ice damage."),
    THUNDER_DEFENSE(StatCategory.ELEMENTAL, "Thunder Defense", Unit.PERCENT, 5, Material.COPPER_INGOT, "Reduces incoming thunder damage."),
    WIND_DEFENSE(StatCategory.ELEMENTAL, "Wind Defense", Unit.PERCENT, 5, Material.PHANTOM_MEMBRANE, "Reduces incoming wind damage."),
    EARTH_DEFENSE(StatCategory.ELEMENTAL, "Earth Defense", Unit.PERCENT, 5, Material.STONE, "Reduces incoming earth damage."),
    WATER_DEFENSE(StatCategory.ELEMENTAL, "Water Defense", Unit.PERCENT, 5, Material.HEART_OF_THE_SEA, "Reduces incoming water damage."),
    LIGHT_DEFENSE(StatCategory.ELEMENTAL, "Light Defense", Unit.PERCENT, 5, Material.SUNFLOWER, "Reduces incoming light damage."),
    DARK_DEFENSE(StatCategory.ELEMENTAL, "Dark Defense", Unit.PERCENT, 5, Material.OBSIDIAN, "Reduces incoming dark damage."),
    POISON_DEFENSE(StatCategory.ELEMENTAL, "Poison Defense", Unit.PERCENT, 5, Material.SLIME_BALL, "Reduces incoming poison damage."),

    // ------------------------------------------------------------------ DEFENSIVE
    DEFENSE(StatCategory.DEFENSIVE, "Defense", Unit.FLAT, 1, Material.IRON_CHESTPLATE, "Flat damage removed from every hit you take."),
    ARMOR(StatCategory.DEFENSIVE, "Armor", Unit.FLAT, 1, Material.IRON_HELMET, "Vanilla armor attribute: 1 = 1 armor point (half an armor icon)."),
    ARMOR_TOUGHNESS(StatCategory.DEFENSIVE, "Armor Toughness", Unit.FLAT, 1, Material.NETHERITE_CHESTPLATE, "Vanilla armor toughness attribute: the value is added as is."),
    DAMAGE_REDUCTION(StatCategory.DEFENSIVE, "Damage Reduction", Unit.PERCENT, 5, Material.SHIELD, "Reduces all incoming damage."),
    PHYSICAL_DAMAGE_REDUCTION(StatCategory.DEFENSIVE, "Physical Damage Reduction", Unit.PERCENT, 5, Material.IRON_INGOT, "Reduces physical damage."),
    MAGIC_DAMAGE_REDUCTION(StatCategory.DEFENSIVE, "Magic Damage Reduction", Unit.PERCENT, 5, Material.AMETHYST_CLUSTER, "Reduces magic and skill damage."),
    PROJECTILE_DAMAGE_REDUCTION(StatCategory.DEFENSIVE, "Projectile Damage Reduction", Unit.PERCENT, 5, Material.TARGET, "Reduces projectile damage."),
    FALL_DAMAGE_REDUCTION(StatCategory.DEFENSIVE, "Fall Damage Reduction", Unit.PERCENT, 10, Material.HAY_BLOCK, "Reduces fall damage."),
    FIRE_DAMAGE_REDUCTION(StatCategory.DEFENSIVE, "Fire Damage Reduction", Unit.PERCENT, 10, Material.MAGMA_BLOCK, "Reduces fire and lava damage."),
    EXPLOSION_DAMAGE_REDUCTION(StatCategory.DEFENSIVE, "Explosion Damage Reduction", Unit.PERCENT, 10, Material.TNT, "Reduces explosion damage."),
    PVE_DAMAGE_REDUCTION(StatCategory.DEFENSIVE, "PvE Damage Reduction", Unit.PERCENT, 5, Material.ROTTEN_FLESH, "Reduces damage taken from monsters."),
    PVP_DAMAGE_REDUCTION(StatCategory.DEFENSIVE, "PvP Damage Reduction", Unit.PERCENT, 5, Material.GOLDEN_HELMET, "Reduces damage taken from players."),
    BLOCK_RATING(StatCategory.DEFENSIVE, "Block Rating", Unit.PERCENT, 5, Material.IRON_DOOR, "Chance to block an incoming attack."),
    BLOCK_POWER(StatCategory.DEFENSIVE, "Block Power", Unit.PERCENT, 5, Material.IRON_BLOCK, "Extra damage absorbed by a successful block."),
    BLOCK_COOLDOWN_REDUCTION(StatCategory.DEFENSIVE, "Block Cooldown Reduction", Unit.PERCENT, 5, Material.REPEATER, "Shortens the cooldown between blocks."),
    DODGE_RATING(StatCategory.DEFENSIVE, "Dodge Rating", Unit.PERCENT, 5, Material.LEATHER_BOOTS, "Chance to completely dodge an attack."),
    DODGE_COOLDOWN_REDUCTION(StatCategory.DEFENSIVE, "Dodge Cooldown Reduction", Unit.PERCENT, 5, Material.SUGAR, "Shortens the cooldown between dodges."),
    PARRY_RATING(StatCategory.DEFENSIVE, "Parry Rating", Unit.PERCENT, 5, Material.STICK, "Chance to parry and push the attacker away."),
    PARRY_COOLDOWN_REDUCTION(StatCategory.DEFENSIVE, "Parry Cooldown Reduction", Unit.PERCENT, 5, Material.COMPARATOR, "Shortens the cooldown between parries."),
    DAMAGE_REFLECTION(StatCategory.DEFENSIVE, "Damage Reflection", Unit.PERCENT, 5, Material.CACTUS, "Reflects a part of the damage back."),
    KNOCKBACK_RESISTANCE(StatCategory.DEFENSIVE, "Knockback Resistance", Unit.FLAT, 0.1, Material.NETHERITE_INGOT, "Vanilla knockback resistance attribute: 1 = immune to knockback."),
    EXPLOSION_KNOCKBACK_RESISTANCE(StatCategory.DEFENSIVE, "Explosion Knockback Resistance", Unit.FLAT, 0.1, Material.BEDROCK, "Vanilla explosion knockback resistance attribute: 1 = immune."),
    MAX_HEALTH(StatCategory.DEFENSIVE, "Max Health", Unit.FLAT, 2, Material.ENCHANTED_GOLDEN_APPLE, "Vanilla max health attribute: 2 = one heart."),
    MAX_ABSORPTION(StatCategory.DEFENSIVE, "Max Absorption", Unit.FLAT, 2, Material.GOLDEN_APPLE, "Vanilla max absorption attribute: 2 = one golden heart."),
    HEALTH_REGENERATION(StatCategory.DEFENSIVE, "Health Regeneration", Unit.FLAT, 0.5, Material.GLISTERING_MELON_SLICE, "Health regenerated every second."),

    // ------------------------------------------------------------------ MOVEMENT & ATTRIBUTES
    MOVEMENT_SPEED(StatCategory.MOVEMENT, "Movement Speed", Unit.FLAT, 0.01, Material.FEATHER, "Vanilla movement speed attribute (base 0.1): the value is added as is."),
    SNEAKING_SPEED(StatCategory.MOVEMENT, "Sneaking Speed", Unit.FLAT, 0.05, Material.COBWEB, "Vanilla sneaking speed attribute (base 0.3): the value is added as is."),
    JUMP_STRENGTH(StatCategory.MOVEMENT, "Jump Strength", Unit.FLAT, 0.05, Material.RABBIT_FOOT, "Vanilla jump strength attribute (base 0.42): the value is added as is."),
    STEP_HEIGHT(StatCategory.MOVEMENT, "Step Height", Unit.FLAT, 0.5, Material.OAK_STAIRS, "Vanilla step height attribute: the value is added as is."),
    SAFE_FALL_DISTANCE(StatCategory.MOVEMENT, "Safe Fall Distance", Unit.FLAT, 1, Material.SLIME_BLOCK, "Vanilla safe fall distance attribute: the value is added as is."),
    GRAVITY(StatCategory.MOVEMENT, "Gravity", Unit.FLAT, 0.01, Material.ANVIL, "Vanilla gravity attribute (base 0.08, negative = floaty)."),
    WATER_MOVEMENT_EFFICIENCY(StatCategory.MOVEMENT, "Swim Efficiency", Unit.FLAT, 0.1, Material.TROPICAL_FISH, "Vanilla water movement efficiency attribute (0 to 1)."),
    MOVEMENT_EFFICIENCY(StatCategory.MOVEMENT, "Terrain Efficiency", Unit.FLAT, 0.1, Material.SOUL_SAND, "Vanilla movement efficiency attribute (0 to 1)."),
    OXYGEN_BONUS(StatCategory.MOVEMENT, "Oxygen Bonus", Unit.FLAT, 1, Material.TURTLE_HELMET, "Vanilla oxygen bonus attribute: the value is added as is."),
    BURNING_TIME(StatCategory.MOVEMENT, "Burning Time", Unit.FLAT, 0.1, Material.CAMPFIRE, "Vanilla burning time attribute (base 1.0, lower = shorter)."),
    SCALE(StatCategory.MOVEMENT, "Size", Unit.FLAT, 0.1, Material.RED_MUSHROOM, "Vanilla scale attribute (base 1.0): the value is added as is."),
    BLOCK_INTERACTION_RANGE(StatCategory.MOVEMENT, "Reach", Unit.FLAT, 0.5, Material.LEAD, "Vanilla block interaction range attribute: the value is added as is."),
    MINING_SPEED(StatCategory.MINING, "Mining Speed", Unit.FLAT, 0.5, Material.DIAMOND_PICKAXE, "Vanilla block break speed attribute (base 1.0): the value is added as is."),
    MINING_EFFICIENCY(StatCategory.MINING, "Mining Efficiency", Unit.FLAT, 1, Material.GOLDEN_PICKAXE, "Vanilla mining efficiency attribute: the value is added as is."),
    SUBMERGED_MINING_SPEED(StatCategory.MINING, "Underwater Mining Speed", Unit.FLAT, 0.5, Material.PRISMARINE_CRYSTALS, "Vanilla submerged mining speed attribute (base 0.2): the value is added as is."),
    LUCK(StatCategory.MOVEMENT, "Luck", Unit.FLAT, 1, Material.EMERALD, "Vanilla luck attribute: the value is added as is."),

    // ------------------------------------------------------------------ MINING (pickaxe)
    MINING_FORTUNE(StatCategory.MINING, "Mining Fortune", Unit.FLAT, 1, Material.DIAMOND_ORE, "Virtual fortune level: chance for an extra drop when mining ores."),
    DOUBLE_DROP_CHANCE(StatCategory.MINING, "Double Drop Chance", Unit.PERCENT, 5, Material.CHEST, "Chance to duplicate every drop of the mined block."),
    SILK_TOUCH_CHANCE(StatCategory.MINING, "Silk Touch Chance", Unit.PERCENT, 5, Material.GLASS, "Chance to harvest the block itself with silk touch."),
    MINING_HASTE(StatCategory.MINING, "Mining Haste", Unit.FLAT, 1, Material.HONEY_BOTTLE, "Haste level while a pickaxe is in your main hand."),
    MINING_REACH(StatCategory.MINING, "Mining Reach", Unit.FLAT, 0.5, Material.END_ROD, "Extra block interaction range while a pickaxe is in your main hand."),

    // ------------------------------------------------------------------ UTILITY
    ADDITIONAL_EXPERIENCE(StatCategory.UTILITY, "Additional Experience", Unit.PERCENT, 10, Material.EXPERIENCE_BOTTLE, "Bonus experience from every source."),
    AUTOSMELT(StatCategory.UTILITY, "Autosmelt", Unit.BOOL, 1, Material.FURNACE, "Smelts mined drops automatically."),
    DURABILITY_SAVE_CHANCE(StatCategory.UTILITY, "Durability Save Chance", Unit.PERCENT, 10, Material.DIAMOND, "Chance not to lose durability."),
    ARROW_VELOCITY(StatCategory.UTILITY, "Arrow Velocity", Unit.PERCENT, 10, Material.ARROW, "Projectile launch speed."),
    HEAL_ON_KILL(StatCategory.UTILITY, "Heal On Kill", Unit.FLAT, 1, Material.GHAST_TEAR, "Health restored when you kill a mob."),
    RESTORE_HEALTH(StatCategory.UTILITY, "Restore Health", Unit.FLAT, 2, Material.APPLE, "Health restored when the item is consumed."),
    RESTORE_FOOD(StatCategory.UTILITY, "Restore Food", Unit.FLAT, 2, Material.COOKED_BEEF, "Food restored when the item is consumed."),
    RESTORE_SATURATION(StatCategory.UTILITY, "Restore Saturation", Unit.FLAT, 2, Material.GOLDEN_CARROT, "Saturation restored when consumed."),
    RESTORE_MANA(StatCategory.UTILITY, "Restore Mana", Unit.FLAT, 10, Material.POTION, "Mana restored when the item is consumed."),
    TWO_HANDED(StatCategory.UTILITY, "Two-Handed", Unit.BOOL, 1, Material.NETHERITE_AXE, "Cannot be used while holding an off hand item."),
    SOULBOUND(StatCategory.UTILITY, "Soulbound", Unit.BOOL, 1, Material.SOUL_LANTERN, "The item is kept when you die."),

    // ------------------------------------------------------------------ SKILLS & MANA
    MAX_MANA(StatCategory.SKILL, "Max Mana", Unit.FLAT, 10, Material.LAPIS_LAZULI, "Additional maximum mana."),
    MANA_REGENERATION(StatCategory.SKILL, "Mana Regeneration", Unit.FLAT, 0.5, Material.LAPIS_BLOCK, "Mana regenerated every second."),
    MANA_COST_REDUCTION(StatCategory.SKILL, "Mana Cost Reduction", Unit.PERCENT, 5, Material.AMETHYST_BLOCK, "Reduces the mana cost of skills."),
    COOLDOWN_REDUCTION(StatCategory.SKILL, "Cooldown Reduction", Unit.PERCENT, 5, Material.CLOCK, "Reduces the cooldown of skills."),

    // ------------------------------------------------------------------ REQUIREMENTS
    REQUIRED_LEVEL(StatCategory.REQUIREMENT, "Required Level", Unit.FLAT, 1, Material.ENCHANTING_TABLE, "Minimum experience level needed to use the item.");

    public enum Unit {
        FLAT, PERCENT, BOOL
    }

    private final StatCategory category;
    private final String display;
    private final Unit unit;
    private final double step;
    private final Material icon;
    private final String description;

    StatType(StatCategory category, String display, Unit unit, double step, Material icon, String description) {
        this.category = category;
        this.display = display;
        this.unit = unit;
        this.step = step;
        this.icon = icon;
        this.description = description;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public StatCategory category() {
        return category;
    }

    public String display() {
        return display;
    }

    public Unit unit() {
        return unit;
    }

    public double step() {
        return step;
    }

    public Material icon() {
        return icon;
    }

    public String description() {
        return description;
    }

    /** Formats a value for lore / GUI, e.g. "+10", "+5%", "-3.5". Boolean stats return an empty string. */
    public String format(double value) {
        return switch (unit) {
            case BOOL -> "";
            case PERCENT -> Text.signed(value) + "%";
            case FLAT -> this == REQUIRED_LEVEL ? Text.num(value) : Text.signed(value);
        };
    }

    public static StatType fromId(String raw) {
        if (raw == null) return null;
        String s = raw.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        try {
            return valueOf(s);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    public static List<StatType> inCategory(StatCategory category) {
        List<StatType> out = new ArrayList<>();
        for (StatType t : values()) if (t.category == category) out.add(t);
        return out;
    }
}
