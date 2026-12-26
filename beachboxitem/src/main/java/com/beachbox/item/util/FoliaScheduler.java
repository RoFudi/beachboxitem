package com.beachbox.item.util;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;

import java.util.function.Consumer;

/** Folia implementation. This class is only ever loaded when Folia is detected. */
final class FoliaScheduler extends Scheduler {

    FoliaScheduler(Plugin plugin) {
        super(plugin);
    }

    @Override
    public boolean isFolia() {
        return true;
    }

    @Override
    public Handle entityLater(Entity entity, long delay, Runnable task) {
        ScheduledTask t = entity.getScheduler().runDelayed(plugin, st -> safe(task).run(), null, Math.max(1, delay));
        return t == null ? NOOP : t::cancel;
    }

    @Override
    public Handle entityTimer(Entity entity, long delay, long period, Consumer<Handle> body) {
        ScheduledTask t = entity.getScheduler().runAtFixedRate(plugin, st -> {
            try {
                body.accept(st::cancel);
            } catch (Throwable ex) {
                report(ex);
            }
        }, null, Math.max(1, delay), Math.max(1, period));
        return t == null ? NOOP : t::cancel;
    }

    @Override
    public Handle locationLater(Location location, long delay, Runnable task) {
        ScheduledTask t = Bukkit.getRegionScheduler().runDelayed(plugin, location, st -> safe(task).run(), Math.max(1, delay));
        return t == null ? NOOP : t::cancel;
    }

    @Override
    public void global(Runnable task) {
        Bukkit.getGlobalRegionScheduler().run(plugin, st -> safe(task).run());
    }

    @Override
    public void teleport(Entity entity, Location to) {
        entity.teleportAsync(to);
    }

    @Override
    public void cancelAll() {
        try {
            Bukkit.getGlobalRegionScheduler().cancelTasks(plugin);
            Bukkit.getAsyncScheduler().cancelTasks(plugin);
        } catch (Throwable ignored) {
            // shutting down
        }
    }
}
