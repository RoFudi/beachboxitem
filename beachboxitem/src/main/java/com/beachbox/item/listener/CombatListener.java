package com.beachbox.item.listener;

import com.beachbox.item.BeachBoxItem;
import com.beachbox.item.combat.DamageGuard;
import com.beachbox.item.data.ActionTrigger;
import com.beachbox.item.data.ItemData;
import com.beachbox.item.skill.SkillContext;
import com.beachbox.item.skill.UltimateSkills;
import com.beachbox.item.manager.StatManager;
import com.beachbox.item.skill.Fx;
import com.beachbox.item.stat.Element;
import com.beachbox.item.stat.StatType;
import com.beachbox.item.stat.Stats;
import com.beachbox.item.util.ActionBar;
import com.beachbox.item.util.Entities;
import com.beachbox.item.util.Mobs;
import com.beachbox.item.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Tameable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.concurrent.ThreadLocalRandom;

/** Applies every combat related stat (damage, crits, elements, defense, dodge, block, parry...). */
public final class CombatListener implements Listener {

    private final BeachBoxItem plugin;

    public CombatListener(BeachBoxItem plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof LivingEntity victim)) return;
        if (victim instanceof ArmorStand) return;

        DamageGuard.Mode mode = DamageGuard.mode();
        double dmg = e.getDamage();
        LivingEntity attacker = null;
        boolean projectile = false;
        boolean melee = false;

        if (e instanceof EntityDamageByEntityEvent ee) {
            Entity damager = ee.getDamager();
            if (damager instanceof Projectile pr && pr.getShooter() instanceof LivingEntity s) {
                attacker = s;
                projectile = true;
            } else if (damager instanceof LivingEntity le) {
                attacker = le;
                melee = true;
            }
        }

        StatManager sm = plugin.stats();
        Stats vs = sm.of(victim);
        double basePower = plugin.getConfig().getDouble("combat.base-crit-power", 150);

        // ---------------------------------------------------------------- attacker side
        if (attacker != null && mode != DamageGuard.Mode.INTERNAL) {
            Stats as = sm.of(attacker);
            if (plugin.getConfig().getBoolean("debug", false)) {
                plugin.getLogger().info("[debug] damage " + e.getCause() + " base=" + dmg + " attacker=" + attacker.getName()
                        + " melee=" + melee + " mode=" + mode + " stats=" + as.raw());
            }

            if (mode == DamageGuard.Mode.NONE) {
                if (attacker instanceof Player ap && melee) {
                    ItemStack main = ap.getInventory().getItemInMainHand();
                    if (!sm.canUse(ap, main)) {
                        e.setCancelled(true);
                        ActionBar.send(ap, plugin.messages().getSmall("bar.requires-level"));
                        return;
                    }
                    ItemStack off = ap.getInventory().getItemInOffHand();
                    if (as.has(StatType.TWO_HANDED) && off != null && !off.getType().isAir()) {
                        e.setCancelled(true);
                        ActionBar.send(ap, plugin.messages().getSmall("bar.two-handed"));
                        return;
                    }
                }
                // players get ATTACK_DAMAGE through the vanilla attack_damage attribute, mobs through this bonus
                if (melee && !(attacker instanceof Player)) dmg += as.get(StatType.ATTACK_DAMAGE);
                dmg *= (1 + as.pct(StatType.WEAPON_DAMAGE)) * (1 + as.pct(StatType.PHYSICAL_DAMAGE));
                if (projectile) dmg *= 1 + as.pct(StatType.PROJECTILE_DAMAGE);

                if (as.roll(StatType.CRITICAL_STRIKE_CHANCE)) {
                    dmg *= (basePower + as.get(StatType.CRITICAL_STRIKE_POWER)) / 100.0;
                    Fx.p(Entities.center(victim), "crit", 20, 0.3, 0.3, 0.3, 0.3);
                    Fx.sound(victim.getLocation(), "entity.player.attack.crit", 1f, 1f);
                }

                double pen = as.get(StatType.ARMOR_PENETRATION);
                if (pen > 0) {
                    double armor = Entities.attr(victim, "armor", 0);
                    dmg += dmg * Math.min(1, pen / 100.0) * Math.min(0.8, armor * 0.04);
                }
            }

            dmg *= 1 + (victim instanceof Player ? as.pct(StatType.PVP_DAMAGE) : as.pct(StatType.PVE_DAMAGE));
            if (Mobs.isUndead(victim)) dmg *= 1 + as.pct(StatType.UNDEAD_DAMAGE);
            if (Mobs.isBoss(victim)) dmg *= 1 + as.pct(StatType.BOSS_DAMAGE);

            if (mode == DamageGuard.Mode.NONE) {
                dmg += elementals(victim, as, vs);

                double steal = as.get(StatType.LIFESTEAL);
                if (steal > 0) Entities.heal(attacker, dmg * steal / 100.0);

                double radius = as.get(StatType.BLUNT_POWER);
                double rating = as.get(StatType.BLUNT_RATING);
                if (melee && radius > 0 && rating > 0) blunt(attacker, victim, dmg * rating / 100.0, radius);

                if (melee && attacker instanceof Player ap) {
                    ItemStack main = ap.getInventory().getItemInMainHand();
                    plugin.actions().run(ap, main, ActionTrigger.HIT_ENTITY);
                    if (plugin.getConfig().getBoolean("skills.enabled", true)) {
                        int rings = ItemData.skillLevel(main, UltimateSkills.TEN_RINGS);
                        if (rings > 0 && plugin.getConfig().getBoolean("skills.ten-rings.hit-animation", true)
                                && plugin.cooldowns().ready(ap, "tenrings_hit")) {
                            plugin.cooldowns().set(ap, "tenrings_hit", 0.2);
                            UltimateSkills.strike(new SkillContext(plugin, ap, rings, main, as), victim);
                        }
                    }
                }
            }
        }

        // ----------------------------------------------------------------- victim side
        String cause = e.getCause().name();
        boolean magic = mode == DamageGuard.Mode.SKILL || cause.equals("MAGIC") || cause.equals("DRAGON_BREATH") || cause.equals("SONIC_BOOM");

        if (attacker != null && victim instanceof Player vp && mode != DamageGuard.Mode.INTERNAL && !magic) {
            if (tryAvoid(e, vp, attacker, vs)) return;
            if (vs.get(StatType.BLOCK_RATING) > 0 && vs.roll(StatType.BLOCK_RATING)
                    && plugin.cooldowns().ready(vp, "block")) {
                double cdr = Math.min(0.9, vs.pct(StatType.BLOCK_COOLDOWN_REDUCTION));
                plugin.cooldowns().set(vp, "block", plugin.getConfig().getDouble("combat.block-cooldown", 3) * (1 - cdr));
                double power = plugin.getConfig().getDouble("combat.block-base-power", 25) + vs.get(StatType.BLOCK_POWER);
                dmg *= Math.max(0, 1 - Math.min(100, power) / 100.0);
                Fx.sound(vp.getLocation(), "item.shield.block", 1f, 1f);
                Fx.p(vp.getLocation().add(0, 1, 0), "crit", 10, 0.3, 0.3, 0.3, 0.1);
                ActionBar.send(vp, plugin.messages().getSmall("bar.blocked"));
            }
        }

        double reduction = vs.get(StatType.DAMAGE_REDUCTION);
        if (magic) reduction += vs.get(StatType.MAGIC_DAMAGE_REDUCTION);
        else if (attacker != null) reduction += vs.get(StatType.PHYSICAL_DAMAGE_REDUCTION);
        if (projectile || cause.equals("PROJECTILE")) reduction += vs.get(StatType.PROJECTILE_DAMAGE_REDUCTION);
        switch (cause) {
            case "FALL" -> reduction += vs.get(StatType.FALL_DAMAGE_REDUCTION);
            case "FIRE", "FIRE_TICK", "LAVA", "HOT_FLOOR", "CAMPFIRE" -> reduction += vs.get(StatType.FIRE_DAMAGE_REDUCTION);
            case "BLOCK_EXPLOSION", "ENTITY_EXPLOSION" -> reduction += vs.get(StatType.EXPLOSION_DAMAGE_REDUCTION);
            default -> {
            }
        }
        if (victim instanceof Player && attacker != null) {
            reduction += attacker instanceof Player ? vs.get(StatType.PVP_DAMAGE_REDUCTION) : vs.get(StatType.PVE_DAMAGE_REDUCTION);
        }
        double cap = plugin.getConfig().getDouble("combat.max-damage-reduction", 90);
        if (reduction != 0) dmg *= 1 - Math.max(-100, Math.min(cap, reduction)) / 100.0;

        double flat = vs.get(StatType.DEFENSE);
        if (flat > 0 && (attacker != null || cause.endsWith("EXPLOSION") || magic)) {
            dmg = Math.max(dmg * 0.05, dmg - flat);
        }

        double reflect = vs.get(StatType.DAMAGE_REFLECTION);
        if (reflect > 0 && attacker != null && mode != DamageGuard.Mode.INTERNAL && attacker != victim) {
            LivingEntity target = attacker;
            double amount = dmg * reflect / 100.0;
            if (amount > 0.1) {
                DamageGuard.run(DamageGuard.Mode.INTERNAL, () -> target.damage(amount, victim));
                Fx.p(Entities.center(target), "damage_indicator", 4, 0.3, 0.3, 0.3, 0.1);
            }
        }

        e.setDamage(Math.max(0, dmg));
    }

    /** Dodge and parry. Returns true when the attack was avoided entirely. */
    private boolean tryAvoid(EntityDamageEvent e, Player vp, LivingEntity attacker, Stats vs) {
        if (vs.get(StatType.DODGE_RATING) > 0 && vs.roll(StatType.DODGE_RATING) && plugin.cooldowns().ready(vp, "dodge")) {
            double cdr = Math.min(0.9, vs.pct(StatType.DODGE_COOLDOWN_REDUCTION));
            plugin.cooldowns().set(vp, "dodge", plugin.getConfig().getDouble("combat.dodge-cooldown", 5) * (1 - cdr));
            e.setCancelled(true);
            Vector away = vp.getLocation().toVector().subtract(attacker.getLocation().toVector()).setY(0);
            if (away.lengthSquared() > 0.01) {
                Vector side = new Vector(-away.getZ(), 0, away.getX()).normalize().multiply(ThreadLocalRandom.current().nextBoolean() ? 0.6 : -0.6);
                vp.setVelocity(side.setY(0.15));
            }
            Fx.p(vp.getLocation().add(0, 1, 0), "cloud", 20, 0.3, 0.5, 0.3, 0.05);
            Fx.sound(vp.getLocation(), "entity.bat.takeoff", 1f, 1.5f);
            ActionBar.send(vp, plugin.messages().getSmall("bar.dodge"));
            return true;
        }
        if (vs.get(StatType.PARRY_RATING) > 0 && vs.roll(StatType.PARRY_RATING) && plugin.cooldowns().ready(vp, "parry")) {
            double cdr = Math.min(0.9, vs.pct(StatType.PARRY_COOLDOWN_REDUCTION));
            plugin.cooldowns().set(vp, "parry", plugin.getConfig().getDouble("combat.parry-cooldown", 6) * (1 - cdr));
            e.setCancelled(true);
            Vector push = attacker.getLocation().toVector().subtract(vp.getLocation().toVector()).setY(0);
            if (push.lengthSquared() > 0.01) attacker.setVelocity(push.normalize().multiply(0.9).setY(0.3));
            Fx.p(vp.getLocation().add(0, 1.2, 0), "sweep_attack", 3, 0.4, 0.1, 0.4, 0);
            Fx.p(vp.getLocation().add(0, 1.2, 0), "crit", 15, 0.4, 0.3, 0.4, 0.2);
            Fx.sound(vp.getLocation(), "item.shield.block", 1.2f, 1.6f);
            Fx.sound(vp.getLocation(), "entity.player.attack.sweep", 1f, 1.4f);
            ActionBar.send(vp, plugin.messages().getSmall("bar.parry"));
            return true;
        }
        return false;
    }

    // ------------------------------------------------------------------------------------ elements

    private double elementals(LivingEntity victim, Stats as, Stats vs) {
        double total = 0;
        for (Element el : Element.values()) {
            double v = as.get(el.damage);
            if (v <= 0) continue;
            double d = v * (1 - Math.min(0.9, vs.get(el.defense) / 100.0));
            if (el == Element.LIGHT && Mobs.isUndead(victim)) d *= 1.5;
            total += Math.max(0, d);
            applyElement(el, victim);
        }
        return total;
    }

    private void applyElement(Element el, LivingEntity v) {
        var c = Entities.center(v);
        ThreadLocalRandom r = ThreadLocalRandom.current();
        switch (el) {
            case FIRE -> {
                v.setFireTicks(Math.max(v.getFireTicks(), 60));
                Fx.p(c, "flame", 10, 0.3, 0.4, 0.3, 0.02);
            }
            case ICE -> {
                Entities.effect(v, "slowness", 60, 1);
                v.setFreezeTicks(Math.max(v.getFreezeTicks(), 80));
                Fx.p(c, "snowflake", 12, 0.3, 0.4, 0.3, 0.02);
            }
            case THUNDER -> {
                Fx.p(c, "electric_spark", 15, 0.3, 0.4, 0.3, 0.2);
                if (r.nextInt(5) == 0) v.getWorld().strikeLightningEffect(v.getLocation());
            }
            case WIND -> {
                v.setVelocity(v.getVelocity().add(new Vector(0, 0.45, 0)));
                Fx.p(c, "cloud", 10, 0.3, 0.3, 0.3, 0.05);
            }
            case EARTH -> {
                Entities.effect(v, "slowness", 40, 2);
                Fx.blockParticle(c, Material.DIRT, 15, 0.3);
            }
            case WATER -> {
                v.setFireTicks(0);
                Fx.p(c, "splash", 20, 0.3, 0.4, 0.3, 0.1);
            }
            case LIGHT -> {
                Entities.effect(v, "glowing", 80, 0);
                Fx.p(c, "end_rod", 10, 0.3, 0.4, 0.3, 0.05);
            }
            case DARK -> {
                Entities.effect(v, "blindness", 40, 0);
                Fx.p(c, "squid_ink", 10, 0.3, 0.4, 0.3, 0.03);
            }
            case POISON -> {
                Entities.effect(v, "poison", 80, 0);
                Fx.dust(c, 0x57D938, 1.2f, 12, 0.3);
            }
        }
    }

    private void blunt(LivingEntity attacker, LivingEntity victim, double amount, double radius) {
        if (amount <= 0.1) return;
        Fx.ring(victim.getLocation().add(0, 0.2, 0), Math.min(radius, 6), 24, l -> Fx.p(l, "poof", 1, 0.05, 0.01));
        for (Entity n : victim.getNearbyEntities(radius, radius, radius)) {
            if (!(n instanceof LivingEntity le) || n == attacker || n == victim || n instanceof ArmorStand) continue;
            if (n instanceof Tameable t && attacker.getUniqueId().equals(t.getOwnerUniqueId())) continue;
            DamageGuard.run(DamageGuard.Mode.INTERNAL, () -> le.damage(amount, attacker));
        }
    }

    // ------------------------------------------------------------------------------------ kills

    @EventHandler(ignoreCancelled = true)
    public void onKill(EntityDeathEvent e) {
        LivingEntity dead = e.getEntity();
        Player killer = dead.getKiller();
        if (killer == null || dead instanceof Player) return;
        Stats s = plugin.stats().of(killer);
        double heal = s.get(StatType.HEAL_ON_KILL);
        if (heal > 0) {
            Entities.heal(killer, heal);
            Fx.p(killer.getLocation().add(0, 1.2, 0), "heart", 3, 0.3, 0.3, 0.3, 0);
        }
    }
}
