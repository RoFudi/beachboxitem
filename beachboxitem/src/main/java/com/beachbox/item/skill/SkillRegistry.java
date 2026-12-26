package com.beachbox.item.skill;

import org.bukkit.Material;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/** Holds all 30 built-in skills. */
public final class SkillRegistry {

    private final Map<String, Skill> skills = new LinkedHashMap<>();

    public SkillRegistry() {
        ElementalSkills.register(this);
        MovementSkills.register(this);
        CombatSkills.register(this);
        SupportSkills.register(this);
        ChaosSkills.register(this);
        UltimateSkills.register(this);
    }

    public void add(String id, String name, Material icon, double cooldown, double mana, String description, Consumer<SkillContext> body) {
        skills.put(id, new Skill(id, name, icon, cooldown, mana, description, body));
    }

    public Skill get(String id) {
        return id == null ? null : skills.get(id.toLowerCase(Locale.ROOT).replace('-', '_').replace(' ', '_'));
    }

    public Collection<Skill> all() {
        return skills.values();
    }

    public int size() {
        return skills.size();
    }
}
