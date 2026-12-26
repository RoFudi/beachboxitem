package com.beachbox.item.gui;

import com.beachbox.item.BeachBoxItem;
import com.beachbox.item.data.ActionTrigger;
import com.beachbox.item.data.ItemData;
import com.beachbox.item.skill.Skill;
import com.beachbox.item.stat.StatAttributes;
import com.beachbox.item.stat.StatCategory;
import com.beachbox.item.stat.StatType;
import com.beachbox.item.util.ArmorSlot;
import com.beachbox.item.util.Registries;
import com.beachbox.item.util.Text;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * All GUIs. The main menu lists every stat, effect, skill and enchantment; every icon can also be clicked to
 * apply it to the item in your hand.
 */
public final class MenuManager {

    private static final int PAGE_SIZE = 45;
    private static final int GRAY = 0x8B93A7;
    private static final int TEXT = 0xC9D1D9;

    private record Entry(ItemStack icon, BiConsumer<Player, ClickType> click) {
    }

    /** Enchantment browsing groups (one button per weapon / armor type). */
    public enum EnchantGroup {
        ALL("All Enchantments", Material.ENCHANTED_BOOK, null),
        SWORD("Swords", Material.DIAMOND_SWORD, Material.DIAMOND_SWORD),
        AXE("Axes", Material.DIAMOND_AXE, Material.DIAMOND_AXE),
        PICKAXE("Pickaxes", Material.DIAMOND_PICKAXE, Material.DIAMOND_PICKAXE),
        SHOVEL("Shovels", Material.DIAMOND_SHOVEL, Material.DIAMOND_SHOVEL),
        HOE("Hoes", Material.DIAMOND_HOE, Material.DIAMOND_HOE),
        BOW("Bows", Material.BOW, Material.BOW),
        CROSSBOW("Crossbows", Material.CROSSBOW, Material.CROSSBOW),
        TRIDENT("Tridents", Material.TRIDENT, Material.TRIDENT),
        MACE("Maces", Material.MACE, Material.MACE),
        FISHING_ROD("Fishing Rods", Material.FISHING_ROD, Material.FISHING_ROD),
        HELMET("Helmets", Material.DIAMOND_HELMET, Material.DIAMOND_HELMET),
        CHESTPLATE("Chestplates", Material.DIAMOND_CHESTPLATE, Material.DIAMOND_CHESTPLATE),
        LEGGINGS("Leggings", Material.DIAMOND_LEGGINGS, Material.DIAMOND_LEGGINGS),
        BOOTS("Boots", Material.DIAMOND_BOOTS, Material.DIAMOND_BOOTS),
        ELYTRA("Elytra", Material.ELYTRA, Material.ELYTRA),
        SHIELD("Shields", Material.SHIELD, Material.SHIELD);

        final String display;
        final Material icon;
        final Material sample;

        EnchantGroup(String display, Material icon, Material sample) {
            this.display = display;
            this.icon = icon;
            this.sample = sample;
        }

        boolean accepts(Enchantment e) {
            if (sample == null) return true;
            try {
                return e.canEnchantItem(new ItemStack(sample));
            } catch (Throwable t) {
                return false;
            }
        }
    }

    private final BeachBoxItem plugin;

    public MenuManager(BeachBoxItem plugin) {
        this.plugin = plugin;
    }

    // ------------------------------------------------------------------------------------ helpers

    private static String name(String text, int rgb) {
        return "\u00A7r" + Text.hex(rgb) + Text.smallCaps(text);
    }

    private static String gray(String s) {
        return Text.hex(GRAY) + s;
    }

    private static String txt(String s) {
        return Text.hex(TEXT) + s;
    }

    private static String hint(String s) {
        return Text.hex(0xFFD166) + "\u25B8 " + Text.hex(TEXT) + s;
    }

    private static ItemStack icon(Material m, String name, List<String> lore) {
        ItemStack it = new ItemStack(m);
        ItemMeta meta = it.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            meta.setLore(lore);
            for (ItemFlag f : ItemFlag.values()) meta.addItemFlags(f);
            it.setItemMeta(meta);
        }
        return it;
    }

    private static ItemStack pane(Material m) {
        return icon(m, " ", new ArrayList<>());
    }

    private static String title(String text) {
        return Text.gradient(Text.smallCaps(text), 0x4FACFE, 0x00F2FE, true);
    }

    private ItemStack held(Player p) {
        ItemStack it = p.getInventory().getItemInMainHand();
        return it == null || it.getType().isAir() ? null : it;
    }

    private ItemStack requireItem(Player p) {
        ItemStack it = held(p);
        if (it == null) plugin.messages().send(p, "no-item");
        return it;
    }

    private static double round(double v) {
        return Math.round(v * 10000.0) / 10000.0;
    }

    private static int categoryColor(StatCategory c) {
        return switch (c) {
            case OFFENSIVE -> 0xFF6B6B;
            case DEFENSIVE -> 0x6BB5FF;
            case ELEMENTAL -> 0xFFA94D;
            case MOVEMENT -> 0x69DB7C;
            case UTILITY -> 0xFFD43B;
            case SKILL -> 0xB197FC;
            case MINING -> 0x9BE8FF;
            case REQUIREMENT -> 0xADB5BD;
        };
    }

    private ItemStack heldPreview(Player p) {
        ItemStack h = held(p);
        if (h == null) {
            List<String> lore = new ArrayList<>();
            lore.add(gray("Hold an item in your main hand"));
            lore.add(gray("to edit it with this menu."));
            return icon(Material.BARRIER, name("No item in hand", 0xFF6B6B), lore);
        }
        return h.clone();
    }

    // --------------------------------------------------------------------------------- main menu

    public void openMain(Player p) {
        Menu m = new Menu(title("BeachBoxItem"), 5);
        m.setRenderer(() -> {
            for (int i = 0; i < m.size(); i++) m.set(i, pane(Material.GRAY_STAINED_GLASS_PANE), null);

            List<String> stats = new ArrayList<>();
            stats.add(gray(StatType.values().length + " custom stats in " + StatCategory.values().length + " categories"));
            stats.add("");
            stats.add(txt("Attack damage, criticals, lifesteal, elements,"));
            stats.add(txt("defense, dodge, mana, mining speed and more."));
            stats.add("");
            stats.add(hint("Click to browse"));
            m.set(10, icon(Material.NETHER_STAR, name("Stats", 0xF6D365), stats), (pl, c) -> openStatCategories(pl));

            List<String> effects = new ArrayList<>();
            effects.add(gray(Registries.effects().size() + " vanilla potion effects"));
            effects.add("");
            effects.add(txt("Granted while the item is in your hand."));
            effects.add("");
            effects.add(hint("Click to browse"));
            m.set(12, icon(Material.BREWING_STAND, name("Effects", 0x43E97B), effects), (pl, c) -> openEffects(pl));

            List<String> skills = new ArrayList<>();
            skills.add(gray(plugin.skills().size() + " animated skills"));
            skills.add("");
            skills.add(txt("Right-click with the item to cast them."));
            skills.add(txt("Block displays, item displays, particles & sounds."));
            skills.add("");
            skills.add(hint("Click to browse"));
            m.set(14, icon(Material.BLAZE_ROD, name("Skills", 0x4FACFE), skills), (pl, c) -> openSkills(pl));

            List<String> ench = new ArrayList<>();
            ench.add(gray(Registries.enchantments().size() + " vanilla enchantments"));
            ench.add("");
            ench.add(txt("Browse them per weapon or armor type."));
            ench.add(txt("Levels above vanilla maximum are allowed."));
            ench.add("");
            ench.add(hint("Click to browse"));
            m.set(16, icon(Material.ENCHANTED_BOOK, name("Enchantments", 0xC471F5), ench), (pl, c) -> openEnchantGroups(pl));

            m.set(22, heldPreview(p), null);

            List<String> lore = new ArrayList<>();
            lore.add(gray("/bi lore add <text>"));
            lore.add(gray("/bi lore insert <line> <text>"));
            lore.add(gray("/bi lore set <line> <text>"));
            lore.add(gray("/bi lore remove <line>"));
            lore.add(gray("/bi rename <name>"));
            lore.add("");
            lore.add(txt("Supports &-codes, &#RRGGBB and gradients."));
            m.set(29, icon(Material.NAME_TAG, name("Lore & Name", 0xFFB3C6), lore), null);

            List<String> act = new ArrayList<>();
            act.add(gray("/bi action set <trigger> <command>"));
            act.add(gray("/bi action add|remove|clear|list"));
            act.add("");
            act.add(txt("Triggers:"));
            for (ActionTrigger t : ActionTrigger.values()) act.add(gray(" - " + t.id()));
            act.add("");
            act.add(txt("Prefixes: [console] [player] [op] [message] [sound]"));
            m.set(30, icon(Material.COMMAND_BLOCK, name("Actions", 0xFF9F43), act), null);

            ItemStack h = held(p);
            boolean unb = h != null && h.hasItemMeta() && h.getItemMeta() != null && h.getItemMeta().isUnbreakable();
            List<String> ub = new ArrayList<>();
            ub.add(gray("Currently: ") + (unb ? Text.hex(0x7CFC9A) + "Unbreakable" : Text.hex(0xFF6B6B) + "Breakable"));
            ub.add("");
            ub.add(hint("Click to toggle"));
            m.set(32, icon(Material.ANVIL, name("Unbreakable", 0xA5D8FF), ub), (pl, c) -> {
                ItemStack item = requireItem(pl);
                if (item == null) return;
                ItemData.edit(item, (meta, d) -> meta.setUnbreakable(!meta.isUnbreakable()));
                pl.getInventory().setItemInMainHand(item);
                m.refresh();
            });

            List<String> hide = new ArrayList<>();
            hide.add(gray("Hides attributes, unbreakable text,"));
            hide.add(gray("dye, armor trim and other tooltips."));
            hide.add("");
            hide.add(hint("Left-click: hide all"));
            hide.add(hint("Right-click: show all"));
            m.set(33, icon(Material.ENDER_EYE, name("Hide Flags", 0xD0BFFF), hide), (pl, c) -> {
                ItemStack item = requireItem(pl);
                if (item == null) return;
                boolean hideAll = !c.isRightClick();
                ItemData.edit(item, (meta, d) -> {
                    for (ItemFlag f : ItemFlag.values()) {
                        if (hideAll) meta.addItemFlags(f);
                        else meta.removeItemFlags(f);
                    }
                });
                pl.getInventory().setItemInMainHand(item);
                m.refresh();
            });

            ArmorSlot worn = ItemData.armorSlotOf(held(p));
            List<String> wear = new ArrayList<>();
            wear.add(gray("Currently: ") + (worn == null ? Text.hex(0xFF6B6B) + "Not wearable" : Text.hex(0x7CFC9A) + worn.display));
            wear.add("");
            wear.add(txt("Lets any item be worn in an armor slot."));
            wear.add("");
            wear.add(hint("Left-click: next slot (head > chest > legs > feet)"));
            wear.add(hint("Right-click: remove"));
            m.set(31, icon(Material.IRON_HELMET, name("Wearable", 0x74C0FC), wear), (pl, c) -> {
                ItemStack item = requireItem(pl);
                if (item == null) return;
                ArmorSlot next = c.isRightClick() ? null : ArmorSlot.next(ItemData.armorSlotOf(item));
                ItemData.edit(item, (meta, d) -> {
                    d.armorSlot = next == null ? null : next.name();
                    if (next == null) ArmorSlot.clearFrom(meta);
                    else next.applyTo(meta);
                });
                pl.getInventory().setItemInMainHand(item);
                m.refresh();
            });

            m.set(40, icon(Material.BARRIER, name("Close", 0xFF6B6B), new ArrayList<>()), (pl, c) -> pl.closeInventory());
        });
        m.refresh();
        p.openInventory(m.getInventory());
    }

    // ------------------------------------------------------------------------------------- stats

    public void openStatCategories(Player p) {
        Menu m = new Menu(title("Stat Categories"), 4);
        m.setRenderer(() -> {
            for (int i = 0; i < m.size(); i++) m.set(i, pane(Material.GRAY_STAINED_GLASS_PANE), null);
            int slot = 10;
            for (StatCategory cat : StatCategory.values()) {
                List<String> lore = new ArrayList<>();
                lore.add(gray(StatType.inCategory(cat).size() + " stats"));
                lore.add("");
                lore.add(txt(cat.description()));
                lore.add("");
                lore.add(hint("Click to open"));
                m.set(slot++, icon(cat.icon(), name(cat.display(), categoryColor(cat)), lore), (pl, c) -> openStats(pl, cat));
            }
            List<String> all = new ArrayList<>();
            all.add(gray(StatType.values().length + " stats"));
            all.add("");
            all.add(hint("Click to open"));
            m.set(22, icon(Material.NETHER_STAR, name("All Stats", 0xF6D365), all), (pl, c) -> openStats(pl, null));
            m.set(31, icon(Material.ARROW, name("Back", 0xFFD166), new ArrayList<>()), (pl, c) -> openMain(pl));
        });
        m.refresh();
        p.openInventory(m.getInventory());
    }

    public void openStats(Player p, StatCategory cat) {
        String t = cat == null ? "All Stats" : cat.display() + " Stats";
        openList(p, t, () -> statEntries(p, cat), pl -> {
            if (cat == null) openMain(pl);
            else openStatCategories(pl);
        });
    }

    private List<Entry> statEntries(Player p, StatCategory cat) {
        ItemStack held = held(p);
        Map<StatType, Double> current = held == null ? Map.of() : ItemData.read(held).stats;
        List<Entry> out = new ArrayList<>();
        for (StatType t : StatType.values()) {
            if (cat != null && t.category() != cat) continue;
            Double v = current.get(t);
            List<String> lore = new ArrayList<>();
            lore.add(gray(t.category().display()));
            lore.add("");
            lore.add(txt(t.description()));
            StatAttributes.Binding vanillaBinding = StatAttributes.all().get(t);
            if (vanillaBinding != null) lore.add(gray("Vanilla attribute: ") + "\u00A7f" + vanillaBinding.attributeId());
            lore.add("");
            lore.add(gray("Command: ") + "\u00A7f/bi stat " + t.id() + (t.unit() == StatType.Unit.BOOL ? " [1]" : " <value>"));
            lore.add(gray("Current: ") + (v == null ? gray("not set")
                    : (v >= 0 ? Text.hex(0x7CFC9A) : Text.hex(0xFF6B6B)) + (t.unit() == StatType.Unit.BOOL ? "Enabled" : t.format(v))));
            lore.add("");
            if (t.unit() == StatType.Unit.BOOL) {
                lore.add(hint("Click: toggle on / off"));
            } else {
                String step = Text.num(t.step()) + (t.unit() == StatType.Unit.PERCENT ? "%" : "");
                lore.add(hint("Left-click: +" + step));
                lore.add(hint("Right-click: -" + step));
                lore.add(hint("Shift + Left: +" + Text.num(t.step() * 10) + (t.unit() == StatType.Unit.PERCENT ? "%" : "")));
            }
            lore.add(hint("Shift + Right: remove"));
            out.add(new Entry(icon(t.icon(), name(t.display(), categoryColor(t.category())), lore), (pl, c) -> editStat(pl, t, c)));
        }
        return out;
    }

    private void editStat(Player p, StatType t, ClickType click) {
        ItemStack item = requireItem(p);
        if (item == null) return;
        boolean shift = click.isShiftClick();
        boolean right = click.isRightClick();
        ItemData.edit(item, (meta, d) -> {
            double cur = d.stats.getOrDefault(t, 0.0);
            double next;
            if (shift && right) next = 0;
            else if (t.unit() == StatType.Unit.BOOL) next = cur > 0 ? 0 : 1;
            else next = round(cur + (right ? -1 : 1) * t.step() * (shift ? 10 : 1));
            if (next == 0) d.stats.remove(t);
            else d.stats.put(t, next);
        });
        p.getInventory().setItemInMainHand(item);
    }

    // ----------------------------------------------------------------------------------- effects

    public void openEffects(Player p) {
        openList(p, "Potion Effects", () -> effectEntries(p), this::openMain);
    }

    private List<Entry> effectEntries(Player p) {
        ItemStack held = held(p);
        Map<String, Integer> current = held == null ? Map.of() : ItemData.read(held).effects;
        List<Entry> out = new ArrayList<>();
        for (PotionEffectType t : Registries.effects()) {
            String key = Registries.effectKey(t);
            Integer lvl = current.get(key);
            List<String> lore = new ArrayList<>();
            lore.add(gray("Applied while the item is held"));
            lore.add("");
            lore.add(gray("Command: ") + "\u00A7f/bi effect add " + key + " <level>");
            lore.add(gray("Current: ") + (lvl == null ? gray("not set") : Text.hex(0xFFD166) + Text.roman(lvl) + gray(" (level " + lvl + ")")));
            lore.add("");
            lore.add(hint("Left-click: +1 level"));
            lore.add(hint("Right-click: -1 level"));
            lore.add(hint("Shift + Left: +5 levels"));
            lore.add(hint("Shift + Right: remove"));
            ItemStack ic = icon(Material.POTION, name(Text.titleCase(key), 0x43E97B), lore);
            ItemMeta meta = ic.getItemMeta();
            if (meta instanceof PotionMeta pm) {
                try {
                    pm.setColor(t.getColor());
                    ic.setItemMeta(pm);
                } catch (Throwable ignored) {
                    // colour not available
                }
            }
            out.add(new Entry(ic, (pl, c) -> editEffect(pl, key, c)));
        }
        return out;
    }

    private void editEffect(Player p, String key, ClickType click) {
        ItemStack item = requireItem(p);
        if (item == null) return;
        boolean shift = click.isShiftClick();
        boolean right = click.isRightClick();
        ItemData.edit(item, (meta, d) -> {
            int cur = d.effects.getOrDefault(key, 0);
            int next = shift && right ? 0 : cur + (right ? -1 : 1) * (shift ? 5 : 1);
            next = Math.min(255, next);
            if (next <= 0) d.effects.remove(key);
            else d.effects.put(key, next);
        });
        p.getInventory().setItemInMainHand(item);
    }

    // ------------------------------------------------------------------------------------ skills

    public void openSkills(Player p) {
        openList(p, "Skills", () -> skillEntries(p), this::openMain);
    }

    private List<Entry> skillEntries(Player p) {
        ItemStack held = held(p);
        ItemData data = held == null ? new ItemData() : ItemData.read(held);
        List<Entry> out = new ArrayList<>();
        boolean mana = plugin.getConfig().getBoolean("mana.enabled", true);
        for (Skill s : plugin.skills().all()) {
            Integer lvl = data.skills.get(s.id());
            List<String> lore = new ArrayList<>();
            lore.add(txt(s.description()));
            lore.add("");
            double cd = data.skillCooldowns.getOrDefault(s.id(), s.cooldown());
            lore.add(gray("Cooldown: ") + "\u00A7f" + Text.num(cd) + "s" + (mana ? gray("   Mana: ") + "\u00A7f" + Text.num(s.manaCost()) : ""));
            lore.add(gray("Trigger: ") + "\u00A7fRight-click with the item");
            lore.add(gray("Command: ") + "\u00A7f/bi skill add " + s.id() + " <level>");
            lore.add(gray("Current: ") + (lvl == null ? gray("not set") : Text.hex(0xFFD166) + Text.roman(lvl) + gray(" (level " + lvl + ")")));
            lore.add("");
            lore.add(hint("Left-click: +1 level"));
            lore.add(hint("Right-click: -1 level"));
            lore.add(hint("Shift + Left: +5 levels"));
            lore.add(hint("Shift + Right: remove"));
            lore.add(hint("Middle-click: reset cooldown"));
            out.add(new Entry(icon(s.icon(), name(s.name(), 0x4FACFE), lore), (pl, c) -> editSkill(pl, s, c)));
        }
        return out;
    }

    private void editSkill(Player p, Skill s, ClickType click) {
        ItemStack item = requireItem(p);
        if (item == null) return;
        if (click == ClickType.MIDDLE) {
            ItemData.edit(item, (meta, d) -> d.skillCooldowns.remove(s.id()));
            p.getInventory().setItemInMainHand(item);
            return;
        }
        boolean shift = click.isShiftClick();
        boolean right = click.isRightClick();
        int max = plugin.getConfig().getInt("skills.max-level", 100);
        ItemData.edit(item, (meta, d) -> {
            int cur = d.skills.getOrDefault(s.id(), 0);
            int next = shift && right ? 0 : cur + (right ? -1 : 1) * (shift ? 5 : 1);
            next = Math.min(max, next);
            if (next <= 0) d.skills.remove(s.id());
            else d.skills.put(s.id(), next);
        });
        p.getInventory().setItemInMainHand(item);
    }

    // -------------------------------------------------------------------------------- enchantments

    public void openEnchantGroups(Player p) {
        Menu m = new Menu(title("Enchantments"), 5);
        m.setRenderer(() -> {
            for (int i = 0; i < m.size(); i++) m.set(i, pane(Material.GRAY_STAINED_GLASS_PANE), null);
            int[] slots = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30};
            int i = 0;
            for (EnchantGroup g : EnchantGroup.values()) {
                int count = 0;
                for (Enchantment e : Registries.enchantments()) if (g.accepts(e)) count++;
                List<String> lore = new ArrayList<>();
                lore.add(gray(count + " enchantments available"));
                lore.add("");
                lore.add(hint("Click to open"));
                if (i < slots.length) {
                    m.set(slots[i++], icon(g.icon, name(g.display, 0xC471F5), lore), (pl, c) -> openEnchants(pl, g));
                }
            }
            m.set(40, icon(Material.ARROW, name("Back", 0xFFD166), new ArrayList<>()), (pl, c) -> openMain(pl));
        });
        m.refresh();
        p.openInventory(m.getInventory());
    }

    public void openEnchants(Player p, EnchantGroup group) {
        openList(p, group.display, () -> enchantEntries(p, group), this::openEnchantGroups);
    }

    private List<Entry> enchantEntries(Player p, EnchantGroup group) {
        ItemStack held = held(p);
        ItemMeta hm = held == null ? null : held.getItemMeta();
        List<Entry> out = new ArrayList<>();
        for (Enchantment e : Registries.enchantments()) {
            if (!group.accepts(e)) continue;
            String key = Registries.enchantKey(e);
            int cur = hm == null ? 0 : hm.getEnchantLevel(e);
            StringBuilder applies = new StringBuilder();
            for (EnchantGroup g : EnchantGroup.values()) {
                if (g.sample != null && g.accepts(e)) {
                    if (applies.length() > 0) applies.append(", ");
                    applies.append(g.display);
                }
            }
            List<String> lore = new ArrayList<>();
            lore.add(gray("Vanilla max level: ") + "\u00A7f" + e.getMaxLevel() + gray(" (" + String.valueOf(e.getMaxLevel()) + ")"));
            lore.add(gray("Applies to: ") + txt(applies.length() == 0 ? "special items" : applies.toString()));
            lore.add("");
            lore.add(gray("Command: ") + "\u00A7f/bi enchant " + key + " <level>");
            lore.add(gray("Current: ") + (cur == 0 ? gray("not set") : Text.hex(0xFFD166) + cur + gray(" (level " + cur + ")")));
            lore.add("");
            lore.add(hint("Left-click: +1 level"));
            lore.add(hint("Right-click: -1 level"));
            lore.add(hint("Shift + Left: vanilla max level"));
            lore.add(hint("Shift + Right: remove"));
            out.add(new Entry(icon(Material.ENCHANTED_BOOK, name(Text.titleCase(key), 0xC471F5), lore), (pl, c) -> editEnchant(pl, e, c)));
        }
        return out;
    }

    private void editEnchant(Player p, Enchantment e, ClickType click) {
        ItemStack item = requireItem(p);
        if (item == null) return;
        boolean shift = click.isShiftClick();
        boolean right = click.isRightClick();
        ItemData.edit(item, (meta, d) -> {
            int cur = meta.getEnchantLevel(e);
            int next;
            if (shift && right) next = 0;
            else if (shift) next = e.getMaxLevel();
            else next = cur + (right ? -1 : 1);
            next = Math.max(0, Math.min(255, next));
            if (next == 0) meta.removeEnchant(e);
            else meta.addEnchant(e, next, true);
        });
        p.getInventory().setItemInMainHand(item);
    }

    // ----------------------------------------------------------------------------- paged list

    private void openList(Player p, String titleText, Supplier<List<Entry>> supplier, Consumer<Player> back) {
        Menu m = new Menu(title(titleText), 6);
        int[] page = {0};
        m.setRenderer(() -> {
            List<Entry> list = supplier.get();
            int pages = Math.max(1, (list.size() + PAGE_SIZE - 1) / PAGE_SIZE);
            page[0] = Math.max(0, Math.min(page[0], pages - 1));
            for (int i = 0; i < PAGE_SIZE; i++) {
                int idx = page[0] * PAGE_SIZE + i;
                if (idx >= list.size()) break;
                Entry en = list.get(idx);
                m.set(i, en.icon(), (pl, c) -> {
                    en.click().accept(pl, c);
                    m.refresh();
                });
            }
            for (int i = 45; i < 54; i++) m.set(i, pane(Material.BLACK_STAINED_GLASS_PANE), null);
            m.set(45, icon(Material.ARROW, name("Back", 0xFFD166), new ArrayList<>()), (pl, c) -> back.accept(pl));
            m.set(47, heldPreview(p), null);
            List<String> pageLore = new ArrayList<>();
            pageLore.add(gray(list.size() + " entries"));
            m.set(49, icon(Material.PAPER, name("Page " + (page[0] + 1) + " / " + pages, 0xE8E6F5), pageLore), null);
            if (page[0] > 0) {
                m.set(48, icon(Material.SPECTRAL_ARROW, name("Previous page", 0x7CFC9A), new ArrayList<>()), (pl, c) -> {
                    page[0]--;
                    m.refresh();
                });
            }
            if (page[0] < pages - 1) {
                m.set(50, icon(Material.SPECTRAL_ARROW, name("Next page", 0x7CFC9A), new ArrayList<>()), (pl, c) -> {
                    page[0]++;
                    m.refresh();
                });
            }
            m.set(53, icon(Material.BARRIER, name("Close", 0xFF6B6B), new ArrayList<>()), (pl, c) -> pl.closeInventory());
        });
        m.refresh();
        p.openInventory(m.getInventory());
    }
}
