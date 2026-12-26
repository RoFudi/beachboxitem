package com.beachbox.item.lore;

import com.beachbox.item.BeachBoxItem;
import com.beachbox.item.data.ItemData;
import com.beachbox.item.skill.Skill;
import com.beachbox.item.stat.StatCategory;
import com.beachbox.item.stat.StatType;
import com.beachbox.item.util.Text;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Builds the lore of an item.
 * <p>
 * Order: description, enchantments, effects, lines above the stats, stats, elements, lines below the stats, skills.
 * Every block is separated by one blank line. Section titles are optional ({@code lore.headers}, off by default);
 * all text is small caps with RGB colours.
 */
public final class LoreBuilder {

    private LoreBuilder() {
    }

    private static final class Palette {
        final String text;
        final String name;
        final String level;
        final String positive;
        final String negative;
        final String muted;
        final String bullet;
        final String indent;
        final String icon;
        final boolean smallCustom;
        final boolean headers;

        Palette(FileConfiguration c) {
            text = Text.hex(c.getString("lore.default-color", "#C9D1D9"), 0xC9D1D9);
            name = Text.hex(c.getString("lore.name-color", "#E8E6F5"), 0xE8E6F5);
            level = Text.hex(c.getString("lore.level-color", "#FFD166"), 0xFFD166);
            positive = Text.hex(c.getString("lore.positive-color", "#7CFC9A"), 0x7CFC9A);
            negative = Text.hex(c.getString("lore.negative-color", "#FF6B6B"), 0xFF6B6B);
            muted = Text.hex(c.getString("lore.muted-color", "#8B93A7"), 0x8B93A7);
            bullet = c.getString("lore.bullet", "\u25B8");
            indent = c.getString("lore.indent", " ");
            icon = c.getString("lore.header-icon", "\u2726");
            smallCustom = c.getBoolean("lore.smallcaps-custom-lore", true);
            headers = c.getBoolean("lore.headers", false);
        }
    }

    private static final class Section {
        final boolean enabled;
        final String title;
        final int from;
        final int to;
        final int bullet;

        Section(FileConfiguration c, String key, String defTitle, int defFrom, int defTo) {
            String p = "lore.sections." + key + ".";
            enabled = c.getBoolean(p + "enabled", true);
            title = c.getString(p + "title", defTitle);
            from = Text.parseHex(c.getString(p + "from"), defFrom);
            to = Text.parseHex(c.getString(p + "to"), defTo);
            bullet = Text.parseHex(c.getString(p + "bullet-color"), defFrom);
        }
    }

    /** Rebuilds the lore of {@code meta} from the given data and the vanilla enchantments on the meta. */
    public static void apply(ItemMeta meta, ItemData data) {
        FileConfiguration cfg = BeachBoxItem.inst().getConfig();
        Palette p = new Palette(cfg);
        List<List<String>> blocks = new ArrayList<>();

        if (!data.lore.isEmpty()) blocks.add(lines(data.lore, p));

        // ------------------------------------------------------------------ enchantments
        Section sEnch = new Section(cfg, "enchantments", "Enchantments", 0xC471F5, 0xFA71CD);
        if (sEnch.enabled && meta.hasEnchants()) {
            List<String> out = new ArrayList<>();
            if (p.headers) out.add(header(sEnch, null, p));
            List<Map.Entry<Enchantment, Integer>> list = new ArrayList<>(meta.getEnchants().entrySet());
            list.sort(Comparator.comparing(e -> e.getKey().getKey().getKey()));
            for (Map.Entry<Enchantment, Integer> e : list) {
                int lvl = e.getValue();
                String right = (e.getKey().getMaxLevel() == 1 && lvl == 1) ? "" : " " + p.level + lvl;
                out.add(entry(sEnch, p, Text.titleCase(e.getKey().getKey().getKey()), right));
            }
            blocks.add(out);
        }

        // ---------------------------------------------------------------------- effects
        Section sEff = new Section(cfg, "effects", "Effects", 0x43E97B, 0x38F9D7);
        if (sEff.enabled && !data.effects.isEmpty()) {
            List<String> out = new ArrayList<>();
            if (p.headers) out.add(header(sEff, "(while held)", p));
            for (Map.Entry<String, Integer> e : data.effects.entrySet()) {
                out.add(entry(sEff, p, Text.titleCase(e.getKey()), " " + p.level + Text.roman(e.getValue())));
            }
            blocks.add(out);
        }

        if (!data.loreBefore.isEmpty()) blocks.add(lines(data.loreBefore, p));

        // ------------------------------------------------------- stats, then elements
        Section sStat = new Section(cfg, "stats", "Stats", 0xF6D365, 0xFDA085);
        if (sStat.enabled && !data.stats.isEmpty()) {
            List<String> normal = new ArrayList<>();
            List<String> elements = new ArrayList<>();
            for (Map.Entry<StatType, Double> e : data.stats.entrySet()) {
                StatType t = e.getKey();
                double v = e.getValue();
                String right;
                if (t.unit() == StatType.Unit.BOOL) {
                    right = "";
                } else {
                    String color = t == StatType.REQUIRED_LEVEL ? p.level : (v >= 0 ? p.positive : p.negative);
                    right = p.muted + ": " + color + t.format(v);
                }
                String line = entry(sStat, p, t.display(), right);
                if (t.category() == StatCategory.ELEMENTAL) elements.add(line);
                else normal.add(line);
            }
            if (!normal.isEmpty()) {
                List<String> out = new ArrayList<>();
                if (p.headers) out.add(header(sStat, null, p));
                out.addAll(normal);
                blocks.add(out);
            }
            if (!elements.isEmpty()) {
                List<String> out = new ArrayList<>();
                if (p.headers) out.add(header(sStat, "(elements)", p));
                out.addAll(elements);
                blocks.add(out);
            }
        }

        if (!data.loreAfter.isEmpty()) blocks.add(lines(data.loreAfter, p));

        // ----------------------------------------------------------------------- skills
        Section sSkill = new Section(cfg, "skills", "Skills", 0x4FACFE, 0x00F2FE);
        if (sSkill.enabled && !data.skills.isEmpty()) {
            List<String> out = new ArrayList<>();
            if (p.headers) out.add(header(sSkill, "(right click)", p));
            boolean mana = cfg.getBoolean("mana.enabled", true);
            for (Map.Entry<String, Integer> e : data.skills.entrySet()) {
                Skill skill = BeachBoxItem.inst().skills().get(e.getKey());
                String name = skill != null ? skill.name() : Text.titleCase(e.getKey());
                out.add(entry(sSkill, p, name, " " + p.level + Text.roman(e.getValue())));
                if (skill != null) {
                    double itemCd = data.skillCooldowns.getOrDefault(skill.id(), skill.cooldown());
                    String info = "cooldown " + Text.num(itemCd) + "s";
                    if (mana && skill.manaCost() > 0) info += " \u00B7 mana " + Text.num(skill.manaCost());
                    out.add("\u00A7r" + p.indent + "  " + p.muted + Text.smallCaps(info));
                }
            }
            blocks.add(out);
        }

        List<String> out = new ArrayList<>();
        for (int i = 0; i < blocks.size(); i++) {
            if (i > 0) out.add("");
            out.addAll(blocks.get(i));
        }
        meta.setLore(out.isEmpty() ? null : out);

        if (cfg.getBoolean("lore.hide-vanilla-enchants", true) && meta.hasEnchants()) {
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        }
    }

    private static List<String> lines(List<String> raws, Palette p) {
        List<String> lines = new ArrayList<>();
        for (String raw : raws) {
            if (raw.isEmpty()) {
                lines.add("\u00A7r");
                continue;
            }
            String s = p.smallCustom ? Text.smallCaps(raw) : raw;
            lines.add("\u00A7r" + p.text + Text.color(s));
        }
        return lines;
    }

    private static String header(Section s, String subtitle, Palette p) {
        String title = p.icon + " " + Text.smallCaps(s.title);
        String sub = subtitle == null ? "" : " " + p.muted + Text.smallCaps(subtitle);
        return "\u00A7r" + Text.gradient(title, s.from, s.to, true) + sub;
    }

    private static String entry(Section s, Palette p, String name, String right) {
        return "\u00A7r" + p.indent + Text.hex(s.bullet) + p.bullet + " " + p.name + Text.smallCaps(name) + right;
    }
}
