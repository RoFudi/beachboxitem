package com.beachbox.item.skill;

import com.beachbox.item.BeachBoxItem;
import org.bukkit.Material;

import java.util.function.Consumer;

/** A castable skill. Cooldown and mana can be overridden in config.yml (skills.settings.&lt;id&gt;). */
public final class Skill {

    private final String id;
    private final String name;
    private final Material icon;
    private final double cooldown;
    private final double mana;
    private final String description;
    private final Consumer<SkillContext> body;

    public Skill(String id, String name, Material icon, double cooldown, double mana, String description, Consumer<SkillContext> body) {
        this.id = id;
        this.name = name;
        this.icon = icon;
        this.cooldown = cooldown;
        this.mana = mana;
        this.description = description;
        this.body = body;
    }

    public String id() {
        return id;
    }

    public String name() {
        return name;
    }

    public Material icon() {
        return icon;
    }

    public String description() {
        return description;
    }

    public double cooldown() {
        return BeachBoxItem.inst().getConfig().getDouble("skills.settings." + id + ".cooldown", cooldown);
    }

    public double manaCost() {
        return BeachBoxItem.inst().getConfig().getDouble("skills.settings." + id + ".mana", mana);
    }

    public void cast(SkillContext ctx) {
        body.accept(ctx);
    }
}
