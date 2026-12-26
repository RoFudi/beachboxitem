package com.beachbox.item.manager;

import com.beachbox.item.BeachBoxItem;
import com.beachbox.item.data.ItemData;
import com.beachbox.item.stat.StatAttributes;
import com.beachbox.item.stat.StatType;
import com.beachbox.item.stat.Stats;
import com.beachbox.item.util.Entities;
import com.beachbox.item.util.Registries;
import com.beachbox.item.util.Scheduler;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per player periodic task (every 10 ticks): applies attribute stats, held-item potion effects,
 * health / mana regeneration and shows the mana bar.
 */
public final class PlayerManager {

    private static final int PERIOD = 10;

    private final BeachBoxItem plugin;
    private final Map<UUID, Scheduler.Handle> tasks = new ConcurrentHashMap<>();
    private final Map<UUID, Map<StatType, Double>> applied = new ConcurrentHashMap<>();
    private final Map<UUID, Set<PotionEffectType>> ownEffects = new ConcurrentHashMap<>();
    private final Set<UUID> purged = ConcurrentHashMap.newKeySet();

    public PlayerManager(BeachBoxItem plugin) {
        this.plugin = plugin;
    }

    public void start(Player p) {
        stop(p);
        Scheduler.Handle h = plugin.scheduler().entityTimer(p, 1, PERIOD, handle -> {
            if (!p.isOnline()) {
                handle.cancel();
                return;
            }
            tick(p);
        });
        tasks.put(p.getUniqueId(), h);
    }

    public void stop(Player p) {
        Scheduler.Handle h = tasks.remove(p.getUniqueId());
        if (h != null) h.cancel();
        clearEffects(p);
        applied.remove(p.getUniqueId());
        purged.remove(p.getUniqueId());
        plugin.stats().invalidate(p.getUniqueId());
    }

    public void shutdown() {
        for (Player p : new ArrayList<>(plugin.getServer().getOnlinePlayers())) {
            try {
                stop(p);
                purgeAttributes(p);
            } catch (Throwable ignored) {
                // Folia: not on the owning thread during shutdown
            }
        }
        tasks.clear();
    }

    // -------------------------------------------------------------------------------------- tick

    private void tick(Player p) {
        if (p.isDead()) return;
        Stats stats = plugin.stats().refresh(p);
        applyHeld(p, stats);

        double regen = stats.get(StatType.HEALTH_REGENERATION);
        if (regen > 0 && p.getHealth() < Entities.maxHealth(p)) {
            Entities.heal(p, regen * (PERIOD / 20.0));
        }

        ManaManager mana = plugin.mana();
        if (mana.enabled()) {
            mana.regen(p, stats);
            if (plugin.getConfig().getBoolean("mana.show-actionbar", true)) {
                ItemStack hand = p.getInventory().getItemInMainHand();
                if (mana.get(p, stats) < mana.max(p, stats) - 0.01 && hand.getType() != org.bukkit.Material.AIR && hand.hasItemMeta() && !ItemData.read(hand).skills.isEmpty()) {
                    plugin.skillManager().showMana(p, stats, null);
                }
            }
        }
    }

    /** Applies attributes and held-item effects for the given stats. */
    private void applyHeld(Player p, Stats stats) {
        if (!StatManager.isPickaxe(p.getInventory().getItemInMainHand())) {
            stats.raw().remove(StatType.MINING_REACH);
        }
        applyAttributes(p, stats);
        applyEffects(p, stats);
    }

    /** Recomputes and applies everything right away (used after the held item changed). */
    public void refresh(Player p) {
        if (!p.isOnline() || p.isDead()) return;
        applyHeld(p, plugin.stats().refresh(p));
    }

    // ----------------------------------------------------------------------------- attributes

    private void applyAttributes(Player p, Stats stats) {
        UUID id = p.getUniqueId();
        if (purged.add(id)) purgeAttributes(p);
        Map<StatType, Double> last = applied.computeIfAbsent(id, k -> new EnumMap<>(StatType.class));

        for (Map.Entry<StatType, StatAttributes.Binding> en : StatAttributes.all().entrySet()) {
            StatType type = en.getKey();
            StatAttributes.Binding b = en.getValue();
            Attribute attr = b.attribute();
            if (attr == null) continue;

            double value = stats.get(type) * b.scale();
            Double prev = last.get(type);
            if (prev == null && value == 0) continue;
            if (prev != null && Math.abs(prev - value) < 1.0E-9) continue;

            AttributeInstance inst = p.getAttribute(attr);
            if (inst == null) continue;
            removeOurs(inst, b.modifierKey());
            if (value != 0) {
                inst.addModifier(new AttributeModifier(b.modifierKey(), value, b.operation(), EquipmentSlotGroup.ANY));
            }
            if (value == 0) last.remove(type);
            else last.put(type, value);
        }
    }

    private static void removeOurs(AttributeInstance inst, NamespacedKey key) {
        for (AttributeModifier m : new ArrayList<>(inst.getModifiers())) {
            if (key.equals(m.getKey())) inst.removeModifier(m);
        }
    }

    /** Removes every modifier created by this plugin (used on join and on disable). */
    private void purgeAttributes(Player p) {
        String ns = plugin.getName().toLowerCase(java.util.Locale.ROOT);
        for (Attribute a : Registry.ATTRIBUTE) {
            AttributeInstance inst = p.getAttribute(a);
            if (inst == null) continue;
            for (AttributeModifier m : new ArrayList<>(inst.getModifiers())) {
                NamespacedKey k = m.getKey();
                if (k != null && k.getNamespace().equals(ns) && k.getKey().startsWith("stat_")) inst.removeModifier(m);
            }
        }
    }

    // --------------------------------------------------------------------------------- effects

    private void applyEffects(Player p, Stats stats) {
        Map<PotionEffectType, Integer> wanted = new HashMap<>();
        collect(p, p.getInventory().getItemInMainHand(), wanted);
        collect(p, p.getInventory().getItemInOffHand(), wanted);

        PotionEffectType haste = Registries.effect("haste");
        if (haste != null && StatManager.isPickaxe(p.getInventory().getItemInMainHand())) {
            int level = (int) Math.min(4, Math.max(0, stats.get(StatType.MINING_HASTE)));
            if (level > 0) wanted.merge(haste, level, Math::max);
        }

        Set<PotionEffectType> own = ownEffects.computeIfAbsent(p.getUniqueId(), k -> new HashSet<>());

        for (Map.Entry<PotionEffectType, Integer> en : wanted.entrySet()) {
            PotionEffectType type = en.getKey();
            int amp = Math.max(0, en.getValue() - 1);
            int duration = isNightVision(type) ? 330 : 100;
            PotionEffect existing = p.getPotionEffect(type);
            if (existing != null && !own.contains(type)) {
                // somebody else's effect: only override when ours is stronger
                if (existing.getAmplifier() >= amp && existing.getDuration() > duration) continue;
            }
            if (existing == null || existing.getAmplifier() != amp || existing.getDuration() <= duration - 40) {
                p.addPotionEffect(new PotionEffect(type, duration, amp, true, false, true));
            }
            own.add(type);
        }

        for (PotionEffectType type : new ArrayList<>(own)) {
            if (wanted.containsKey(type)) continue;
            own.remove(type);
            PotionEffect existing = p.getPotionEffect(type);
            if (existing != null && existing.getDuration() <= (isNightVision(type) ? 330 : 100)) {
                p.removePotionEffect(type);
            }
        }
    }

    private static boolean isNightVision(PotionEffectType t) {
        return "night_vision".equals(Registries.effectKey(t));
    }

    private void collect(Player p, ItemStack item, Map<PotionEffectType, Integer> out) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return;
        ItemData data = ItemData.read(item);
        if (data.effects.isEmpty()) return;
        if (!plugin.stats().canUse(p, item)) return;
        for (Map.Entry<String, Integer> en : data.effects.entrySet()) {
            PotionEffectType type = Registries.effect(en.getKey());
            if (type == null) continue;
            out.merge(type, en.getValue(), Math::max);
        }
    }

    private void clearEffects(Player p) {
        Set<PotionEffectType> own = ownEffects.remove(p.getUniqueId());
        if (own == null) return;
        for (PotionEffectType t : own) {
            try {
                PotionEffect e = p.getPotionEffect(t);
                if (e != null && e.getDuration() <= 330) p.removePotionEffect(t);
            } catch (Throwable ignored) {
                // wrong thread during shutdown
            }
        }
    }
}
