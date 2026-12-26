package com.beachbox.item.skill;

import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import static com.beachbox.item.skill.Fx.*;

/** Weapon based and projectile skills. */
final class CombatSkills {

    private CombatSkills() {
    }

    static void register(SkillRegistry r) {
        r.add("whirlwind", "Whirlwind", Material.IRON_SWORD, 10, 20, "Spin with spectral copies of your weapon, shredding nearby foes.", CombatSkills::whirlwind);
        r.add("spectral_blades", "Spectral Blades", Material.DIAMOND_SWORD, 12, 30, "Summons floating blades that seek out your enemies.", CombatSkills::spectralBlades);
        r.add("sonic_boom", "Sonic Boom", Material.SCULK_SHRIEKER, 11, 28, "Unleashes a piercing shockwave beam.", CombatSkills::sonicBoom);
        r.add("soul_drain", "Soul Drain", Material.SOUL_LANTERN, 14, 25, "Siphons the life force out of a target to heal you.", CombatSkills::soulDrain);
        r.add("arcane_missiles", "Arcane Missiles", Material.AMETHYST_SHARD, 8, 22, "Fires a volley of homing arcane shards.", CombatSkills::arcaneMissiles);
        r.add("chain_bind", "Chain Bind", Material.IRON_BARS, 15, 25, "Wraps nearby enemies in heavy chains, crippling them.", CombatSkills::chainBind);
        r.add("dragon_breath", "Dragon Breath", Material.DRAGON_HEAD, 16, 35, "Exhales a cone of lingering dragon breath.", CombatSkills::dragonBreath);
        r.add("wind_slash", "Wind Slash", Material.GOLDEN_SWORD, 7, 15, "Sends a piercing crescent of wind forward.", CombatSkills::windSlash);
    }

    private static ItemStack weaponLook(ItemStack held, Material fallback, boolean swordsOnly) {
        if (held == null || held.getType().isAir()) return new ItemStack(fallback);
        if (swordsOnly && !held.getType().name().toLowerCase(Locale.ROOT).endsWith("_sword")) return new ItemStack(fallback);
        ItemStack s = held.clone();
        s.setAmount(1);
        return s;
    }

    // =============================================================================== whirlwind

    private static void whirlwind(SkillContext c) {
        ItemStack look = weaponLook(c.item, Material.IRON_SWORD, false);
        int dur = 34;
        double radius = c.scale(3.6, 0.15);
        double dmg = c.scale(4, 1.1);
        Location start = c.loc().add(0, 1, 0);
        ItemDisplay[] blades = new ItemDisplay[3];
        for (int k = 0; k < blades.length; k++) {
            blades[k] = item(start, look, itemTf(v3(1.8f, 1.8f, 1.8f), new Quaternionf(), v3(0, 0, 0)), dur + 8);
            glow(blades[k], 0xBFE9FF);
        }
        sound(start, "entity.player.attack.sweep", 1.2f, 0.7f);
        sound(start, "item.trident.riptide_1", 1f, 1.2f);
        sound(start, "entity.breeze.wind_burst", 0.7f, 1.4f);
        waveRing(c.loc(), Material.LIGHT_BLUE_STAINED_GLASS, 0.5, radius * 0.9, 8, 0.2f, 0.1f);
        c.loop(1, dur, t -> {
            Location base = c.loc().add(0, 1.0, 0);
            double ang = t * 0.62;
            for (int k = 0; k < blades.length; k++) {
                double a = ang + k * Math.PI * 2 / 3;
                double rr = radius * 0.78;
                Location l = base.clone().add(Math.cos(a) * rr, Math.sin(t * 0.3 + k) * 0.12, Math.sin(a) * rr);
                move(blades[k], l);
                applyItem(blades[k], 1, v3(1.8f, 1.8f, 1.8f), euler(Math.PI / 2, -a, 0), v3(0, 0, 0));
                Vector tangent = new Vector(Math.sin(a), 0, -Math.cos(a));
                trail(l.clone().subtract(tangent.clone().multiply(0.5)), Material.WHITE_STAINED_GLASS, 0.5f, 6);
                trail(l.clone().subtract(tangent.clone().multiply(1.0)), Material.LIGHT_BLUE_STAINED_GLASS, 0.35f, 7);
                p(l, "sweep_attack", 1, 0, 0);
                if (t % 3 == 0) p(l, "crit", 2, 0.15, 0.1);
            }
            if (t % 6 == 0) waveRing(c.loc().add(0, 0.8, 0), Material.WHITE_STAINED_GLASS, radius * 0.3, radius, 6, 0.12f, 0.08f);
            if (t % 5 == 0) {
                sound(base, "entity.player.attack.sweep", 0.8f, 1.0f + (t % 10) / 20f);
                for (LivingEntity e : c.enemies(base, radius)) {
                    c.hit(e, dmg);
                    c.pushAway(e, base, 0.7, 0.25);
                    flash(SkillContext.center(e), Material.WHITE_CONCRETE, 1.2f, 5);
                }
            }
            return true;
        });
    }

    // ========================================================================= spectral blades

    private static void spectralBlades(SkillContext c) {
        int n = c.count(4, 0.5, 10);
        double dmg = c.scale(5, 1.2);
        ItemStack look = weaponLook(c.item, Material.DIAMOND_SWORD, true);
        Location eye = c.eye();
        Vector flat = c.flatDir();
        ItemDisplay[] blades = new ItemDisplay[n];
        Location[] pos = new Location[n];
        boolean[] launched = new boolean[n];
        sound(c.loc(), "block.amethyst_block.resonate", 1.2f, 0.8f);
        sound(c.loc(), "item.trident.return", 1f, 1.4f);
        sound(c.loc(), "block.beacon.power_select", 0.8f, 1.6f);
        waveRing(c.loc(), Material.CYAN_STAINED_GLASS, 2.2, 2.2, 14, 0.12f, 0.08f);
        waveRing(c.loc(), Material.LIGHT_BLUE_STAINED_GLASS, 0.3, 2.6, 8, 0.18f, 0.1f);
        for (int i = 0; i < n; i++) {
            double ang = n == 1 ? 0 : -Math.PI * 0.45 + Math.PI * 0.9 * i / (n - 1);
            Vector side = rotateY(flat, ang);
            pos[i] = eye.clone().add(side.multiply(1.8)).add(0, 0.35 + 0.2 * Math.sin(i * 1.3), 0);
            blades[i] = item(pos[i], look, itemTf(v3(1.7f, 1.7f, 1.7f), tip(flat), v3(0, 0, 0)), 80);
            glow(blades[i], 0x66E0FF);
            flash(pos[i], Material.CYAN_STAINED_GLASS, 0.9f, 6);
            p(pos[i], "end_rod", 8, 0.2, 0.03);
        }
        c.loop(2, 6, i -> {
            for (int k = 0; k < n; k++) {
                if (launched[k]) continue;
                double bob = Math.sin(i * 0.9 + k) * 0.12;
                applyItem(blades[k], 2, v3(1.7f, 1.7f, 1.7f), tip(flat).rotateZ(f(Math.sin(i + k) * 0.08)), v3(0, bob, 0));
                p(pos[k], "end_rod", 1, 0.1, 0.0);
            }
            return true;
        });
        for (int i = 0; i < n; i++) {
            int idx = i;
            c.later(12 + i * 2L, () -> {
                launched[idx] = true;
                launchBlade(c, blades[idx], pos[idx].clone(), dmg);
            });
        }
    }

    private static void launchBlade(SkillContext c, ItemDisplay blade, Location pos, double dmg) {
        LivingEntity tgt = c.targetOrNearest(30, 14);
        Vector d = tgt != null ? SkillContext.center(tgt).toVector().subtract(pos.toVector()) : c.dir();
        if (d.lengthSquared() < 1.0E-4) d = c.dir();
        Vector dir = d.normalize();
        sound(pos, "item.trident.throw", 1f, 1.4f);
        flash(pos, Material.WHITE_STAINED_GLASS, 1.0f, 5);
        c.loop(1, 30, t -> {
            if (tgt != null && tgt.isValid() && !tgt.isDead()) {
                Vector want = SkillContext.center(tgt).toVector().subtract(pos.toVector()).normalize();
                dir.multiply(0.6).add(want.multiply(0.4)).normalize();
            }
            pos.add(dir.clone().multiply(1.5));
            move(blade, pos);
            applyItem(blade, 1, v3(1.7f, 1.7f, 1.7f), tip(dir), v3(0, 0, 0));
            trail(pos.clone().subtract(dir.clone().multiply(0.6)), Material.CYAN_STAINED_GLASS, 0.5f, 8);
            trail(pos.clone().subtract(dir.clone().multiply(1.3)), Material.LIGHT_BLUE_STAINED_GLASS, 0.32f, 8);
            dust2(pos, 0x66E0FF, 0x3355FF, 1.2f, 4, 0.1);
            p(pos, "end_rod", 1, 0.03, 0.0);
            if (!pos.getBlock().isPassable()) {
                p(pos, "enchanted_hit", 10, 0.2, 0.2);
                flash(pos, Material.CYAN_STAINED_GLASS, 1.2f, 6);
                kill(blade);
                return false;
            }
            List<LivingEntity> hits = c.enemies(pos, 1.5);
            if (!hits.isEmpty()) {
                LivingEntity e = hits.get(0);
                c.hit(e, dmg);
                Location ec = SkillContext.center(e);
                flash(ec, Material.WHITE_CONCRETE, 1.7f, 6);
                rays(ec, Material.CYAN_STAINED_GLASS, 8, 1.8, 0.07f, 8);
                waveRing(e.getLocation(), Material.CYAN_STAINED_GLASS, 0.2, 1.7, 5, 0.12f, 0.08f);
                p(ec, "sweep_attack", 2, 0.3, 0);
                p(ec, "enchanted_hit", 15, 0.3, 0.2);
                sound(e.getLocation(), "entity.player.attack.sweep", 1f, 1.5f);
                sound(e.getLocation(), "block.amethyst_block.break", 1f, 1.3f);
                kill(blade);
                return false;
            }
            return true;
        });
    }

    // ================================================================================ sonic boom

    private static void sonicBoom(SkillContext c) {
        double range = c.scale(18, 0.5);
        double dmg = c.scale(10, 2.2);
        sound(c.loc(), "entity.warden.sonic_charge", 1.2f, 1f);
        Location mouth0 = c.eye().add(c.dir().multiply(1.1)).add(0, -0.3, 0);
        ringFacing(mouth0, c.dir(), Material.CYAN_STAINED_GLASS, 2.0, 0.25, 8, 0.1f, 0.06f, 20);
        ringFacing(mouth0, c.dir(), Material.LIGHT_BLUE_STAINED_GLASS, 1.4, 0.2, 8, 0.07f, 0.05f, 16);
        p(mouth0, "sculk_soul", 12, 0.3, 0.02);
        c.later(8, () -> {
            Location s = c.eye().add(0, -0.3, 0);
            Vector d = c.dir();
            RayTraceResult blk = c.world().rayTraceBlocks(s, d, range, FluidCollisionMode.NEVER, true);
            double len = blk == null ? range : s.toVector().distance(blk.getHitPosition());
            Location end = s.clone().add(d.clone().multiply(len));
            sound(s, "entity.warden.sonic_boom", 1.6f, 1f);
            flash(s.clone().add(d.clone().multiply(0.8)), Material.WHITE_CONCRETE, 1.8f, 6);
            beamGrow(s, end, 0.5f, Material.CYAN_STAINED_GLASS, 9);
            beamGrow(s, end, 0.16f, Material.WHITE_CONCRETE, 7);
            line(s, end, 2.5, l -> p(l, "sonic_boom", 1, 0, 0));
            line(s, end, 0.6, l -> p(l, "end_rod", 1, 0.05, 0.0));
            for (int k = 0; k * 2.6 < len; k++) {
                int kk = k;
                c.later(1 + k, () -> {
                    Location l = s.clone().add(d.clone().multiply(kk * 2.6));
                    ringFacing(l, d, Material.LIGHT_BLUE_STAINED_GLASS, 0.3, 2.8, 7, 0.14f, 0.1f, 18);
                });
            }
            flash(end, Material.CYAN_STAINED_GLASS, 2.0f, 7);
            rays(end, Material.CYAN_STAINED_GLASS, 8, 1.8, 0.07f, 8);
            Set<UUID> hit = new HashSet<>();
            line(s, end, 1.0, l -> {
                for (LivingEntity e : c.enemies(l, 1.6)) {
                    if (!hit.add(e.getUniqueId())) continue;
                    c.hit(e, dmg);
                    c.push(e, d.clone().multiply(1.4).setY(0.3));
                    p(SkillContext.center(e), "sonic_boom", 1, 0, 0);
                    flash(SkillContext.center(e), Material.WHITE_CONCRETE, 1.6f, 6);
                }
            });
            c.push(c.player, c.player.getVelocity().add(d.clone().multiply(-0.35)));
        });
    }

    // ================================================================================ soul drain

    private static void soulDrain(SkillContext c) {
        LivingEntity t = c.targetOrNearest(14, 10);
        if (t == null) {
            c.msg("skill.no-target");
            return;
        }
        int pulses = 8;
        double dmg = c.scale(2.5, 0.6);
        sound(c.loc(), "particle.soul_escape", 1.5f, 0.7f);
        sound(c.loc(), "entity.vex.charge", 1f, 0.6f);
        Location chest = SkillContext.center(t);
        ItemDisplay lantern = item(chest, Material.SOUL_LANTERN, 1.2, pulses * 4 + 10);
        glow(lantern, 0x66FFFF);
        Fx.Orb orb = orb(chest, Material.CYAN_CONCRETE, Material.CYAN_STAINED_GLASS, 0.8f, pulses * 4 + 10);
        waveRing(t.getLocation(), Material.CYAN_STAINED_GLASS, 2.2, 0.8, 8, 0.15f, 0.1f);
        int total = pulses * 4;
        c.loop(1, total, j -> {
            if (!t.isValid() || t.isDead() || t.getWorld() != c.world()) return false;
            Location from = SkillContext.center(t);
            Location to = c.loc().add(0, 1, 0);
            move(lantern, from);
            orb.move(from);
            orb.spin(j);
            applyItem(lantern, 1, v3(1.2f, 1.2f, 1.2f), rotY(j * 0.3), v3(0, (float) Math.sin(j * 0.4) * 0.12f, 0));
            Vector flow = to.toVector().subtract(from.toVector());
            for (int k = 0; k < 4; k++) {
                double frac = ((j * 0.07) + k * 0.25) % 1.0;
                Location pt = from.clone().add(flow.clone().multiply(frac)).add(Math.sin(frac * 9 + k) * 0.25, Math.cos(frac * 7 + k) * 0.25, 0);
                trail(pt, k % 2 == 0 ? Material.CYAN_STAINED_GLASS : Material.LIGHT_BLUE_STAINED_GLASS, 0.3f, 6);
                p(pt, "soul", 1, 0.04, 0.0);
            }
            if (j % 4 == 0) {
                int i = j / 4;
                beam(from, to, 0.1f, Material.CYAN_STAINED_GLASS, 6, true);
                line(from, to, 0.5, l -> p(l, "soul_fire_flame", 1, 0.05, 0.0));
                c.hit(t, dmg);
                c.heal(c.player, dmg * 1.2);
                waveRing(t.getLocation(), Material.CYAN_STAINED_GLASS, 1.8, 0.6, 5, 0.12f, 0.08f);
                waveRing(c.loc(), Material.LIME_STAINED_GLASS, 0.3, 1.5, 5, 0.12f, 0.08f);
                p(to, "heart", 2, 0.3, 0.0);
                sound(from, "block.soul_sand.break", 0.8f, 1.2f + i * 0.05f);
            }
            return true;
        });
        c.later(total, () -> {
            orb.kill();
            kill(lantern);
            flash(chest, Material.CYAN_STAINED_GLASS, 1.8f, 6);
        });
    }

    // ============================================================================ arcane missiles

    private static void arcaneMissiles(SkillContext c) {
        int n = c.count(3, 0.6, 9);
        double dmg = c.scale(4, 1.0);
        sound(c.loc(), "entity.evoker.cast_spell", 1f, 1.4f);
        sound(c.loc(), "block.amethyst_block.chime", 1.2f, 1.6f);
        waveRing(c.loc(), Material.PURPLE_STAINED_GLASS, 1.8, 1.8, 12, 0.1f, 0.06f);
        waveRing(c.loc(), Material.MAGENTA_STAINED_GLASS, 0.3, 2.2, 7, 0.14f, 0.08f);
        for (int i = 0; i < n; i++) {
            int idx = i;
            c.later(1 + i * 3L, () -> missile(c, idx, n, dmg));
        }
    }

    private static void missile(SkillContext c, int idx, int n, double dmg) {
        Vector base = c.dir();
        Vector right = base.clone().crossProduct(new Vector(0, 1, 0));
        if (right.lengthSquared() < 1.0E-4) right = new Vector(1, 0, 0);
        right.normalize();
        Location pos = c.eye().add(right.clone().multiply((idx - (n - 1) / 2.0) * 0.4)).add(0, 0.1, 0);
        Vector vel = base.clone().add(right.clone().multiply((idx - (n - 1) / 2.0) * 0.18)).add(new Vector(0, rng().nextDouble(0.0, 0.25), 0)).normalize();
        ItemDisplay shard = item(pos, Material.AMETHYST_SHARD, 1.2, 70);
        glow(shard, 0xB57EDC);
        flash(pos, Material.MAGENTA_STAINED_GLASS, 0.9f, 5);
        LivingEntity[] tgt = {null};
        c.loop(1, 42, t -> {
            if (tgt[0] == null || !tgt[0].isValid() || tgt[0].isDead()) {
                tgt[0] = null;
                if (t % 3 == 0) {
                    List<LivingEntity> near = c.enemies(pos, 14);
                    if (!near.isEmpty()) tgt[0] = near.get(0);
                }
            }
            if (tgt[0] != null) {
                Vector want = SkillContext.center(tgt[0]).toVector().subtract(pos.toVector()).normalize();
                vel.multiply(0.78).add(want.multiply(0.5));
            }
            vel.normalize().multiply(0.95);
            pos.add(vel);
            move(shard, pos);
            applyItem(shard, 1, v3(1.2f, 1.2f, 1.2f), euler(t * 0.5, t * 0.4, 0), v3(0, 0, 0));
            trail(pos.clone().subtract(vel.clone().multiply(0.5)), Material.PURPLE_STAINED_GLASS, 0.42f, 9);
            trail(pos.clone().subtract(vel.clone().multiply(1.1)), Material.MAGENTA_STAINED_GLASS, 0.28f, 8);
            p(pos, "witch", 2, 0.05, 0.0);
            p(pos, "end_rod", 1, 0.02, 0.0);
            dust2(pos, 0xB57EDC, 0x6A5ACD, 1.1f, 3, 0.08);
            boolean blocked = !pos.getBlock().isPassable();
            List<LivingEntity> hits = c.enemies(pos, 1.0);
            if (blocked || !hits.isEmpty()) {
                if (!hits.isEmpty()) c.hit(hits.get(0), dmg);
                flash(pos, Material.WHITE_STAINED_GLASS, 1.5f, 6);
                rays(pos, Material.MAGENTA_STAINED_GLASS, 7, 1.5, 0.06f, 8);
                waveRing(pos.clone().subtract(0, 0.8, 0), Material.PURPLE_STAINED_GLASS, 0.2, 1.4, 5, 0.1f, 0.06f);
                p(pos, "enchanted_hit", 15, 0.25, 0.2);
                p(pos, "witch", 10, 0.2, 0.1);
                sound(pos, "block.amethyst_block.break", 1f, 1.4f);
                kill(shard);
                return false;
            }
            return true;
        });
    }

    // ================================================================================ chain bind

    private static void chainBind(SkillContext c) {
        int n = c.count(3, 0.5, 8);
        int ticks = (int) (20 * Math.min(8, 3 + c.level * 0.5));
        double dmg = c.scale(2, 0.5);
        List<LivingEntity> near = c.enemies(c.loc(), 12);
        if (near.isEmpty()) {
            c.msg("skill.no-target");
            return;
        }
        List<LivingEntity> targets = new ArrayList<>(near.subList(0, Math.min(n, near.size())));
        sound(c.loc(), "block.chain.place", 1.3f, 0.7f);
        sound(c.loc(), "block.anvil.place", 0.8f, 1.2f);
        Material chainMat = mat(Material.IRON_BARS, "IRON_CHAIN", "CHAIN");
        for (LivingEntity t : targets) {
            Location from = c.loc().add(0, 1.2, 0);
            beamGrow(from, SkillContext.center(t), 0.12f, Material.IRON_BLOCK, 12);
            c.hit(t, dmg);
            c.effect(t, "slowness", ticks, 5);
            c.effect(t, "weakness", ticks, 1);
            sound(t.getLocation(), "block.chain.place", 1f, 0.9f);
            flash(SkillContext.center(t), Material.GRAY_STAINED_GLASS, 1.6f, 6);
            waveRing(t.getLocation(), Material.GRAY_STAINED_GLASS, 2.0, 0.9, 7, 0.14f, 0.1f);
            waveRing(t.getLocation(), Material.IRON_BLOCK.createBlockData().getMaterial(), 0.9, 0.9, ticks, 0.1f, 0.08f);
            ItemDisplay[] links = new ItemDisplay[4];
            for (int k = 0; k < links.length; k++) {
                links[k] = item(SkillContext.center(t), new ItemStack(chainMat), itemTf(v3(1.5f, 1.5f, 1.5f), new Quaternionf(), v3(0, 0, 0)), ticks + 6);
            }
            c.loop(2, Math.max(1, ticks / 2), i -> {
                if (!t.isValid() || t.isDead()) {
                    for (ItemDisplay d : links) kill(d);
                    return false;
                }
                Location ctr = SkillContext.center(t);
                for (int k = 0; k < links.length; k++) {
                    double a = i * 0.35 + k * Math.PI / 2;
                    move(links[k], ctr.clone().add(Math.cos(a) * 0.65, Math.sin(i * 0.2 + k) * 0.25, Math.sin(a) * 0.65));
                    applyItem(links[k], 2, v3(1.5f, 1.5f, 1.5f), euler(0.4, -a, 0.3), v3(0, 0, 0));
                }
                if (i % 4 == 0) p(ctr, "crit", 4, 0.4, 0.05);
                t.setVelocity(new Vector(0, Math.min(0, t.getVelocity().getY()), 0));
                if (i == ticks / 2 - 1) {
                    sound(t.getLocation(), "entity.item.break", 1f, 0.8f);
                    sphereBurst(ctr, Material.IRON_BLOCK, 8, 1.6, 0.18f, 10);
                    flash(ctr, Material.WHITE_STAINED_GLASS, 1.6f, 6);
                }
                return true;
            });
        }
    }

    // ============================================================================= dragon breath

    private static void dragonBreath(SkillContext c) {
        int dur = 36;
        double dmg = c.scale(3, 0.8);
        double range = 9;
        sound(c.loc(), "entity.ender_dragon.growl", 1.4f, 1.2f);
        ItemDisplay head = item(c.eye().add(c.dir().multiply(1.3)), Material.DRAGON_HEAD, 1.5, dur + 8);
        glow(head, 0xCC66FF);
        flash(c.eye().add(c.dir().multiply(1.4)), Material.MAGENTA_STAINED_GLASS, 2.0f, 7);
        c.loop(1, dur, t -> {
            Location e = c.eye();
            Vector d = c.dir();
            Location mouth = e.clone().add(d.clone().multiply(1.3)).add(0, -0.25, 0);
            move(head, mouth);
            applyItem(head, 2, v3(1.5f, 1.5f, 1.5f), rotY(Math.toRadians(-e.getYaw())), v3(0, 0, 0));
            for (int k = 0; k < 10; k++) {
                Vector sp = d.clone().add(new Vector(rng().nextDouble(-0.28, 0.28), rng().nextDouble(-0.2, 0.2), rng().nextDouble(-0.28, 0.28))).normalize().multiply(rng().nextDouble(0.4, 1.0));
                p(mouth, "dragon_breath", 0, sp.getX(), sp.getY(), sp.getZ(), rng().nextDouble(0.3, 0.6));
            }
            if (t % 2 == 0) mist(mouth, d, range);
            if (t % 4 == 0) {
                double dist = rng().nextDouble(2.5, range);
                Location g = ground(mouth.clone().add(d.clone().multiply(dist)).add(rng().nextDouble(-1.5, 1.5), 0, rng().nextDouble(-1.5, 1.5)).add(0, 1, 0));
                BlockDisplay patch = block(g.clone().add(0, 0.05, 0), Material.MAGENTA_STAINED_GLASS.createBlockData(),
                        blockTf(v3(rng().nextDouble(1.6, 2.6), 0.3f, rng().nextDouble(1.6, 2.6)), rotY(rng().nextDouble(6.28)), v3(0, 0.15f, 0)), 40);
                trail(g.clone().add(0, 0.3, 0), Material.PURPLE_STAINED_GLASS, 0.5f, 14);
                p(g, "dragon_breath", 4, 0.6, 0.0, 0.6, 0.01);
                later(patch, 8, () -> applyBlock(patch, 30, v3(1.2f, 0.18f, 1.2f), rotY(2.0), v3(0, 0.1f, 0)));
            }
            if (t % 5 == 0) {
                for (LivingEntity v : c.enemies(mouth.clone().add(d.clone().multiply(range / 2)), range / 2 + 1)) {
                    Vector to = SkillContext.center(v).toVector().subtract(mouth.toVector());
                    if (to.length() <= range && d.angle(to) < 0.55) {
                        c.hit(v, dmg);
                        c.effect(v, "weakness", 40, 0);
                        flash(SkillContext.center(v), Material.MAGENTA_STAINED_GLASS, 1.2f, 5);
                    }
                }
            }
            if (t % 8 == 0) sound(mouth, "entity.dragon_fireball.explode", 0.4f, 1.6f);
            return true;
        });
    }

    private static void mist(Location mouth, Vector d, double range) {
        Material m = rng().nextBoolean() ? Material.MAGENTA_STAINED_GLASS : Material.PURPLE_STAINED_GLASS;
        Quaternionf q = euler(rng().nextDouble(3), rng().nextDouble(3), 0);
        BlockDisplay b = rawBlock(mouth, m.createBlockData(), blockTf(v3(0.3f, 0.3f, 0.3f), q, v3(0, 0, 0)), 18);
        animateBlock(b, 9, v3(2.0f, 2.0f, 2.0f), q, v3(d.clone().multiply(range * 0.75)));
        later(b, 10, () -> apply(b, 6, blockTf(v3(0.2f, 0.2f, 0.2f), q, v3(d.clone().multiply(range * 0.95)))));
    }

    // ================================================================================ wind slash

    /** A crescent made of tapered segments that can be moved as one piece. */
    private static final class Crescent {
        private final BlockDisplay[] segs;
        private final Vector[] offs;

        Crescent(Location at, Vector dir, double radius, double arc, int n, Material m, int life) {
            Vector flat = dir.clone().setY(0);
            if (flat.lengthSquared() < 1.0E-4) flat = new Vector(0, 0, 1);
            flat.normalize();
            Vector side = flat.clone().crossProduct(new Vector(0, 1, 0)).normalize();
            segs = new BlockDisplay[n];
            offs = new Vector[n];
            for (int i = 0; i < n; i++) {
                double phi = -arc / 2 + arc * i / (n - 1);
                offs[i] = side.clone().multiply(Math.sin(phi) * radius).add(flat.clone().multiply((Math.cos(phi) - 1) * radius));
                Vector tangent = side.clone().multiply(Math.cos(phi)).add(flat.clone().multiply(-Math.sin(phi)));
                double psi = Math.atan2(-tangent.getZ(), tangent.getX());
                double taper = 1.0 - Math.abs(phi) / (arc / 2) * 0.65;
                float len = (float) (arc * radius / n * 1.7);
                segs[i] = block(at.clone().add(offs[i]), m.createBlockData(),
                        blockTf(v3(len, 0.14f * taper + 0.04f, 0.5f * taper + 0.08f), rotY(psi), v3(0, 0, 0)), life);
            }
        }

        void move(Location center) {
            for (int i = 0; i < segs.length; i++) Fx.move(segs[i], center.clone().add(offs[i]));
        }

        void kill() {
            for (BlockDisplay b : segs) Fx.kill(b);
        }
    }

    private static void windSlash(SkillContext c) {
        Vector d = c.dir();
        Location pos = c.eye().add(d.clone().multiply(1.2)).add(0, -0.4, 0);
        double dmg = c.scale(6, 1.5);
        Set<UUID> hit = new HashSet<>();
        Crescent outer = new Crescent(pos, d, 2.6, 2.0, 11, Material.WHITE_STAINED_GLASS, 40);
        Crescent inner = new Crescent(pos, d, 2.0, 1.7, 9, Material.LIGHT_BLUE_STAINED_GLASS, 40);
        sound(pos, "entity.player.attack.sweep", 1.4f, 0.7f);
        sound(pos, "entity.breeze.wind_burst", 1f, 1.3f);
        flash(pos, Material.WHITE_STAINED_GLASS, 1.8f, 6);
        Vector side = d.clone().crossProduct(new Vector(0, 1, 0));
        if (side.lengthSquared() < 1.0E-4) side = new Vector(1, 0, 0);
        Vector sideN = side.normalize();
        Vector back = d.clone().multiply(-1);
        c.loop(1, 22, i -> {
            pos.add(d.clone());
            outer.move(pos);
            inner.move(pos);
            for (double s = -2.2; s <= 2.2; s += 0.55) {
                Location l = pos.clone().add(sideN.clone().multiply(s)).add(d.clone().multiply(-Math.abs(s) * 0.35));
                p(l, "cloud", 1, 0.05, 0.01);
                if (Math.abs(s) > 1.5) p(l, "sweep_attack", 1, 0, 0);
                if (rng().nextInt(3) == 0) trail(l, Material.WHITE_STAINED_GLASS, 0.3f, 7);
            }
            stream(pos, back, "end_rod", 4, 0.2);
            for (LivingEntity e : c.enemies(pos, 2.5)) {
                if (!hit.add(e.getUniqueId())) continue;
                c.hit(e, dmg);
                c.push(e, d.clone().multiply(0.9).setY(0.25));
                sound(e.getLocation(), "entity.player.attack.strong", 1f, 1.2f);
                flash(SkillContext.center(e), Material.WHITE_CONCRETE, 1.4f, 6);
                rays(SkillContext.center(e), Material.WHITE_STAINED_GLASS, 6, 1.5, 0.06f, 7);
                p(SkillContext.center(e), "crit", 10, 0.3, 0.2);
            }
            if (!pos.getBlock().isPassable() || i == 21) {
                flash(pos, Material.WHITE_STAINED_GLASS, 2.0f, 7);
                waveRing(pos.clone().subtract(0, 0.8, 0), Material.WHITE_STAINED_GLASS, 0.3, 2.4, 6, 0.15f, 0.1f);
                outer.kill();
                inner.kill();
                return false;
            }
            return true;
        });
    }
}
