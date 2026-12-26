package com.beachbox.item.util;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.function.Consumer;
import java.util.logging.Level;

/**
 * Scheduler abstraction that works on Bukkit, Spigot, Paper and Folia.
 * On Folia the region / entity schedulers are used, everywhere else the classic BukkitScheduler.
 */
public abstract class Scheduler {

    /** Cancellable task handle. */
    public interface Handle {
        void cancel();
    }

    protected static final Handle NOOP = () -> {
    };

    protected final Plugin plugin;
    private int errors = 0;

    protected Scheduler(Plugin plugin) {
        this.plugin = plugin;
    }

    public static Scheduler create(Plugin plugin) {
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            return new FoliaScheduler(plugin);
        } catch (Throwable ignored) {
            return new ClassicScheduler(plugin);
        }
    }

    public abstract boolean isFolia();

    /** Runs once after {@code delay} ticks on the thread that owns the entity. */
    public abstract Handle entityLater(Entity entity, long delay, Runnable task);

    /** Repeating task bound to an entity. The handle passed to the body cancels the task. */
    public abstract Handle entityTimer(Entity entity, long delay, long period, Consumer<Handle> body);

    /** Runs once after {@code delay} ticks on the thread that owns the location. */
    public abstract Handle locationLater(Location location, long delay, Runnable task);

    /** Runs on the global (main) thread as soon as possible. */
    public abstract void global(Runnable task);

    /** Teleports an entity (async on Folia). */
    public abstract void teleport(Entity entity, Location to);

    public abstract void cancelAll();

    protected Runnable safe(Runnable r) {
        return () -> {
            try {
                r.run();
            } catch (Throwable t) {
                report(t);
            }
        };
    }

    protected void report(Throwable t) {
        if (errors++ < 15) {
            plugin.getLogger().log(Level.WARNING, "Scheduled task failed: " + t, t);
        }
    }

    // ---------------------------------------------------------------------------------------------

    private static final class ClassicScheduler extends Scheduler {
        ClassicScheduler(Plugin plugin) {
            super(plugin);
        }

        @Override
        public boolean isFolia() {
            return false;
        }

        @Override
        public Handle entityLater(Entity entity, long delay, Runnable task) {
            return Bukkit.getScheduler().runTaskLater(plugin, safe(task), Math.max(1, delay))::cancel;
        }

        @Override
        public Handle entityTimer(Entity entity, long delay, long period, Consumer<Handle> body) {
            Handle[] self = new Handle[1];
            BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
                try {
                    body.accept(self[0]);
                } catch (Throwable t) {
                    report(t);
                }
            }, Math.max(1, delay), Math.max(1, period));
            self[0] = task::cancel;
            return self[0];
        }

        @Override
        public Handle locationLater(Location location, long delay, Runnable task) {
            return Bukkit.getScheduler().runTaskLater(plugin, safe(task), Math.max(1, delay))::cancel;
        }

        @Override
        public void global(Runnable task) {
            if (Bukkit.isPrimaryThread()) safe(task).run();
            else Bukkit.getScheduler().runTask(plugin, safe(task));
        }

        @Override
        public void teleport(Entity entity, Location to) {
            entity.teleport(to);
        }

        @Override
        public void cancelAll() {
            Bukkit.getScheduler().cancelTasks(plugin);
        }
    }
}
