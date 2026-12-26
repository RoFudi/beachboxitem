package com.beachbox.item;

import com.beachbox.item.command.BICommand;
import com.beachbox.item.command.ManaCommand;
import com.beachbox.item.data.ItemData;
import com.beachbox.item.gui.MenuListener;
import com.beachbox.item.gui.MenuManager;
import com.beachbox.item.listener.CombatListener;
import com.beachbox.item.listener.InteractListener;
import com.beachbox.item.listener.UtilityListener;
import com.beachbox.item.manager.ActionManager;
import com.beachbox.item.manager.CooldownManager;
import com.beachbox.item.manager.ManaManager;
import com.beachbox.item.manager.PlayerManager;
import com.beachbox.item.manager.SkillManager;
import com.beachbox.item.manager.StatManager;
import com.beachbox.item.skill.Fx;
import com.beachbox.item.skill.SkillRegistry;
import com.beachbox.item.stat.StatAttributes;
import com.beachbox.item.stat.StatType;
import com.beachbox.item.util.Messages;
import com.beachbox.item.util.Scheduler;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * BeachBoxItem - custom item stats, enchantments, effects, actions and 30 animated skills.
 * Works on Bukkit, Spigot, Paper, Purpur and Folia (1.21.6 - 26.x).
 */
public final class BeachBoxItem extends JavaPlugin {

    private static BeachBoxItem instance;

    private Messages messages;
    private Scheduler scheduler;
    private StatManager stats;
    private ManaManager mana;
    private CooldownManager cooldowns;
    private SkillRegistry skills;
    private SkillManager skillManager;
    private ActionManager actions;
    private PlayerManager players;
    private MenuManager menus;

    public static BeachBoxItem inst() {
        return instance;
    }

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        ItemData.init(this);
        StatAttributes.init(this);
        messages = new Messages(this);
        scheduler = Scheduler.create(this);
        Fx.init(this);

        stats = new StatManager();
        mana = new ManaManager(this);
        cooldowns = new CooldownManager();
        skills = new SkillRegistry();
        skillManager = new SkillManager(this);
        actions = new ActionManager(this);
        players = new PlayerManager(this);
        menus = new MenuManager(this);

        Bukkit.getPluginManager().registerEvents(new CombatListener(this), this);
        Bukkit.getPluginManager().registerEvents(new InteractListener(this), this);
        Bukkit.getPluginManager().registerEvents(new UtilityListener(this), this);
        Bukkit.getPluginManager().registerEvents(new MenuListener(), this);

        PluginCommand cmd = getCommand("bi");
        if (cmd != null) {
            BICommand handler = new BICommand(this);
            cmd.setExecutor(handler);
            cmd.setTabCompleter(handler);
        }

        ManaCommand manaCommand = new ManaCommand(this);
        for (String name : new String[]{"mana", "manarepair"}) {
            PluginCommand pc = getCommand(name);
            if (pc != null) {
                pc.setExecutor(manaCommand);
                pc.setTabCompleter(manaCommand);
            }
        }

        for (Player p : Bukkit.getOnlinePlayers()) players.start(p);

        warnIfUnsupported();
        getLogger().info("BeachBoxItem enabled - " + StatType.values().length + " stats, " + skills.size() + " skills"
                + (scheduler.isFolia() ? " (Folia mode)" : "") + ".");
    }

    @Override
    public void onDisable() {
        if (players != null) players.shutdown();
        if (mana != null) mana.save();
        com.beachbox.item.skill.ChaosSkills.restoreAll();
        Fx.cleanup();
        if (scheduler != null) scheduler.cancelAll();
        instance = null;
    }

    private void warnIfUnsupported() {
        String v = Bukkit.getBukkitVersion();
        try {
            String[] parts = v.split("-")[0].split("\\.");
            int major = Integer.parseInt(parts[0]);
            int minor = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;
            if (major == 1 && minor < 21) {
                getLogger().warning("This plugin targets Minecraft 1.21.6+ (running " + v + "). Some features may not work.");
            }
        } catch (Exception ignored) {
            // unknown version format, assume a newer release
        }
    }

    // ------------------------------------------------------------------------------- accessors

    public Messages messages() {
        return messages;
    }

    public Scheduler scheduler() {
        return scheduler;
    }

    public StatManager stats() {
        return stats;
    }

    public ManaManager mana() {
        return mana;
    }

    public CooldownManager cooldowns() {
        return cooldowns;
    }

    public SkillRegistry skills() {
        return skills;
    }

    public SkillManager skillManager() {
        return skillManager;
    }

    public ActionManager actions() {
        return actions;
    }

    public PlayerManager players() {
        return players;
    }

    public MenuManager menus() {
        return menus;
    }

    // --------------------------------------------------------------------------------- messages

    /** Coloured prefix from language.yml. */
    public String prefix() {
        return messages == null ? "" : messages.get("prefix");
    }

    public void info(CommandSender to, String message) {
        to.sendMessage(prefix() + com.beachbox.item.util.Text.color(message));
    }

    public void ok(CommandSender to, String message) {
        to.sendMessage(prefix() + com.beachbox.item.util.Text.color(message));
    }

    public void err(CommandSender to, String message) {
        to.sendMessage(prefix() + com.beachbox.item.util.Text.color(message));
    }
}
