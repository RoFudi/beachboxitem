// Generated from the Java sources (StatType / StatCategory / skill registrations).
export type StatCategory = { key: string; name: string; description: string };
export type Stat = { id: string; category: string; name: string; unit: "FLAT" | "PERCENT" | "BOOL"; description: string };
export type Skill = { id: string; name: string; cooldown: number; mana: number; description: string };

export const CATEGORIES: StatCategory[] = [
  {
    "key": "OFFENSIVE",
    "name": "Offensive",
    "description": "Damage, criticals, leech and penetration."
  },
  {
    "key": "DEFENSIVE",
    "name": "Defensive",
    "description": "Armor, reductions, blocking, dodging and health."
  },
  {
    "key": "ELEMENTAL",
    "name": "Elemental",
    "description": "Elemental damage and elemental defense."
  },
  {
    "key": "MOVEMENT",
    "name": "Movement & Attributes",
    "description": "Speed, jumping, reach and body attributes."
  },
  {
    "key": "MINING",
    "name": "Mining (Pickaxe)",
    "description": "Pickaxe stats: fortune, double drops, silk touch, haste and reach."
  },
  {
    "key": "UTILITY",
    "name": "Utility",
    "description": "Experience, autosmelt, consumables and more."
  },
  {
    "key": "SKILL",
    "name": "Skills & Mana",
    "description": "Mana pool, regeneration and cooldowns."
  },
  {
    "key": "REQUIREMENT",
    "name": "Requirements",
    "description": "Restrictions needed to use the item."
  }
];

export const STATS: Stat[] = [
  {
    "id": "attack_damage",
    "category": "OFFENSIVE",
    "name": "Attack Damage",
    "unit": "FLAT",
    "description": "Vanilla attack damage attribute: the value is added as is (1 = +1 damage)."
  },
  {
    "id": "attack_speed",
    "category": "OFFENSIVE",
    "name": "Attack Speed",
    "unit": "FLAT",
    "description": "Vanilla attack speed attribute: the value is added as is."
  },
  {
    "id": "knockback",
    "category": "OFFENSIVE",
    "name": "Attack Knockback",
    "unit": "FLAT",
    "description": "Vanilla attack knockback attribute: the value is added as is."
  },
  {
    "id": "critical_strike_chance",
    "category": "OFFENSIVE",
    "name": "Critical Strike Chance",
    "unit": "PERCENT",
    "description": "Chance for weapon attacks to crit."
  },
  {
    "id": "critical_strike_power",
    "category": "OFFENSIVE",
    "name": "Critical Strike Power",
    "unit": "PERCENT",
    "description": "Extra damage dealt by weapon crits."
  },
  {
    "id": "skill_critical_strike_chance",
    "category": "OFFENSIVE",
    "name": "Skill Critical Chance",
    "unit": "PERCENT",
    "description": "Chance for skills to crit."
  },
  {
    "id": "skill_critical_strike_power",
    "category": "OFFENSIVE",
    "name": "Skill Critical Power",
    "unit": "PERCENT",
    "description": "Extra damage dealt by skill crits."
  },
  {
    "id": "armor_penetration",
    "category": "OFFENSIVE",
    "name": "Armor Penetration",
    "unit": "PERCENT",
    "description": "Ignores a percentage of the target's armor."
  },
  {
    "id": "weapon_damage",
    "category": "OFFENSIVE",
    "name": "Weapon Damage",
    "unit": "PERCENT",
    "description": "Increases melee and projectile weapon damage."
  },
  {
    "id": "physical_damage",
    "category": "OFFENSIVE",
    "name": "Physical Damage",
    "unit": "PERCENT",
    "description": "Increases all physical damage."
  },
  {
    "id": "projectile_damage",
    "category": "OFFENSIVE",
    "name": "Projectile Damage",
    "unit": "PERCENT",
    "description": "Increases arrows, tridents and other projectiles."
  },
  {
    "id": "magic_damage",
    "category": "OFFENSIVE",
    "name": "Magic Damage",
    "unit": "PERCENT",
    "description": "Increases magical (skill) damage."
  },
  {
    "id": "skill_damage",
    "category": "OFFENSIVE",
    "name": "Skill Damage",
    "unit": "PERCENT",
    "description": "Increases damage dealt by item skills."
  },
  {
    "id": "ability_power",
    "category": "OFFENSIVE",
    "name": "Ability Power",
    "unit": "PERCENT",
    "description": "Amplifies the power of every skill."
  },
  {
    "id": "pve_damage",
    "category": "OFFENSIVE",
    "name": "PvE Damage",
    "unit": "PERCENT",
    "description": "Extra damage against monsters and animals."
  },
  {
    "id": "pvp_damage",
    "category": "OFFENSIVE",
    "name": "PvP Damage",
    "unit": "PERCENT",
    "description": "Extra damage against players."
  },
  {
    "id": "undead_damage",
    "category": "OFFENSIVE",
    "name": "Undead Damage",
    "unit": "PERCENT",
    "description": "Extra damage against undead monsters."
  },
  {
    "id": "boss_damage",
    "category": "OFFENSIVE",
    "name": "Boss Damage",
    "unit": "PERCENT",
    "description": "Extra damage against bosses."
  },
  {
    "id": "blunt_power",
    "category": "OFFENSIVE",
    "name": "Blunt Power",
    "unit": "FLAT",
    "description": "Radius (in blocks) of the blunt shockwave."
  },
  {
    "id": "blunt_rating",
    "category": "OFFENSIVE",
    "name": "Blunt Rating",
    "unit": "PERCENT",
    "description": "Damage percentage dealt by the blunt shockwave."
  },
  {
    "id": "lifesteal",
    "category": "OFFENSIVE",
    "name": "Lifesteal",
    "unit": "PERCENT",
    "description": "Heals you for a percentage of weapon damage."
  },
  {
    "id": "spell_vampirism",
    "category": "OFFENSIVE",
    "name": "Spell Vampirism",
    "unit": "PERCENT",
    "description": "Heals you for a percentage of skill damage."
  },
  {
    "id": "range",
    "category": "OFFENSIVE",
    "name": "Attack Range",
    "unit": "FLAT",
    "description": "Vanilla entity interaction range attribute: the value is added as is."
  },
  {
    "id": "sweeping_edge",
    "category": "OFFENSIVE",
    "name": "Sweeping Edge",
    "unit": "FLAT",
    "description": "Vanilla sweeping damage ratio attribute (0 to 1)."
  },
  {
    "id": "fire_damage",
    "category": "ELEMENTAL",
    "name": "Fire Damage",
    "unit": "FLAT",
    "description": "Bonus fire damage that ignites the target."
  },
  {
    "id": "ice_damage",
    "category": "ELEMENTAL",
    "name": "Ice Damage",
    "unit": "FLAT",
    "description": "Bonus ice damage that chills the target."
  },
  {
    "id": "thunder_damage",
    "category": "ELEMENTAL",
    "name": "Thunder Damage",
    "unit": "FLAT",
    "description": "Bonus thunder damage with lightning flashes."
  },
  {
    "id": "wind_damage",
    "category": "ELEMENTAL",
    "name": "Wind Damage",
    "unit": "FLAT",
    "description": "Bonus wind damage that launches the target."
  },
  {
    "id": "earth_damage",
    "category": "ELEMENTAL",
    "name": "Earth Damage",
    "unit": "FLAT",
    "description": "Bonus earth damage that slows the target."
  },
  {
    "id": "water_damage",
    "category": "ELEMENTAL",
    "name": "Water Damage",
    "unit": "FLAT",
    "description": "Bonus water damage that extinguishes the target."
  },
  {
    "id": "light_damage",
    "category": "ELEMENTAL",
    "name": "Light Damage",
    "unit": "FLAT",
    "description": "Bonus light damage, strong against undead."
  },
  {
    "id": "dark_damage",
    "category": "ELEMENTAL",
    "name": "Dark Damage",
    "unit": "FLAT",
    "description": "Bonus dark damage that blinds the target."
  },
  {
    "id": "poison_damage",
    "category": "ELEMENTAL",
    "name": "Poison Damage",
    "unit": "FLAT",
    "description": "Bonus poison damage that poisons the target."
  },
  {
    "id": "fire_defense",
    "category": "ELEMENTAL",
    "name": "Fire Defense",
    "unit": "PERCENT",
    "description": "Reduces incoming fire damage."
  },
  {
    "id": "ice_defense",
    "category": "ELEMENTAL",
    "name": "Ice Defense",
    "unit": "PERCENT",
    "description": "Reduces incoming ice damage."
  },
  {
    "id": "thunder_defense",
    "category": "ELEMENTAL",
    "name": "Thunder Defense",
    "unit": "PERCENT",
    "description": "Reduces incoming thunder damage."
  },
  {
    "id": "wind_defense",
    "category": "ELEMENTAL",
    "name": "Wind Defense",
    "unit": "PERCENT",
    "description": "Reduces incoming wind damage."
  },
  {
    "id": "earth_defense",
    "category": "ELEMENTAL",
    "name": "Earth Defense",
    "unit": "PERCENT",
    "description": "Reduces incoming earth damage."
  },
  {
    "id": "water_defense",
    "category": "ELEMENTAL",
    "name": "Water Defense",
    "unit": "PERCENT",
    "description": "Reduces incoming water damage."
  },
  {
    "id": "light_defense",
    "category": "ELEMENTAL",
    "name": "Light Defense",
    "unit": "PERCENT",
    "description": "Reduces incoming light damage."
  },
  {
    "id": "dark_defense",
    "category": "ELEMENTAL",
    "name": "Dark Defense",
    "unit": "PERCENT",
    "description": "Reduces incoming dark damage."
  },
  {
    "id": "poison_defense",
    "category": "ELEMENTAL",
    "name": "Poison Defense",
    "unit": "PERCENT",
    "description": "Reduces incoming poison damage."
  },
  {
    "id": "defense",
    "category": "DEFENSIVE",
    "name": "Defense",
    "unit": "FLAT",
    "description": "Flat damage removed from every hit you take."
  },
  {
    "id": "armor",
    "category": "DEFENSIVE",
    "name": "Armor",
    "unit": "FLAT",
    "description": "Vanilla armor attribute: 1 = 1 armor point (half an armor icon)."
  },
  {
    "id": "armor_toughness",
    "category": "DEFENSIVE",
    "name": "Armor Toughness",
    "unit": "FLAT",
    "description": "Vanilla armor toughness attribute: the value is added as is."
  },
  {
    "id": "damage_reduction",
    "category": "DEFENSIVE",
    "name": "Damage Reduction",
    "unit": "PERCENT",
    "description": "Reduces all incoming damage."
  },
  {
    "id": "physical_damage_reduction",
    "category": "DEFENSIVE",
    "name": "Physical Damage Reduction",
    "unit": "PERCENT",
    "description": "Reduces physical damage."
  },
  {
    "id": "magic_damage_reduction",
    "category": "DEFENSIVE",
    "name": "Magic Damage Reduction",
    "unit": "PERCENT",
    "description": "Reduces magic and skill damage."
  },
  {
    "id": "projectile_damage_reduction",
    "category": "DEFENSIVE",
    "name": "Projectile Damage Reduction",
    "unit": "PERCENT",
    "description": "Reduces projectile damage."
  },
  {
    "id": "fall_damage_reduction",
    "category": "DEFENSIVE",
    "name": "Fall Damage Reduction",
    "unit": "PERCENT",
    "description": "Reduces fall damage."
  },
  {
    "id": "fire_damage_reduction",
    "category": "DEFENSIVE",
    "name": "Fire Damage Reduction",
    "unit": "PERCENT",
    "description": "Reduces fire and lava damage."
  },
  {
    "id": "explosion_damage_reduction",
    "category": "DEFENSIVE",
    "name": "Explosion Damage Reduction",
    "unit": "PERCENT",
    "description": "Reduces explosion damage."
  },
  {
    "id": "pve_damage_reduction",
    "category": "DEFENSIVE",
    "name": "PvE Damage Reduction",
    "unit": "PERCENT",
    "description": "Reduces damage taken from monsters."
  },
  {
    "id": "pvp_damage_reduction",
    "category": "DEFENSIVE",
    "name": "PvP Damage Reduction",
    "unit": "PERCENT",
    "description": "Reduces damage taken from players."
  },
  {
    "id": "block_rating",
    "category": "DEFENSIVE",
    "name": "Block Rating",
    "unit": "PERCENT",
    "description": "Chance to block an incoming attack."
  },
  {
    "id": "block_power",
    "category": "DEFENSIVE",
    "name": "Block Power",
    "unit": "PERCENT",
    "description": "Extra damage absorbed by a successful block."
  },
  {
    "id": "block_cooldown_reduction",
    "category": "DEFENSIVE",
    "name": "Block Cooldown Reduction",
    "unit": "PERCENT",
    "description": "Shortens the cooldown between blocks."
  },
  {
    "id": "dodge_rating",
    "category": "DEFENSIVE",
    "name": "Dodge Rating",
    "unit": "PERCENT",
    "description": "Chance to completely dodge an attack."
  },
  {
    "id": "dodge_cooldown_reduction",
    "category": "DEFENSIVE",
    "name": "Dodge Cooldown Reduction",
    "unit": "PERCENT",
    "description": "Shortens the cooldown between dodges."
  },
  {
    "id": "parry_rating",
    "category": "DEFENSIVE",
    "name": "Parry Rating",
    "unit": "PERCENT",
    "description": "Chance to parry and push the attacker away."
  },
  {
    "id": "parry_cooldown_reduction",
    "category": "DEFENSIVE",
    "name": "Parry Cooldown Reduction",
    "unit": "PERCENT",
    "description": "Shortens the cooldown between parries."
  },
  {
    "id": "damage_reflection",
    "category": "DEFENSIVE",
    "name": "Damage Reflection",
    "unit": "PERCENT",
    "description": "Reflects a part of the damage back."
  },
  {
    "id": "knockback_resistance",
    "category": "DEFENSIVE",
    "name": "Knockback Resistance",
    "unit": "FLAT",
    "description": "Vanilla knockback resistance attribute: 1 = immune to knockback."
  },
  {
    "id": "explosion_knockback_resistance",
    "category": "DEFENSIVE",
    "name": "Explosion Knockback Resistance",
    "unit": "FLAT",
    "description": "Vanilla explosion knockback resistance attribute: 1 = immune."
  },
  {
    "id": "max_health",
    "category": "DEFENSIVE",
    "name": "Max Health",
    "unit": "FLAT",
    "description": "Vanilla max health attribute: 2 = one heart."
  },
  {
    "id": "max_absorption",
    "category": "DEFENSIVE",
    "name": "Max Absorption",
    "unit": "FLAT",
    "description": "Vanilla max absorption attribute: 2 = one golden heart."
  },
  {
    "id": "health_regeneration",
    "category": "DEFENSIVE",
    "name": "Health Regeneration",
    "unit": "FLAT",
    "description": "Health regenerated every second."
  },
  {
    "id": "movement_speed",
    "category": "MOVEMENT",
    "name": "Movement Speed",
    "unit": "FLAT",
    "description": "Vanilla movement speed attribute (base 0.1): the value is added as is."
  },
  {
    "id": "sneaking_speed",
    "category": "MOVEMENT",
    "name": "Sneaking Speed",
    "unit": "FLAT",
    "description": "Vanilla sneaking speed attribute (base 0.3): the value is added as is."
  },
  {
    "id": "jump_strength",
    "category": "MOVEMENT",
    "name": "Jump Strength",
    "unit": "FLAT",
    "description": "Vanilla jump strength attribute (base 0.42): the value is added as is."
  },
  {
    "id": "step_height",
    "category": "MOVEMENT",
    "name": "Step Height",
    "unit": "FLAT",
    "description": "Vanilla step height attribute: the value is added as is."
  },
  {
    "id": "safe_fall_distance",
    "category": "MOVEMENT",
    "name": "Safe Fall Distance",
    "unit": "FLAT",
    "description": "Vanilla safe fall distance attribute: the value is added as is."
  },
  {
    "id": "gravity",
    "category": "MOVEMENT",
    "name": "Gravity",
    "unit": "FLAT",
    "description": "Vanilla gravity attribute (base 0.08, negative = floaty)."
  },
  {
    "id": "water_movement_efficiency",
    "category": "MOVEMENT",
    "name": "Swim Efficiency",
    "unit": "FLAT",
    "description": "Vanilla water movement efficiency attribute (0 to 1)."
  },
  {
    "id": "movement_efficiency",
    "category": "MOVEMENT",
    "name": "Terrain Efficiency",
    "unit": "FLAT",
    "description": "Vanilla movement efficiency attribute (0 to 1)."
  },
  {
    "id": "oxygen_bonus",
    "category": "MOVEMENT",
    "name": "Oxygen Bonus",
    "unit": "FLAT",
    "description": "Vanilla oxygen bonus attribute: the value is added as is."
  },
  {
    "id": "burning_time",
    "category": "MOVEMENT",
    "name": "Burning Time",
    "unit": "FLAT",
    "description": "Vanilla burning time attribute (base 1.0, lower = shorter)."
  },
  {
    "id": "scale",
    "category": "MOVEMENT",
    "name": "Size",
    "unit": "FLAT",
    "description": "Vanilla scale attribute (base 1.0): the value is added as is."
  },
  {
    "id": "block_interaction_range",
    "category": "MOVEMENT",
    "name": "Reach",
    "unit": "FLAT",
    "description": "Vanilla block interaction range attribute: the value is added as is."
  },
  {
    "id": "mining_speed",
    "category": "MINING",
    "name": "Mining Speed",
    "unit": "FLAT",
    "description": "Vanilla block break speed attribute (base 1.0): the value is added as is."
  },
  {
    "id": "mining_efficiency",
    "category": "MINING",
    "name": "Mining Efficiency",
    "unit": "FLAT",
    "description": "Vanilla mining efficiency attribute: the value is added as is."
  },
  {
    "id": "submerged_mining_speed",
    "category": "MINING",
    "name": "Underwater Mining Speed",
    "unit": "FLAT",
    "description": "Vanilla submerged mining speed attribute (base 0.2): the value is added as is."
  },
  {
    "id": "luck",
    "category": "MOVEMENT",
    "name": "Luck",
    "unit": "FLAT",
    "description": "Vanilla luck attribute: the value is added as is."
  },
  {
    "id": "mining_fortune",
    "category": "MINING",
    "name": "Mining Fortune",
    "unit": "FLAT",
    "description": "Virtual fortune level: chance for an extra drop when mining ores."
  },
  {
    "id": "double_drop_chance",
    "category": "MINING",
    "name": "Double Drop Chance",
    "unit": "PERCENT",
    "description": "Chance to duplicate every drop of the mined block."
  },
  {
    "id": "silk_touch_chance",
    "category": "MINING",
    "name": "Silk Touch Chance",
    "unit": "PERCENT",
    "description": "Chance to harvest the block itself with silk touch."
  },
  {
    "id": "mining_haste",
    "category": "MINING",
    "name": "Mining Haste",
    "unit": "FLAT",
    "description": "Haste level while a pickaxe is in your main hand."
  },
  {
    "id": "mining_reach",
    "category": "MINING",
    "name": "Mining Reach",
    "unit": "FLAT",
    "description": "Extra block interaction range while a pickaxe is in your main hand."
  },
  {
    "id": "additional_experience",
    "category": "UTILITY",
    "name": "Additional Experience",
    "unit": "PERCENT",
    "description": "Bonus experience from every source."
  },
  {
    "id": "autosmelt",
    "category": "UTILITY",
    "name": "Autosmelt",
    "unit": "BOOL",
    "description": "Smelts mined drops automatically."
  },
  {
    "id": "durability_save_chance",
    "category": "UTILITY",
    "name": "Durability Save Chance",
    "unit": "PERCENT",
    "description": "Chance not to lose durability."
  },
  {
    "id": "arrow_velocity",
    "category": "UTILITY",
    "name": "Arrow Velocity",
    "unit": "PERCENT",
    "description": "Projectile launch speed."
  },
  {
    "id": "heal_on_kill",
    "category": "UTILITY",
    "name": "Heal On Kill",
    "unit": "FLAT",
    "description": "Health restored when you kill a mob."
  },
  {
    "id": "restore_health",
    "category": "UTILITY",
    "name": "Restore Health",
    "unit": "FLAT",
    "description": "Health restored when the item is consumed."
  },
  {
    "id": "restore_food",
    "category": "UTILITY",
    "name": "Restore Food",
    "unit": "FLAT",
    "description": "Food restored when the item is consumed."
  },
  {
    "id": "restore_saturation",
    "category": "UTILITY",
    "name": "Restore Saturation",
    "unit": "FLAT",
    "description": "Saturation restored when consumed."
  },
  {
    "id": "restore_mana",
    "category": "UTILITY",
    "name": "Restore Mana",
    "unit": "FLAT",
    "description": "Mana restored when the item is consumed."
  },
  {
    "id": "two_handed",
    "category": "UTILITY",
    "name": "Two-Handed",
    "unit": "BOOL",
    "description": "Cannot be used while holding an off hand item."
  },
  {
    "id": "soulbound",
    "category": "UTILITY",
    "name": "Soulbound",
    "unit": "BOOL",
    "description": "The item is kept when you die."
  },
  {
    "id": "max_mana",
    "category": "SKILL",
    "name": "Max Mana",
    "unit": "FLAT",
    "description": "Additional maximum mana."
  },
  {
    "id": "mana_regeneration",
    "category": "SKILL",
    "name": "Mana Regeneration",
    "unit": "FLAT",
    "description": "Mana regenerated every second."
  },
  {
    "id": "mana_cost_reduction",
    "category": "SKILL",
    "name": "Mana Cost Reduction",
    "unit": "PERCENT",
    "description": "Reduces the mana cost of skills."
  },
  {
    "id": "cooldown_reduction",
    "category": "SKILL",
    "name": "Cooldown Reduction",
    "unit": "PERCENT",
    "description": "Reduces the cooldown of skills."
  },
  {
    "id": "required_level",
    "category": "REQUIREMENT",
    "name": "Required Level",
    "unit": "FLAT",
    "description": "Minimum experience level needed to use the item."
  }
];

export const SKILLS: Skill[] = [
  {
    "id": "fireball",
    "name": "Fireball",
    "cooldown": 6.0,
    "mana": 15.0,
    "description": "Hurls a blazing comet that explodes on impact."
  },
  {
    "id": "frost_nova",
    "name": "Frost Nova",
    "cooldown": 12.0,
    "mana": 25.0,
    "description": "A wave of ice spikes freezes everything around you."
  },
  {
    "id": "thunder_smite",
    "name": "Thunder Smite",
    "cooldown": 10.0,
    "mana": 25.0,
    "description": "Calls down a lightning bolt on the targeted spot."
  },
  {
    "id": "glacial_lance",
    "name": "Glacial Lance",
    "cooldown": 9.0,
    "mana": 20.0,
    "description": "Hurls an ice lance that raises spikes along its path."
  },
  {
    "id": "inferno_wave",
    "name": "Inferno Wave",
    "cooldown": 14.0,
    "mana": 30.0,
    "description": "A ring of flame pillars sweeps outwards from you."
  },
  {
    "id": "poison_cloud",
    "name": "Poison Cloud",
    "cooldown": 16.0,
    "mana": 25.0,
    "description": "Leaves a toxic cloud that poisons everyone inside."
  },
  {
    "id": "chain_lightning",
    "name": "Chain Lightning",
    "cooldown": 9.0,
    "mana": 22.0,
    "description": "Lightning jumps between nearby enemies."
  },
  {
    "id": "tornado",
    "name": "Tornado",
    "cooldown": 15.0,
    "mana": 30.0,
    "description": "Summons a roaring tornado that drags enemies in."
  },
  {
    "id": "meteor_strike",
    "name": "Meteor Strike",
    "cooldown": 25.0,
    "mana": 45.0,
    "description": "A huge meteor crashes down on the targeted area."
  },
  {
    "id": "starfall",
    "name": "Starfall",
    "cooldown": 20.0,
    "mana": 40.0,
    "description": "Stars rain from the sky and explode on impact."
  },
  {
    "id": "blink",
    "name": "Blink",
    "cooldown": 7.0,
    "mana": 15.0,
    "description": "Teleports you forward through a rift of void energy."
  },
  {
    "id": "dash",
    "name": "Dash",
    "cooldown": 6.0,
    "mana": 10.0,
    "description": "Rush forward, slashing everything in your path."
  },
  {
    "id": "shadow_step",
    "name": "Shadow Step",
    "cooldown": 10.0,
    "mana": 20.0,
    "description": "Vanish into the shadows and strike from behind."
  },
  {
    "id": "ground_slam",
    "name": "Ground Slam",
    "cooldown": 12.0,
    "mana": 25.0,
    "description": "Leap into the air and smash the ground below."
  },
  {
    "id": "levitation_pulse",
    "name": "Levitation Pulse",
    "cooldown": 13.0,
    "mana": 22.0,
    "description": "A gust of wind lifts enemies helplessly into the air."
  },
  {
    "id": "whirlwind",
    "name": "Whirlwind",
    "cooldown": 10.0,
    "mana": 20.0,
    "description": "Spin with spectral copies of your weapon, shredding nearby foes."
  },
  {
    "id": "spectral_blades",
    "name": "Spectral Blades",
    "cooldown": 12.0,
    "mana": 30.0,
    "description": "Summons floating blades that seek out your enemies."
  },
  {
    "id": "sonic_boom",
    "name": "Sonic Boom",
    "cooldown": 11.0,
    "mana": 28.0,
    "description": "Unleashes a piercing shockwave beam."
  },
  {
    "id": "soul_drain",
    "name": "Soul Drain",
    "cooldown": 14.0,
    "mana": 25.0,
    "description": "Siphons the life force out of a target to heal you."
  },
  {
    "id": "arcane_missiles",
    "name": "Arcane Missiles",
    "cooldown": 8.0,
    "mana": 22.0,
    "description": "Fires a volley of homing arcane shards."
  },
  {
    "id": "chain_bind",
    "name": "Chain Bind",
    "cooldown": 15.0,
    "mana": 25.0,
    "description": "Wraps nearby enemies in heavy chains, crippling them."
  },
  {
    "id": "dragon_breath",
    "name": "Dragon Breath",
    "cooldown": 16.0,
    "mana": 35.0,
    "description": "Exhales a cone of lingering dragon breath."
  },
  {
    "id": "wind_slash",
    "name": "Wind Slash",
    "cooldown": 7.0,
    "mana": 15.0,
    "description": "Sends a piercing crescent of wind forward."
  },
  {
    "id": "healing_aura",
    "name": "Healing Aura",
    "cooldown": 14.0,
    "mana": 30.0,
    "description": "Heals you and your allies with a wave of life energy."
  },
  {
    "id": "berserk",
    "name": "Berserk",
    "cooldown": 20.0,
    "mana": 30.0,
    "description": "Fly into a rage: more strength, more speed."
  },
  {
    "id": "stone_shield",
    "name": "Stone Shield",
    "cooldown": 18.0,
    "mana": 30.0,
    "description": "Stone plates orbit you, absorbing damage."
  },
  {
    "id": "holy_nova",
    "name": "Holy Nova",
    "cooldown": 16.0,
    "mana": 35.0,
    "description": "A burst of holy light heals allies and smites enemies."
  },
  {
    "id": "phoenix_rise",
    "name": "Phoenix Rise",
    "cooldown": 30.0,
    "mana": 50.0,
    "description": "Rise on flaming wings, healing yourself and scorching foes."
  },
  {
    "id": "chrono_freeze",
    "name": "Chrono Freeze",
    "cooldown": 22.0,
    "mana": 40.0,
    "description": "Stops time around you, freezing enemies in place."
  },
  {
    "id": "void_rift",
    "name": "Void Rift",
    "cooldown": 24.0,
    "mana": 40.0,
    "description": "Opens a rift that drags enemies in before collapsing."
  },
  {
    "id": "chaos_magic",
    "name": "Chaos Magic",
    "cooldown": 28.0,
    "mana": 60.0,
    "description": "Scarlet chaos magic rips the ground apart, holds it in a blood-red storm and hurls it at your enemies."
  },
  {
    "id": "ten_rings",
    "name": "Ten Rings",
    "cooldown": 30.0,
    "mana": 75.0,
    "description": "Ten legendary rings spiral around you, bind every enemy and line up into a cannon that fires a devastating energy beam."
  }
];
