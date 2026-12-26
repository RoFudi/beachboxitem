package com.beachbox.item.command;

import com.beachbox.item.BeachBoxItem;
import com.beachbox.item.stat.Stats;
import com.beachbox.item.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * /mana add|set|info and /manarepair.
 * <ul>
 *   <li>{@code /mana add <player> <amount>} - permanently adds to the player's maximum mana (negative removes)</li>
 *   <li>{@code /mana set <player> <amount>} - sets the permanent maximum mana bonus</li>
 *   <li>{@code /mana info [player]} - shows current / maximum mana</li>
 *   <li>{@code /manarepair [player]} - refills the mana pool</li>
 * </ul>
 */
public final class ManaCommand implements TabExecutor {

    private static final List<String> SUBS = List.of("add", "set", "info");
    private static final List<String> AMOUNTS = List.of("10", "25", "50", "100", "250");

    private final BeachBoxItem plugin;

    public ManaCommand(BeachBoxItem plugin) {
        this.plugin = plugin;
    }

    private record Target(UUID id, String name, Player online) {
    }

    // ================================================================================== execute

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] a) {
        if (cmd.getName().equalsIgnoreCase("manarepair")) repair(sender, a);
        else mana(sender, a);
        return true;
    }

    private void m(CommandSender s, String key, String... placeholders) {
        plugin.messages().send(s, key, placeholders);
    }

    private Target resolve(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) return new Target(online.getUniqueId(), online.getName(), online);
        for (OfflinePlayer op : Bukkit.getOfflinePlayers()) {
            if (op.getName() != null && op.getName().equalsIgnoreCase(name)) {
                return new Target(op.getUniqueId(), op.getName(), null);
            }
        }
        return null;
    }

    private static Double parse(String s) {
        try {
            double v = Double.parseDouble(s.replace(',', '.'));
            return Double.isFinite(v) && Math.abs(v) <= 1_000_000 ? v : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // ===================================================================================== /mana

    private void mana(CommandSender sender, String[] a) {
        if (!sender.hasPermission("beachboxitem.mana")) {
            m(sender, "no-permission");
            return;
        }
        if (a.length == 0) {
            m(sender, "mana.usage");
            return;
        }
        switch (a[0].toLowerCase(Locale.ROOT)) {
            case "add", "give" -> change(sender, a, false);
            case "set" -> change(sender, a, true);
            case "info", "get", "check" -> info(sender, a);
            default -> m(sender, "mana.usage");
        }
    }

    private void change(CommandSender sender, String[] a, boolean set) {
        if (a.length < 3) {
            m(sender, "mana.usage");
            return;
        }
        Target t = resolve(a[1]);
        if (t == null) {
            m(sender, "mana.player-not-found", "player", a[1]);
            return;
        }
        Double v = parse(a[2]);
        if (v == null) {
            m(sender, "not-a-number", "value", a[2]);
            return;
        }
        double newBonus = set ? v : plugin.mana().bonus(t.id()) + v;
        plugin.mana().setBonus(t.id(), newBonus);
        double capacity = plugin.mana().base() + newBonus;
        m(sender, set ? "mana.set" : "mana.add", "player", t.name(), "amount", Text.num(v), "bonus", Text.num(newBonus),
                "capacity", Text.num(capacity));
        Player online = t.online();
        if (online != null) {
            plugin.scheduler().entityLater(online, 1, () -> {
                if (online != sender) m(online, "mana.received", "amount", Text.num(v), "bonus", Text.num(newBonus));
                Stats stats = plugin.stats().refresh(online);
                plugin.skillManager().showMana(online, stats, null);
            });
        }
    }

    private void info(CommandSender sender, String[] a) {
        Target t;
        if (a.length >= 2) {
            t = resolve(a[1]);
        } else if (sender instanceof Player p) {
            t = new Target(p.getUniqueId(), p.getName(), p);
        } else {
            m(sender, "mana.usage");
            return;
        }
        if (t == null) {
            m(sender, "mana.player-not-found", "player", a[1]);
            return;
        }
        Player online = t.online();
        double bonus = plugin.mana().bonus(t.id());
        if (online == null) {
            m(sender, "mana.info-offline", "player", t.name(), "bonus", Text.num(bonus),
                    "capacity", Text.num(plugin.mana().base() + bonus));
            return;
        }
        plugin.scheduler().entityLater(online, 1, () -> {
            Stats stats = plugin.stats().refresh(online);
            m(sender, "mana.info", "player", online.getName(),
                    "current", Text.num(Math.floor(plugin.mana().get(online, stats))),
                    "max", Text.num(plugin.mana().max(online, stats)),
                    "bonus", Text.num(bonus));
        });
    }

    // ================================================================================ /manarepair

    private void repair(CommandSender sender, String[] a) {
        boolean self = a.length == 0;
        if (!sender.hasPermission(self ? "beachboxitem.manarepair" : "beachboxitem.manarepair.others")) {
            m(sender, "no-permission");
            return;
        }
        if (!plugin.mana().enabled()) {
            m(sender, "manarepair.disabled");
            return;
        }
        Player target;
        if (self) {
            if (!(sender instanceof Player p)) {
                m(sender, "player-only");
                return;
            }
            target = p;
        } else {
            target = Bukkit.getPlayerExact(a[0]);
            if (target == null) {
                m(sender, "manarepair.offline", "player", a[0]);
                return;
            }
        }
        Player t = target;
        plugin.scheduler().entityLater(t, 1, () -> {
            Stats stats = plugin.stats().refresh(t);
            plugin.mana().fill(t, stats);
            plugin.skillManager().showMana(t, stats, null);
            String max = Text.num(plugin.mana().max(t, stats));
            if (t == sender) {
                m(t, "manarepair.self", "max", max);
            } else {
                m(sender, "manarepair.other", "player", t.getName(), "max", max);
                m(t, "manarepair.target", "max", max);
            }
        });
    }

    // ============================================================================== tab complete

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] a) {
        List<String> out = new ArrayList<>();
        if (cmd.getName().equalsIgnoreCase("manarepair")) {
            if (a.length == 1 && sender.hasPermission("beachboxitem.manarepair.others")) players(out);
            return filter(out, a.length == 0 ? "" : a[a.length - 1]);
        }
        if (!sender.hasPermission("beachboxitem.mana")) return Collections.emptyList();
        if (a.length == 1) out.addAll(SUBS);
        else if (a.length == 2) players(out);
        else if (a.length == 3 && !a[0].equalsIgnoreCase("info")) out.addAll(AMOUNTS);
        return filter(out, a[a.length - 1]);
    }

    private static void players(List<String> out) {
        for (Player p : Bukkit.getOnlinePlayers()) out.add(p.getName());
    }

    private static List<String> filter(List<String> options, String typed) {
        String t = typed.toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        for (String s : options) if (s.toLowerCase(Locale.ROOT).startsWith(t)) out.add(s);
        return out;
    }
}
