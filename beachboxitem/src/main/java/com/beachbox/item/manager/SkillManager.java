package com.beachbox.item.manager;

import com.beachbox.item.BeachBoxItem;
import com.beachbox.item.data.ItemData;
import com.beachbox.item.skill.Skill;
import com.beachbox.item.skill.SkillContext;
import com.beachbox.item.stat.StatType;
import com.beachbox.item.stat.Stats;
import com.beachbox.item.util.ActionBar;
import com.beachbox.item.util.Text;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Map;
import java.util.logging.Level;

/** Handles casting: cooldowns (item override first), mana and requirements. */
public final class SkillManager {

    private final BeachBoxItem plugin;

    public SkillManager(BeachBoxItem plugin) {
        this.plugin = plugin;
    }

    /** Casts every skill stored on the item. Returns true if at least one skill was cast. */
    public boolean cast(Player p, ItemStack item) {
        if (!plugin.getConfig().getBoolean("skills.enabled", true)) return false;
        if (!p.hasPermission("beachboxitem.skill.use")) return false;
        ItemData data = ItemData.read(item);
        if (data.skills.isEmpty()) return false;

        if (!plugin.stats().canUse(p, item)) {
            double req = data.stats.getOrDefault(StatType.REQUIRED_LEVEL, 0.0);
            ActionBar.send(p, plugin.messages().getSmall("skill.requires-level", "level", Text.num(req)));
            return false;
        }

        Stats stats = plugin.stats().of(p);
        ManaManager mana = plugin.mana();
        boolean any = false;
        String lastError = null;
        String lastName = null;

        for (Map.Entry<String, Integer> en : data.skills.entrySet()) {
            Skill skill = plugin.skills().get(en.getKey());
            if (skill == null) continue;

            String key = "skill:" + skill.id();
            double remaining = plugin.cooldowns().remaining(p, key);
            if (remaining > 0) {
                lastError = plugin.messages().getSmall("skill.on-cooldown",
                        "name", skill.name(),
                        "seconds", Text.num(Math.round(remaining * 10) / 10.0));
                continue;
            }

            double cost = 0;
            if (mana.enabled()) {
                cost = skill.manaCost() * (1 - Math.min(0.9, stats.pct(StatType.MANA_COST_REDUCTION)));
                if (cost > 0 && !mana.has(p, stats, cost)) {
                    lastError = plugin.messages().getSmall("skill.no-mana",
                            "name", skill.name(), "mana", Text.num(Math.ceil(cost)));
                    lastName = null;
                    continue;
                }
                if (cost > 0) mana.take(p, stats, cost);
            }

            double baseCooldown = data.skillCooldowns.getOrDefault(skill.id(), skill.cooldown());
            double cd = baseCooldown * (1 - Math.min(0.8, stats.pct(StatType.COOLDOWN_REDUCTION)));
            plugin.cooldowns().set(p, key, cd);
            try {
                skill.cast(new SkillContext(plugin, p, en.getValue(), item, stats));
                any = true;
                lastName = skill.name() + " " + Text.roman(en.getValue());
            } catch (Throwable t) {
                plugin.getLogger().log(Level.WARNING, "Skill " + skill.id() + " failed: " + t, t);
            }
        }

        if (any && mana.enabled()) {
            showMana(p, stats, lastName);
        } else if (!any && lastError != null) {
            ActionBar.send(p, lastError);
        }
        return any;
    }

    /** Action bar mana bar (optionally prefixed with the skill that was just cast). */
    public void showMana(Player p, Stats stats, String skillName) {
        ManaManager mana = plugin.mana();
        double cur = Math.floor(mana.get(p, stats));
        double max = mana.max(p, stats);
        ActionBar.send(p, plugin.messages().getSmall(skillName == null ? "mana.bar" : "mana.bar-skill",
                "name", skillName == null ? "" : skillName,
                "current", Text.num(cur),
                "max", Text.num(max)));
    }
}
