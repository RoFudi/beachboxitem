package com.beachbox.item.manager;

import com.beachbox.item.BeachBoxItem;
import com.beachbox.item.data.ActionTrigger;
import com.beachbox.item.data.ItemData;
import com.beachbox.item.skill.Fx;
import com.beachbox.item.util.ActionBar;
import com.beachbox.item.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.logging.Level;

/** Executes the commands stored on items (/bi action ...). */
public final class ActionManager {

    private final BeachBoxItem plugin;

    public ActionManager(BeachBoxItem plugin) {
        this.plugin = plugin;
    }

    /** Click handling: sneaking variants take priority when they have commands. */
    public void runClick(Player p, ItemStack item, boolean right, boolean sneaking) {
        ItemData d = ItemData.read(item);
        if (d.actions.isEmpty()) return;
        ActionTrigger shift = right ? ActionTrigger.SHIFT_RIGHT_CLICK : ActionTrigger.SHIFT_LEFT_CLICK;
        ActionTrigger plain = right ? ActionTrigger.RIGHT_CLICK : ActionTrigger.LEFT_CLICK;
        if (sneaking && d.actions.containsKey(shift)) run(p, item, d, shift);
        else if (d.actions.containsKey(plain)) run(p, item, d, plain);
    }

    public void run(Player p, ItemStack item, ActionTrigger trigger) {
        run(p, item, ItemData.read(item), trigger);
    }

    private void run(Player p, ItemStack item, ItemData d, ActionTrigger trigger) {
        List<String> cmds = d.actions.get(trigger);
        if (cmds == null || cmds.isEmpty()) return;
        if (!p.hasPermission("beachboxitem.action.use")) return;
        if (!plugin.stats().canUse(p, item)) return;

        if (d.actionCooldown > 0) {
            String key = "action:" + trigger.name() + ":" + item.getType().name();
            double rem = plugin.cooldowns().remaining(p, key);
            if (rem > 0) {
                ActionBar.send(p, plugin.messages().getSmall("action.on-cooldown", "seconds", Text.num(Math.round(rem * 10) / 10.0)));
                return;
            }
            plugin.cooldowns().set(p, key, d.actionCooldown);
        }
        for (String raw : cmds) execute(p, raw);
    }

    private void execute(Player p, String raw) {
        String c = raw.trim();
        String mode = "player";
        String lower = c.toLowerCase();
        if (lower.startsWith("[console]")) {
            mode = "console";
            c = c.substring(9);
        } else if (lower.startsWith("[player]")) {
            c = c.substring(8);
        } else if (lower.startsWith("[op]")) {
            mode = "op";
            c = c.substring(4);
        } else if (lower.startsWith("[message]")) {
            mode = "message";
            c = c.substring(9);
        } else if (lower.startsWith("[sound]")) {
            mode = "sound";
            c = c.substring(7);
        }
        Location l = p.getLocation();
        c = c.trim()
                .replace("%player%", p.getName())
                .replace("%uuid%", p.getUniqueId().toString())
                .replace("%world%", p.getWorld().getName())
                .replace("%x%", String.valueOf(l.getBlockX()))
                .replace("%y%", String.valueOf(l.getBlockY()))
                .replace("%z%", String.valueOf(l.getBlockZ()));
        if (c.startsWith("/")) c = c.substring(1);
        if (c.isEmpty()) return;
        String cmd = c;

        try {
            switch (mode) {
                case "console" -> plugin.scheduler().global(() -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd));
                case "message" -> p.sendMessage(Text.color(cmd));
                case "sound" -> {
                    String[] parts = cmd.split("\\s+");
                    float vol = parts.length > 1 ? parseFloat(parts[1], 1f) : 1f;
                    float pitch = parts.length > 2 ? parseFloat(parts[2], 1f) : 1f;
                    Fx.sound(p.getLocation(), parts[0], vol, pitch);
                }
                case "op" -> {
                    boolean was = p.isOp();
                    try {
                        if (!was) p.setOp(true);
                        p.performCommand(cmd);
                    } finally {
                        if (!was) p.setOp(false);
                    }
                }
                default -> p.performCommand(cmd);
            }
        } catch (Throwable t) {
            plugin.getLogger().log(Level.WARNING, "Action failed: " + raw + " -> " + t);
        }
    }

    private static float parseFloat(String s, float def) {
        try {
            return Float.parseFloat(s);
        } catch (NumberFormatException e) {
            return def;
        }
    }
}
