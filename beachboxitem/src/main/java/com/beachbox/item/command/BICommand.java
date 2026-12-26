package com.beachbox.item.command;

import com.beachbox.item.BeachBoxItem;
import com.beachbox.item.data.ActionTrigger;
import com.beachbox.item.data.ItemData;
import com.beachbox.item.skill.Skill;
import com.beachbox.item.stat.StatType;
import com.beachbox.item.util.ArmorSlot;
import com.beachbox.item.util.Registries;
import com.beachbox.item.util.Text;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;

/** The /bi command (aliases: /beachboxitem, /bbi). All messages come from language.yml. */
public final class BICommand implements TabExecutor {

    private static final List<String> SUBS = List.of("help", "menu", "info", "stat", "enchant", "effect", "skill", "action",
            "lore", "rename", "hide", "hideall", "showall", "unbreakable", "armor", "reload");
    private static final List<String> ACTION_PREFIXES = List.of("[console]", "[player]", "[op]", "[message]", "[sound]");

    private final BeachBoxItem plugin;

    public BICommand(BeachBoxItem plugin) {
        this.plugin = plugin;
    }

    // ================================================================================== execute

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] a) {
        if (!sender.hasPermission("beachboxitem.admin")) {
            m(sender, "no-permission");
            return true;
        }
        if (a.length == 0) {
            if (sender instanceof Player p) plugin.menus().openMain(p);
            else help(sender);
            return true;
        }
        String sub = a[0].toLowerCase(Locale.ROOT);
        String[] args = Arrays.copyOfRange(a, 1, a.length);

        if (sub.equals("help") || sub.equals("?")) {
            help(sender);
            return true;
        }
        if (sub.equals("reload")) {
            plugin.reloadConfig();
            plugin.messages().reload();
            m(sender, "reload-ok");
            return true;
        }
        if (!(sender instanceof Player p)) {
            m(sender, "player-only");
            return true;
        }

        switch (sub) {
            case "menu" -> plugin.menus().openMain(p);
            case "info" -> info(p);
            case "stat", "stats" -> stat(p, args);
            case "enchant", "enchantment", "ench" -> enchant(p, args);
            case "effect", "effects" -> effect(p, args);
            case "skill", "skills" -> skill(p, args);
            case "action", "actions" -> action(p, args);
            case "lore" -> lore(p, args);
            case "rename", "name" -> rename(p, args);
            case "hide" -> hide(p, args);
            case "hideall" -> hideAll(p, true);
            case "showall", "unhide" -> hideAll(p, false);
            case "unbreakable" -> unbreakable(p);
            case "armor", "wear", "wearable" -> armor(p, args);
            default -> m(p, "unknown-subcommand");
        }
        return true;
    }

    // ===================================================================================== help

    private void help(CommandSender s) {
        s.sendMessage(plugin.messages().get("help.header"));
        for (String line : plugin.messages().list("help.lines")) s.sendMessage(" " + line);
    }

    // ===================================================================================== util

    private void m(CommandSender s, String key, String... placeholders) {
        plugin.messages().send(s, key, placeholders);
    }

    private ItemStack hand(Player p) {
        ItemStack it = p.getInventory().getItemInMainHand();
        if (it == null || it.getType().isAir()) {
            m(p, "no-item");
            return null;
        }
        return it;
    }

    private boolean edit(Player p, ItemStack item, BiConsumer<ItemMeta, ItemData> fn) {
        boolean ok = ItemData.edit(item, fn);
        if (ok) p.getInventory().setItemInMainHand(item);
        else m(p, "item-cannot-edit");
        return ok;
    }

    private static Double parseDouble(String s) {
        try {
            double v = Double.parseDouble(s.replace(',', '.'));
            return Double.isFinite(v) ? v : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Integer parseInt(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Numbers are taken literally; "default" / "reset" / "clear" mean "use the default cooldown". */
    private static Double parseCooldown(String s) {
        String raw = s.toLowerCase(Locale.ROOT);
        if (raw.equals("default") || raw.equals("reset") || raw.equals("clear")) return 0.0;
        Double v = parseDouble(s);
        return v == null || v < 0 || v > 86400 ? null : v;
    }

    private void info(Player p) {
        ItemStack item = hand(p);
        if (item == null) return;
        ItemData d = ItemData.read(item);
        ItemMeta meta = item.getItemMeta();
        m(p, "info.header", "item", Text.titleCase(item.getType().name()));
        boolean any = false;
        if (meta != null && meta.hasEnchants()) {
            for (Map.Entry<Enchantment, Integer> e : meta.getEnchants().entrySet()) {
                m(p, "info.enchant", "name", Text.titleCase(Registries.enchantKey(e.getKey())), "level", String.valueOf(e.getValue()));
                any = true;
            }
        }
        for (Map.Entry<String, Integer> e : d.effects.entrySet()) {
            m(p, "info.effect", "name", Text.titleCase(e.getKey()), "level", String.valueOf(e.getValue()));
            any = true;
        }
        for (Map.Entry<StatType, Double> e : d.stats.entrySet()) {
            m(p, "info.stat", "name", e.getKey().display(),
                    "value", e.getKey().unit() == StatType.Unit.BOOL ? "enabled" : e.getKey().format(e.getValue()));
            any = true;
        }
        for (String l : d.lore) {
            m(p, "info.lore", "text", Text.color(l));
            any = true;
        }
        for (String l : d.loreBefore) {
            m(p, "info.lore-before", "text", Text.color(l));
            any = true;
        }
        for (String l : d.loreAfter) {
            m(p, "info.lore-after", "text", Text.color(l));
            any = true;
        }
        for (Map.Entry<String, Integer> e : d.skills.entrySet()) {
            Skill s = plugin.skills().get(e.getKey());
            double cd = d.skillCooldowns.getOrDefault(e.getKey(), s == null ? 0 : s.cooldown());
            m(p, "info.skill", "name", s == null ? Text.titleCase(e.getKey()) : s.name(),
                    "level", Text.roman(e.getValue()) + " (" + Text.num(cd) + "s)");
            any = true;
        }
        for (Map.Entry<ActionTrigger, List<String>> e : d.actions.entrySet()) {
            m(p, "info.action", "trigger", e.getKey().id(), "count", String.valueOf(e.getValue().size()));
            int n = 1;
            for (String c : e.getValue()) m(p, "info.action-line", "number", String.valueOf(n++), "command", c);
            any = true;
        }
        if (d.armorSlot != null) {
            ArmorSlot as = ArmorSlot.parse(d.armorSlot);
            m(p, "info.armor", "slot", as == null ? d.armorSlot : as.display);
            any = true;
        }
        if (meta != null && meta.isUnbreakable()) {
            m(p, "info.unbreakable");
            any = true;
        }
        if (!any) m(p, "info.none");
    }

    // ===================================================================================== stat

    private void stat(Player p, String[] a) {
        if (a.length == 0) {
            plugin.menus().openStatCategories(p);
            return;
        }
        ItemStack item = hand(p);
        if (item == null) return;
        String first = a[0].toLowerCase(Locale.ROOT);

        switch (first) {
            case "list" -> {
                ItemData d = ItemData.read(item);
                if (d.stats.isEmpty()) {
                    m(p, "stat.list.none");
                    return;
                }
                m(p, "stat.list.header");
                for (Map.Entry<StatType, Double> e : d.stats.entrySet()) {
                    m(p, "stat.list.line", "name", e.getKey().display(),
                            "value", e.getKey().unit() == StatType.Unit.BOOL ? "enabled" : e.getKey().format(e.getValue()));
                }
                return;
            }
            case "clear" -> {
                edit(p, item, (meta, d) -> d.stats.clear());
                m(p, "stat.cleared");
                return;
            }
            case "remove" -> {
                if (a.length < 2) {
                    m(p, "stat.usage");
                    return;
                }
                StatType t = StatType.fromId(a[1]);
                if (t == null) {
                    m(p, "unknown-stat", "stat", a[1]);
                    return;
                }
                edit(p, item, (meta, d) -> d.stats.remove(t));
                m(p, "stat.removed", "name", t.display());
                return;
            }
            default -> {
                // fall through to set
            }
        }

        StatType t = StatType.fromId(a[0]);
        if (t == null) {
            m(p, "unknown-stat", "stat", a[0]);
            return;
        }
        Double value;
        if (a.length < 2) {
            if (t.unit() != StatType.Unit.BOOL) {
                m(p, "stat.usage");
                return;
            }
            value = 1.0;
        } else {
            String raw = a[1].toLowerCase(Locale.ROOT);
            if (t.unit() == StatType.Unit.BOOL && (raw.equals("true") || raw.equals("on") || raw.equals("yes"))) value = 1.0;
            else if (t.unit() == StatType.Unit.BOOL && (raw.equals("false") || raw.equals("off") || raw.equals("no"))) value = 0.0;
            else value = parseDouble(a[1].replace("%", ""));
        }
        if (value == null || Math.abs(value) > 1_000_000) {
            m(p, "not-a-number", "value", a[1]);
            return;
        }
        double v = value;
        edit(p, item, (meta, d) -> {
            if (v == 0) d.stats.remove(t);
            else d.stats.put(t, v);
        });
        if (v == 0) m(p, "stat.removed", "name", t.display());
        else m(p, "stat.set", "name", t.display(),
                "value", t.unit() == StatType.Unit.BOOL ? "enabled" : t.format(v));
    }

    // ================================================================================= enchant

    private void enchant(Player p, String[] a) {
        if (a.length == 0) {
            plugin.menus().openEnchantGroups(p);
            return;
        }
        ItemStack item = hand(p);
        if (item == null) return;
        String first = a[0].toLowerCase(Locale.ROOT);
        if (first.equals("clear")) {
            edit(p, item, (meta, d) -> {
                for (Enchantment e : new ArrayList<>(meta.getEnchants().keySet())) meta.removeEnchant(e);
            });
            m(p, "enchant.cleared");
            return;
        }
        if (first.equals("list")) {
            ItemMeta meta = item.getItemMeta();
            if (meta == null || !meta.hasEnchants()) {
                m(p, "enchant.none");
                return;
            }
            m(p, "enchant.list.header");
            for (Map.Entry<Enchantment, Integer> e : meta.getEnchants().entrySet()) {
                m(p, "enchant.list.line", "name", Text.titleCase(Registries.enchantKey(e.getKey())),
                        "level", String.valueOf(e.getValue()));
            }
            return;
        }
        Enchantment ench = Registries.enchantment(a[0]);
        if (ench == null) {
            m(p, "unknown-enchantment", "enchant", a[0]);
            return;
        }
        if (a.length < 2) {
            m(p, "enchant.usage");
            return;
        }
        Integer lvl = parseInt(a[1]);
        if (lvl == null || lvl < 0 || lvl > 255) {
            m(p, "invalid-range", "value", a[1], "min", "0", "max", "255");
            return;
        }
        if (item.getType() == Material.ENCHANTED_BOOK) {
            m(p, "enchant.book");
            return;
        }
        int level = lvl;
        edit(p, item, (meta, d) -> {
            if (level == 0) meta.removeEnchant(ench);
            else meta.addEnchant(ench, level, true);
        });
        String nm = Text.titleCase(Registries.enchantKey(ench));
        if (level == 0) m(p, "enchant.removed", "name", nm);
        else m(p, "enchant.applied", "name", nm, "level", String.valueOf(level));
    }

    // =================================================================================== effect

    private void effect(Player p, String[] a) {
        if (a.length == 0) {
            plugin.menus().openEffects(p);
            return;
        }
        ItemStack item = hand(p);
        if (item == null) return;
        String sub = a[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "add", "set" -> {
                if (a.length < 3) {
                    m(p, "effect.usage");
                    return;
                }
                PotionEffectType t = Registries.effect(a[1]);
                if (t == null) {
                    m(p, "unknown-effect", "effect", a[1]);
                    return;
                }
                Integer lvl = parseInt(a[2]);
                if (lvl == null || lvl < 0 || lvl > 255) {
                    m(p, "invalid-range", "value", a[2], "min", "0", "max", "255");
                    return;
                }
                String key = Registries.effectKey(t);
                int level = lvl;
                edit(p, item, (meta, d) -> {
                    if (level == 0) d.effects.remove(key);
                    else d.effects.put(key, level);
                });
                if (level == 0) m(p, "effect.removed", "name", Text.titleCase(key));
                else m(p, "effect.added", "name", Text.titleCase(key), "level", Text.roman(level));
            }
            case "remove" -> {
                if (a.length < 2) {
                    m(p, "effect.usage");
                    return;
                }
                PotionEffectType t = Registries.effect(a[1]);
                String key = t == null ? a[1].toLowerCase(Locale.ROOT) : Registries.effectKey(t);
                edit(p, item, (meta, d) -> d.effects.remove(key));
                m(p, "effect.removed", "name", Text.titleCase(key));
            }
            case "clear" -> {
                edit(p, item, (meta, d) -> d.effects.clear());
                m(p, "effect.cleared");
            }
            case "list" -> {
                ItemData d = ItemData.read(item);
                if (d.effects.isEmpty()) {
                    m(p, "effect.none");
                    return;
                }
                m(p, "effect.list.header");
                for (Map.Entry<String, Integer> e : d.effects.entrySet()) {
                    m(p, "effect.list.line", "name", Text.titleCase(e.getKey()), "level", Text.roman(e.getValue()));
                }
            }
            default -> m(p, "effect.usage");
        }
    }

    // ==================================================================================== skill

    private void skill(Player p, String[] a) {
        if (a.length == 0) {
            plugin.menus().openSkills(p);
            return;
        }
        ItemStack item = hand(p);
        if (item == null) return;
        String sub = a[0].toLowerCase(Locale.ROOT);
        int max = plugin.getConfig().getInt("skills.max-level", 100);

        switch (sub) {
            case "add", "set" -> {
                if (a.length < 3) {
                    m(p, "skill.usage");
                    return;
                }
                Skill s = plugin.skills().get(a[1]);
                if (s == null) {
                    m(p, "unknown-skill", "skill", a[1]);
                    return;
                }
                Integer lvl = parseInt(a[2]);
                if (lvl == null || lvl < 0 || lvl > max) {
                    m(p, "invalid-range", "value", a[2], "min", "0", "max", String.valueOf(max));
                    return;
                }
                Double cooldown = null;
                if (a.length >= 4) {
                    cooldown = parseCooldown(a[3]);
                    if (cooldown == null) {
                        m(p, "not-a-number", "value", a[3]);
                        return;
                    }
                }
                int level = lvl;
                Double cdArg = cooldown;
                edit(p, item, (meta, d) -> {
                    if (level == 0) {
                        d.skills.remove(s.id());
                        d.skillCooldowns.remove(s.id());
                        return;
                    }
                    d.skills.put(s.id(), level);
                    if (cdArg != null) {
                        if (cdArg <= 0) d.skillCooldowns.remove(s.id());
                        else d.skillCooldowns.put(s.id(), cdArg);
                    }
                });
                if (level == 0) {
                    m(p, "skill.removed", "name", s.name());
                    return;
                }
                ItemData after = ItemData.read(item);
                double effective = after.skillCooldowns.getOrDefault(s.id(), s.cooldown());
                m(p, "skill.added", "name", s.name(), "level", Text.roman(level), "cooldown", Text.num(effective));
            }
            case "remove" -> {
                if (a.length < 2) {
                    m(p, "skill.usage");
                    return;
                }
                Skill s = plugin.skills().get(a[1]);
                String id = s == null ? a[1].toLowerCase(Locale.ROOT) : s.id();
                edit(p, item, (meta, d) -> {
                    d.skills.remove(id);
                    d.skillCooldowns.remove(id);
                });
                m(p, "skill.removed", "name", s == null ? Text.titleCase(id) : s.name());
            }
            case "clear" -> {
                edit(p, item, (meta, d) -> {
                    d.skills.clear();
                    d.skillCooldowns.clear();
                });
                m(p, "skill.cleared");
            }
            case "cooldown" -> {
                if (a.length < 3) {
                    m(p, "skill.usage");
                    return;
                }
                Skill s = plugin.skills().get(a[1]);
                if (s == null) {
                    m(p, "unknown-skill", "skill", a[1]);
                    return;
                }
                Double cd = parseCooldown(a[2]);
                if (cd == null) {
                    m(p, "not-a-number", "value", a[2]);
                    return;
                }
                double seconds = cd;
                edit(p, item, (meta, d) -> {
                    if (seconds <= 0) d.skillCooldowns.remove(s.id());
                    else d.skillCooldowns.put(s.id(), seconds);
                });
                if (seconds <= 0) m(p, "skill.cooldown-reset", "name", s.name());
                else m(p, "skill.cooldown-set", "name", s.name(), "seconds", Text.num(seconds));
            }
            case "list" -> {
                ItemData d = ItemData.read(item);
                if (d.skills.isEmpty()) {
                    m(p, "skill.none");
                    return;
                }
                m(p, "skill.list.header");
                for (Map.Entry<String, Integer> e : d.skills.entrySet()) {
                    Skill s = plugin.skills().get(e.getKey());
                    double cd = d.skillCooldowns.getOrDefault(e.getKey(), s == null ? 0 : s.cooldown());
                    m(p, "skill.list.line",
                            "name", s == null ? Text.titleCase(e.getKey()) : s.name(),
                            "level", Text.roman(e.getValue()),
                            "cooldown", Text.num(cd));
                }
            }
            default -> m(p, "skill.usage");
        }
    }

    // =================================================================================== action

    private void action(Player p, String[] a) {
        if (a.length == 0) {
            actionHelp(p);
            return;
        }
        ItemStack item = hand(p);
        if (item == null) return;
        String sub = a[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "set", "add" -> {
                if (a.length < 3) {
                    m(p, "action.usage");
                    return;
                }
                ActionTrigger t = ActionTrigger.fromId(a[1]);
                if (t == null) {
                    m(p, "unknown-trigger", "trigger", a[1], "triggers", triggerNames());
                    return;
                }
                String command = normalizeAction(String.join(" ", Arrays.copyOfRange(a, 2, a.length)));
                boolean replace = sub.equals("set");
                edit(p, item, (meta, d) -> {
                    List<String> list = d.actions.computeIfAbsent(t, k -> new ArrayList<>());
                    if (replace) list.clear();
                    list.add(command);
                });
                m(p, replace ? "action.set" : "action.added", "trigger", t.id(), "command", command);
            }
            case "remove" -> {
                if (a.length < 3) {
                    m(p, "action.usage");
                    return;
                }
                ActionTrigger t = ActionTrigger.fromId(a[1]);
                Integer idx = parseInt(a[2]);
                if (t == null) {
                    m(p, "unknown-trigger", "trigger", a[1], "triggers", triggerNames());
                    return;
                }
                ItemData d0 = ItemData.read(item);
                List<String> cur = d0.actions.get(t);
                if (idx == null || cur == null || idx < 1 || idx > cur.size()) {
                    m(p, "action.bad-number", "number", a[2], "trigger", t.id());
                    return;
                }
                int i = idx - 1;
                edit(p, item, (meta, d) -> {
                    List<String> list = d.actions.get(t);
                    if (list != null && i < list.size()) list.remove(i);
                });
                m(p, "action.removed", "trigger", t.id(), "number", String.valueOf(idx));
            }
            case "clear" -> {
                if (a.length >= 2) {
                    ActionTrigger t = ActionTrigger.fromId(a[1]);
                    if (t == null) {
                        m(p, "unknown-trigger", "trigger", a[1], "triggers", triggerNames());
                        return;
                    }
                    edit(p, item, (meta, d) -> d.actions.remove(t));
                    m(p, "action.cleared-trigger", "trigger", t.id());
                } else {
                    edit(p, item, (meta, d) -> {
                        d.actions.clear();
                        d.actionCooldown = 0;
                    });
                    m(p, "action.cleared");
                }
            }
            case "list" -> {
                ItemData d = ItemData.read(item);
                if (d.actions.isEmpty()) {
                    m(p, "action.none");
                    return;
                }
                for (Map.Entry<ActionTrigger, List<String>> e : d.actions.entrySet()) {
                    m(p, "action.list.header", "trigger", e.getKey().id(), "description", e.getKey().description());
                    int n = 1;
                    for (String c : e.getValue()) {
                        m(p, "action.list.line", "number", String.valueOf(n++), "command", c);
                    }
                }
                if (d.actionCooldown > 0) m(p, "action.list.cooldown", "seconds", Text.num(d.actionCooldown));
            }
            case "cooldown" -> {
                if (a.length < 2) {
                    m(p, "action.usage");
                    return;
                }
                Double sec = parseCooldown(a[1]);
                if (sec == null) {
                    m(p, "not-a-number", "value", a[1]);
                    return;
                }
                double s = sec;
                edit(p, item, (meta, d) -> d.actionCooldown = s);
                if (s <= 0) m(p, "action.cooldown-reset");
                else m(p, "action.cooldown-set", "seconds", Text.num(s));
            }
            default -> actionHelp(p);
        }
    }

    private void actionHelp(Player p) {
        m(p, "action.usage");
        for (String line : plugin.messages().list("action.help")) p.sendMessage(" " + line);
        p.sendMessage(" " + Text.hex(0x8B93A7) + "Triggers: " + Text.hex(0xC9D1D9) + triggerNames());
        p.sendMessage(" " + Text.hex(0x8B93A7) + "Prefixes: " + Text.hex(0xC9D1D9) + String.join(" ", ACTION_PREFIXES)
                + "   Placeholders: %player% %world% %x% %y% %z%");
    }

    private static String triggerNames() {
        StringBuilder sb = new StringBuilder();
        for (ActionTrigger t : ActionTrigger.values()) sb.append(sb.length() > 0 ? ", " : "").append(t.id());
        return sb.toString();
    }

    /** Accepts ItemTag style types: "command", "commandasop", "commandasconsole", "message", "sound". */
    private static String normalizeAction(String c) {
        String lower = c.toLowerCase(Locale.ROOT);
        String[][] map = {{"commandasconsole ", "[console] "}, {"commandasop ", "[op] "}, {"command ", "[player] "},
                {"message ", "[message] "}, {"sound ", "[sound] "}};
        for (String[] m : map) {
            if (lower.startsWith(m[0])) return m[1] + c.substring(m[0].length());
        }
        return c;
    }

    // ===================================================================================== lore

    private void lore(Player p, String[] a) {
        if (a.length == 0) {
            m(p, "lore.usage");
            return;
        }
        ItemStack item = hand(p);
        if (item == null) return;
        String sub = a[0].toLowerCase(Locale.ROOT);

        switch (sub) {
            case "add" -> {
                String text = a.length > 1 ? String.join(" ", Arrays.copyOfRange(a, 1, a.length)) : "";
                edit(p, item, (meta, d) -> d.lore.add(text));
                m(p, "lore.added");
            }
            case "blank", "empty", "space" -> {
                edit(p, item, (meta, d) -> d.lore.add(""));
                m(p, "lore.blank");
            }
            case "addbefore", "add-before", "before" -> {
                String text = a.length > 1 ? String.join(" ", Arrays.copyOfRange(a, 1, a.length)) : "";
                edit(p, item, (meta, d) -> d.loreBefore.add(text));
                m(p, "lore.addbefore");
            }
            case "addafter", "add-after", "after" -> {
                String text = a.length > 1 ? String.join(" ", Arrays.copyOfRange(a, 1, a.length)) : "";
                edit(p, item, (meta, d) -> d.loreAfter.add(text));
                m(p, "lore.addafter");
            }
            case "insert" -> {
                if (a.length < 2) {
                    m(p, "lore.usage");
                    return;
                }
                Integer line = parseInt(a[1]);
                String text = a.length > 2 ? String.join(" ", Arrays.copyOfRange(a, 2, a.length)) : "";
                if (line == null || line < 1) {
                    m(p, "lore.invalid-line", "line", a[1], "size", String.valueOf(ItemData.read(item).lore.size()));
                    return;
                }
                int idx = line - 1;
                edit(p, item, (meta, d) -> d.lore.add(Math.min(idx, d.lore.size()), text));
                m(p, "lore.inserted", "line", String.valueOf(line));
            }
            case "set" -> {
                if (a.length < 3) {
                    m(p, "lore.usage");
                    return;
                }
                Integer line = parseInt(a[1]);
                if (!validLine(p, item, line)) return;
                String text = String.join(" ", Arrays.copyOfRange(a, 2, a.length));
                int idx = line - 1;
                edit(p, item, (meta, d) -> d.lore.set(idx, text));
                m(p, "lore.set", "line", String.valueOf(line));
            }
            case "remove", "delete" -> {
                if (a.length < 2) {
                    m(p, "lore.usage");
                    return;
                }
                Integer line = parseInt(a[1]);
                if (!validLine(p, item, line)) return;
                int idx = line - 1;
                edit(p, item, (meta, d) -> d.lore.remove(idx));
                m(p, "lore.removed", "line", String.valueOf(line));
            }
            case "clear", "reset" -> {
                edit(p, item, (meta, d) -> {
                    d.lore.clear();
                    d.loreBefore.clear();
                    d.loreAfter.clear();
                });
                m(p, "lore.cleared");
            }
            case "replace" -> {
                if (a.length < 3) {
                    m(p, "lore.usage");
                    return;
                }
                String find = a[1];
                String with = String.join(" ", Arrays.copyOfRange(a, 2, a.length));
                int[] count = {0};
                edit(p, item, (meta, d) -> {
                    for (int i = 0; i < d.lore.size(); i++) {
                        String l = d.lore.get(i);
                        if (l.contains(find)) {
                            d.lore.set(i, l.replace(find, with));
                            count[0]++;
                        }
                    }
                });
                m(p, "lore.replaced", "count", String.valueOf(count[0]));
            }
            case "swap" -> {
                if (a.length < 3) {
                    m(p, "lore.usage");
                    return;
                }
                Integer l1 = parseInt(a[1]);
                Integer l2 = parseInt(a[2]);
                if (!validLine(p, item, l1) || !validLine(p, item, l2)) return;
                int i1 = l1 - 1;
                int i2 = l2 - 1;
                edit(p, item, (meta, d) -> Collections.swap(d.lore, i1, i2));
                m(p, "lore.swapped", "first", String.valueOf(l1), "second", String.valueOf(l2));
            }
            case "list" -> {
                ItemData d = ItemData.read(item);
                if (d.lore.isEmpty() && d.loreBefore.isEmpty() && d.loreAfter.isEmpty()) {
                    m(p, "lore.list.none");
                    return;
                }
                int n = 1;
                if (!d.lore.isEmpty()) {
                    m(p, "lore.list.header");
                    for (String l : d.lore) m(p, "lore.list.line", "line", String.valueOf(n++), "text", Text.color(l));
                }
                if (!d.loreBefore.isEmpty()) {
                    m(p, "lore.list.before-header");
                    n = 1;
                    for (String l : d.loreBefore) m(p, "lore.list.line", "line", String.valueOf(n++), "text", Text.color(l));
                }
                if (!d.loreAfter.isEmpty()) {
                    m(p, "lore.list.after-header");
                    n = 1;
                    for (String l : d.loreAfter) m(p, "lore.list.line", "line", String.valueOf(n++), "text", Text.color(l));
                }
            }
            default -> m(p, "lore.usage");
        }
    }

    private boolean validLine(Player p, ItemStack item, Integer line) {
        int size = ItemData.read(item).lore.size();
        if (line == null || line < 1 || line > size) {
            m(p, "lore.invalid-line", "line", line == null ? "?" : String.valueOf(line), "size", String.valueOf(size));
            return false;
        }
        return true;
    }

    // ==================================================================================== rename

    private void rename(Player p, String[] a) {
        ItemStack item = hand(p);
        if (item == null) return;
        if (a.length == 0) {
            edit(p, item, (meta, d) -> meta.setDisplayName(null));
            m(p, "rename.reset");
            return;
        }
        String raw = String.join(" ", a);
        String colored = Text.color(raw);
        edit(p, item, (meta, d) -> meta.setDisplayName("\u00A7r" + colored));
        m(p, "rename.set", "name", colored);
    }

    // ================================================================================ hide flags

    private void hide(Player p, String[] a) {
        if (a.length == 0) {
            m(p, "hide.usage", "flags", flagNames());
            return;
        }
        if (a[0].equalsIgnoreCase("all")) {
            hideAll(p, true);
            return;
        }
        ItemFlag flag = findFlag(a[0]);
        if (flag == null) {
            m(p, "unknown-flag", "flag", a[0], "flags", flagNames());
            return;
        }
        ItemStack item = hand(p);
        if (item == null) return;
        boolean[] now = {false};
        edit(p, item, (meta, d) -> {
            if (meta.hasItemFlag(flag)) {
                meta.removeItemFlags(flag);
            } else {
                meta.addItemFlags(flag);
                now[0] = true;
            }
        });
        m(p, now[0] ? "hide.hiding" : "hide.showing", "flag", flag.name());
    }

    private void hideAll(Player p, boolean hide) {
        ItemStack item = hand(p);
        if (item == null) return;
        edit(p, item, (meta, d) -> {
            for (ItemFlag f : ItemFlag.values()) {
                if (hide) meta.addItemFlags(f);
                else meta.removeItemFlags(f);
            }
        });
        m(p, hide ? "hide.all-hidden" : "hide.all-shown");
    }

    private static ItemFlag findFlag(String raw) {
        String s = raw.toUpperCase(Locale.ROOT).replace('-', '_');
        for (ItemFlag f : ItemFlag.values()) {
            if (f.name().equals(s) || f.name().equals("HIDE_" + s)) return f;
        }
        return null;
    }

    private static String flagNames() {
        StringBuilder sb = new StringBuilder();
        for (ItemFlag f : ItemFlag.values()) sb.append(sb.length() > 0 ? ", " : "").append(f.name().toLowerCase(Locale.ROOT).replace("hide_", ""));
        return sb.toString();
    }

    // ============================================================================== unbreakable

    private void unbreakable(Player p) {
        ItemStack item = hand(p);
        if (item == null) return;
        boolean[] now = {false};
        edit(p, item, (meta, d) -> {
            now[0] = !meta.isUnbreakable();
            meta.setUnbreakable(now[0]);
        });
        m(p, now[0] ? "unbreakable.on" : "unbreakable.off");
    }

    // ====================================================================================== armor

    private void armor(Player p, String[] a) {
        if (a.length == 0) {
            m(p, "armor.usage");
            return;
        }
        ItemStack item = hand(p);
        if (item == null) return;
        String sub = a[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "set" -> {
                if (a.length < 2) {
                    m(p, "armor.usage");
                    return;
                }
                ArmorSlot slot = ArmorSlot.parse(a[1]);
                if (slot == null) {
                    m(p, "armor.invalid-slot", "slot", a[1]);
                    return;
                }
                edit(p, item, (meta, d) -> {
                    d.armorSlot = slot.name();
                    slot.applyTo(meta);
                });
                m(p, "armor.set", "slot", slot.display);
            }
            case "remove", "clear", "unset" -> {
                edit(p, item, (meta, d) -> {
                    d.armorSlot = null;
                    ArmorSlot.clearFrom(meta);
                });
                m(p, "armor.removed");
            }
            case "info", "show" -> {
                ArmorSlot cur = ItemData.armorSlotOf(item);
                if (cur == null) m(p, "armor.not-set");
                else m(p, "armor.show", "slot", cur.display);
            }
            default -> m(p, "armor.usage");
        }
    }

    // ================================================================================ tab complete

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] a) {
        if (!sender.hasPermission("beachboxitem.admin")) return Collections.emptyList();
        if (a.length == 1) return filter(SUBS, a[0]);

        String sub = a[0].toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        ItemData data = null;
        if (sender instanceof Player p) {
            ItemStack it = p.getInventory().getItemInMainHand();
            if (it != null && !it.getType().isAir()) data = ItemData.read(it);
        }

        switch (sub) {
            case "stat", "stats" -> {
                if (a.length == 2) {
                    for (StatType t : StatType.values()) out.add(t.id());
                    out.addAll(List.of("remove", "clear", "list"));
                } else if (a.length == 3) {
                    if (a[1].equalsIgnoreCase("remove")) {
                        if (data != null) for (StatType t : data.stats.keySet()) out.add(t.id());
                    } else {
                        StatType t = StatType.fromId(a[1]);
                        if (t != null) {
                            if (t.unit() == StatType.Unit.BOOL) out.addAll(List.of("1", "0"));
                            else {
                                out.add(Text.num(t.step()));
                                out.add(Text.num(t.step() * 2));
                                out.add(Text.num(t.step() * 5));
                                out.add(Text.num(t.step() * 10));
                                out.add("0");
                            }
                        }
                    }
                }
            }
            case "enchant", "enchantment", "ench" -> {
                if (a.length == 2) {
                    for (Enchantment e : Registries.enchantments()) {
                        if (e.getKey().getNamespace().equals("minecraft")) out.add(Registries.enchantKey(e));
                    }
                    out.addAll(List.of("list", "clear"));
                } else if (a.length == 3) {
                    Enchantment e = Registries.enchantment(a[1]);
                    out.add("0");
                    if (e != null) for (int i = 1; i <= Math.min(10, e.getMaxLevel() + 2); i++) out.add(String.valueOf(i));
                    out.add("255");
                }
            }
            case "effect", "effects" -> {
                if (a.length == 2) out.addAll(List.of("add", "remove", "clear", "list"));
                else if (a.length == 3 && (a[1].equalsIgnoreCase("add") || a[1].equalsIgnoreCase("set"))) {
                    for (PotionEffectType t : Registries.effects()) out.add(Registries.effectKey(t));
                } else if (a.length == 3 && a[1].equalsIgnoreCase("remove")) {
                    if (data != null) out.addAll(data.effects.keySet());
                } else if (a.length == 4) {
                    out.addAll(List.of("1", "2", "3", "4", "5", "10"));
                }
            }
            case "skill", "skills" -> {
                if (a.length == 2) out.addAll(List.of("add", "remove", "clear", "list", "cooldown"));
                else if (a.length == 3 && (a[1].equalsIgnoreCase("add") || a[1].equalsIgnoreCase("set"))) {
                    for (Skill s : plugin.skills().all()) out.add(s.id());
                } else if (a.length == 3 && (a[1].equalsIgnoreCase("remove") || a[1].equalsIgnoreCase("cooldown"))) {
                    if (data != null) out.addAll(data.skills.keySet());
                } else if (a.length == 4) {
                    if (a[1].equalsIgnoreCase("cooldown")) out.addAll(List.of("5", "10", "15", "30", "60", "default"));
                    else out.addAll(List.of("1", "2", "3", "5", "10"));
                } else if (a.length == 5) {
                    out.addAll(List.of("5", "10", "15", "30", "60", "120", "default"));
                }
            }
            case "action", "actions" -> {
                if (a.length == 2) out.addAll(List.of("set", "add", "remove", "clear", "list", "cooldown"));
                else if (a.length == 3 && List.of("set", "add", "remove", "clear").contains(a[1].toLowerCase(Locale.ROOT))) {
                    for (ActionTrigger t : ActionTrigger.values()) out.add(t.id());
                } else if (a.length == 4 && (a[1].equalsIgnoreCase("set") || a[1].equalsIgnoreCase("add"))) {
                    out.addAll(ACTION_PREFIXES);
                } else if (a.length == 4 && a[1].equalsIgnoreCase("remove") && data != null) {
                    ActionTrigger t = ActionTrigger.fromId(a[2]);
                    List<String> l = t == null ? null : data.actions.get(t);
                    if (l != null) for (int i = 1; i <= l.size(); i++) out.add(String.valueOf(i));
                } else if (a.length == 3 && a[1].equalsIgnoreCase("cooldown")) {
                    out.addAll(List.of("0", "1", "5", "10", "30", "60"));
                }
            }
            case "lore" -> {
                if (a.length == 2) out.addAll(List.of("add", "addbefore", "addafter", "insert", "set", "remove", "clear", "list", "blank", "replace", "swap"));
                else if (a.length == 3 && List.of("insert", "set", "remove", "swap").contains(a[1].toLowerCase(Locale.ROOT)) && data != null) {
                    for (int i = 1; i <= data.lore.size() + (a[1].equalsIgnoreCase("insert") ? 1 : 0); i++) out.add(String.valueOf(i));
                }
            }
            case "armor", "wear", "wearable" -> {
                if (a.length == 2) out.addAll(List.of("set", "remove", "info"));
                else if (a.length == 3 && a[1].equalsIgnoreCase("set")) out.addAll(List.of("head", "chest", "legs", "feet"));
            }
            case "hide" -> {
                if (a.length == 2) {
                    for (ItemFlag f : ItemFlag.values()) out.add(f.name().toLowerCase(Locale.ROOT).replace("hide_", ""));
                    out.add("all");
                }
            }
            default -> {
                // nothing to complete
            }
        }
        return filter(out, a[a.length - 1]);
    }

    private static List<String> filter(List<String> options, String typed) {
        String t = typed.toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        for (String s : options) if (s.toLowerCase(Locale.ROOT).startsWith(t)) out.add(s);
        return out;
    }
}
