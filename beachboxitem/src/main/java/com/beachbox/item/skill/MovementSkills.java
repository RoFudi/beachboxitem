package com.beachbox.item.skill;

import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static com.beachbox.item.skill.Fx.*;

/** Teleports, dashes, leaps and crowd-control pulses. */
final class MovementSkills {

    private MovementSkills() {
    }

    static void register(SkillRegistry r) {
        r.add("blink", "Blink", Material.ENDER_PEARL, 7, 15, "Teleports you forward through a rift of void energy.", MovementSkills::blink);
        r.add("dash", "Dash", Material.SUGAR, 6, 10, "Rush forward, slashing everything in your path.", MovementSkills::dash);
        r.add("shadow_step", "Shadow Step", Material.ECHO_SHARD, 10, 20, "Vanish into the shadows and strike from behind.", MovementSkills::shadowStep);
        r.add("ground_slam", "Ground Slam", Material.ANVIL, 12, 25, "Leap into the air and smash the ground below.", MovementSkills::groundSlam);
        r.add("levitation_pulse", "Levitation Pulse", Material.PHANTOM_MEMBRANE, 13, 22, "A gust of wind lifts enemies helplessly into the air.", MovementSkills::levitationPulse);
    }

    /** A translucent player-shaped afterimage. */
    private static void silhouette(Location feet, float yaw, Material m, int life) {
        Quaternionf rot = rotY(-Math.toRadians(yaw));
        block(feet, m.createBlockData(), blockTf(v3(0.55f, 0.75f, 0.3f), rot, v3(new Vector(0, 1.05, 0))), life);
        block(feet, m.createBlockData(), blockTf(v3(0.48f, 0.48f, 0.48f), rot, v3(new Vector(0, 1.75, 0))), life);
        block(feet, m.createBlockData(), blockTf(v3(0.5f, 0.7f, 0.28f), rot, v3(new Vector(0, 0.35, 0))), life);
        block(feet, m.createBlockData(), blockTf(v3(0.2f, 0.7f, 0.2f), rot, v3(rotateY(new Vector(0.4, 1.05, 0), -Math.toRadians(yaw)))), life);
        block(feet, m.createBlockData(), blockTf(v3(0.2f, 0.7f, 0.2f), rot, v3(rotateY(new Vector(-0.4, 1.05, 0), -Math.toRadians(yaw)))), life);
    }

    // ==================================================================================== blink

    private static void blink(SkillContext c) {
        double dist = c.scale(9, 0.6);
        Location eye = c.eye();
        Vector dir = c.dir();
        Location from = c.loc();
        RayTraceResult r = c.world().rayTraceBlocks(eye, dir, dist, FluidCollisionMode.NEVER, true);
        double d = r == null ? dist : Math.max(0, r.getHitPosition().distance(eye.toVector()) - 0.7);
        Location found = null;
        for (double k = d; k >= 0; k -= 0.5) {
            Location t = eye.clone().add(dir.clone().multiply(k)).subtract(0, 1.62, 0);
            if (t.getBlock().isPassable() && t.clone().add(0, 1, 0).getBlock().isPassable()) {
                found = t;
                break;
            }
        }
        if (found == null) {
            c.msg("skill.path-blocked");
            return;
        }
        Location dest = found;
        dest.setYaw(from.getYaw());
        dest.setPitch(from.getPitch());
        Location a = from.clone().add(0, 1, 0);
        Location b = dest.clone().add(0, 1, 0);

        // departure
        silhouette(from, from.getYaw(), Material.PURPLE_STAINED_GLASS, 14);
        flash(a, Material.MAGENTA_STAINED_GLASS, 2.2f, 7);
        waveRing(from, Material.PURPLE_STAINED_GLASS, 0.3, 2.4, 7, 0.25f, 0.15f);
        p(a, "portal", 60, 0.4, 0.8, 0.4, 1.0);
        p(a, "reverse_portal", 30, 0.3, 0.6, 0.3, 0.1);
        sound(from, "entity.enderman.teleport", 1f, 1.2f);
        sound(from, "block.portal.trigger", 0.4f, 1.8f);

        // the tunnel left behind: cubes along the path that shrink away one after another
        int n = 0;
        for (double k = 0; k <= d; k += 0.55) {
            Location pt = eye.clone().add(dir.clone().multiply(k)).subtract(0, 0.6, 0);
            trail(pt, n % 2 == 0 ? Material.PURPLE_STAINED_GLASS : Material.MAGENTA_STAINED_GLASS, 0.42f, 8 + (n % 4) * 3);
            if (n % 3 == 0) rays(pt, Material.PURPLE_STAINED_GLASS, 1, 0.9, 0.05f, 6);
            dust2(pt, 0xB06AFF, 0x4B0082, 1.3f, 3, 0.14);
            p(pt, "portal", 2, 0.15, 0.15, 0.15, 0.2);
            n++;
        }
        move(c.player, dest);
        c.player.setFallDistance(0);
        c.later(1, () -> {
            sound(dest, "entity.enderman.teleport", 1f, 1.6f);
            flash(b, Material.WHITE_STAINED_GLASS, 2.0f, 6);
            waveRing(dest, Material.MAGENTA_STAINED_GLASS, 0.3, 2.8, 8, 0.25f, 0.15f);
            rays(b, Material.MAGENTA_STAINED_GLASS, 9, 2.0, 0.07f, 8);
            sphereBurst(b, Material.PURPLE_STAINED_GLASS, 8, 1.6, 0.2f, 10);
            p(b, "portal", 60, 0.4, 0.8, 0.4, 1.0);
            p(b, "reverse_portal", 30, 0.3, 0.6, 0.3, 0.1);
        });
    }

    // ===================================================================================== dash

    private static void dash(SkillContext c) {
        Vector dir = c.dir();
        double dmg = c.scale(5, 1.2);
        Vector v = dir.clone().multiply(1.7 + 0.1 * c.level);
        v.setY(Math.max(0.15, dir.getY() * 0.6));
        c.push(c.player, v);
        c.player.setFallDistance(0);
        Location start = c.loc();
        sound(start, "entity.ender_dragon.flap", 1f, 1.4f);
        sound(start, "entity.player.attack.sweep", 1f, 0.8f);
        sound(start, "entity.breeze.wind_burst", 0.7f, 1.5f);
        waveRing(start, Material.WHITE_STAINED_GLASS, 0.3, 2.6, 6, 0.2f, 0.12f);
        p(start, "poof", 12, 0.4, 0.05);
        Set<UUID> hit = new HashSet<>();
        Vector flat = dir.clone().setY(0);
        if (flat.lengthSquared() < 1.0E-4) flat = new Vector(0, 0, 1);
        Vector side = flat.clone().normalize().crossProduct(new Vector(0, 1, 0)).normalize();
        c.loop(1, 10, i -> {
            Location l = c.loc().add(0, 0.9, 0);
            Location tailEnd = l.clone().subtract(dir.clone().multiply(3.2));
            for (int k = -1; k <= 1; k++) {
                Vector off = side.clone().multiply(k * 0.35).setY(k * 0.12);
                beam(l.clone().add(off), tailEnd.clone().add(off.clone().multiply(1.6)), 0.06f, k == 0 ? Material.WHITE_CONCRETE : Material.LIGHT_BLUE_STAINED_GLASS, 7, true);
            }
            if (i % 2 == 0) silhouette(c.loc(), c.loc().getYaw(), Material.LIGHT_BLUE_STAINED_GLASS, 7);
            trail(l.clone().subtract(dir.clone().multiply(0.6)), Material.WHITE_STAINED_GLASS, 0.5f, 7);
            stream(l, dir.clone().multiply(-1), "cloud", 4, 0.18);
            p(l, "sweep_attack", 1, 0, 0);
            dust2(l, 0xFFFFFF, 0x66CCFF, 1.3f, 8, 0.3);
            for (LivingEntity e : c.enemies(l, 1.7)) {
                if (!hit.add(e.getUniqueId())) continue;
                c.hit(e, dmg);
                c.push(e, dir.clone().multiply(1.0).setY(0.3));
                sound(e.getLocation(), "entity.player.attack.strong", 1f, 1f);
                flash(SkillContext.center(e), Material.WHITE_CONCRETE, 1.4f, 6);
                rays(SkillContext.center(e), Material.LIGHT_BLUE_STAINED_GLASS, 6, 1.5, 0.06f, 7);
                p(SkillContext.center(e), "crit", 12, 0.3, 0.2);
            }
            return true;
        });
    }

    // ================================================================================ shadow step

    private static void shadowStep(SkillContext c) {
        LivingEntity t = c.targetOrNearest(16, 12);
        if (t == null) {
            c.msg("skill.no-target");
            return;
        }
        double dmg = c.scale(4, 1.2);
        Location from = c.loc();
        Location tl = t.getLocation();
        Vector face = tl.getDirection().setY(0);
        if (face.lengthSquared() < 0.01) face = c.flatDir();
        face.normalize();
        Location to = tl.clone().subtract(face.clone().multiply(1.6));
        if (!to.getBlock().isPassable() || !to.clone().add(0, 1, 0).getBlock().isPassable()) to = tl.clone();
        to.setY(tl.getY());
        if (to.distanceSquared(tl) > 0.25) to.setDirection(tl.toVector().subtract(to.toVector()));
        Location dest = to;

        silhouette(from, from.getYaw(), Material.BLACK_STAINED_GLASS, 16);
        flash(from.clone().add(0, 1, 0), Material.PURPLE_STAINED_GLASS, 2.4f, 8);
        waveRing(from, Material.BLACK_STAINED_GLASS, 0.3, 2.6, 8, 0.3f, 0.2f);
        sphereBurst(from.clone().add(0, 1, 0), Material.BLACK_CONCRETE, 8, 1.6, 0.25f, 11);
        p(from.clone().add(0, 1, 0), "large_smoke", 40, 0.3, 0.6, 0.3, 0.02);
        p(from.clone().add(0, 1, 0), "squid_ink", 25, 0.3, 0.6, 0.3, 0.05);
        p(from.clone().add(0, 1, 0), "sculk_soul", 12, 0.3, 0.6, 0.3, 0.03);
        sound(from, "entity.enderman.teleport", 1f, 0.5f);
        move(c.player, dest);
        c.later(2, () -> {
            Location e = SkillContext.center(t);
            sound(dest, "entity.phantom.bite", 1.2f, 0.8f);
            sound(dest, "entity.player.attack.sweep", 1.2f, 0.6f);
            silhouette(dest, dest.getYaw(), Material.PURPLE_STAINED_GLASS, 10);
            p(dest.clone().add(0, 1, 0), "large_smoke", 30, 0.3, 0.6, 0.3, 0.02);
            if (t.isValid()) {
                c.hit(t, dmg);
                c.effect(t, "blindness", 50, 0);
                beamGrow(e.clone().add(-1.3, 1.5, -1.3), e.clone().add(1.3, -0.9, 1.3), 0.1f, Material.BLACK_CONCRETE, 9);
                beamGrow(e.clone().add(1.3, 1.5, -1.3), e.clone().add(-1.3, -0.9, 1.3), 0.1f, Material.BLACK_CONCRETE, 9);
                beamGrow(e.clone().add(0, 1.8, -1.5), e.clone().add(0, -1.1, 1.5), 0.08f, Material.PURPLE_CONCRETE, 9);
                flash(e, Material.PURPLE_STAINED_GLASS, 2.0f, 7);
                rays(e, Material.BLACK_CONCRETE, 8, 1.8, 0.07f, 8);
                p(e, "sweep_attack", 3, 0.5, 0.0);
                p(e, "sculk_soul", 10, 0.4, 0.05);
            }
        });
    }

    // ================================================================================ ground slam

    private static void groundSlam(SkillContext c) {
        Player pl = c.player;
        double radius = c.scale(6.5, 0.3);
        double dmg = c.scale(9, 2.2);
        Location o = c.loc();
        pl.setVelocity(new Vector(0, 1.05, 0));
        sound(o, "entity.iron_golem.attack", 1.2f, 0.7f);
        sound(o, "entity.ender_dragon.flap", 1f, 1.2f);
        waveRing(o, Material.LIGHT_GRAY_STAINED_GLASS, 0.3, 3.0, 7, 0.3f, 0.15f);
        p(o, "cloud", 30, 0.5, 0.05);
        boolean[] slammed = {false};
        c.loop(1, 50, i -> {
            pl.setFallDistance(0);
            Location now = c.loc();
            if (i < 8) {
                trail(now.clone().add(0, 0.4, 0), Material.WHITE_STAINED_GLASS, 0.6f, 8);
                p(now, "cloud", 3, 0.3, 0.02);
                return true;
            }
            if (!slammed[0]) {
                pl.setVelocity(new Vector(0, -2.2, 0));
                trail(now.clone().add(0, 1.4, 0), Material.ORANGE_STAINED_GLASS, 0.8f, 9);
                trail(now.clone().add(0, 0.6, 0), Material.RED_STAINED_GLASS, 0.6f, 7);
                stream(now.clone().add(0, 1, 0), new Vector(0, 1, 0), "flame", 5, 0.2);
                if (pl.isOnGround() || i > 44) {
                    slammed[0] = true;
                    shockwave(c, c.loc(), radius, dmg);
                    return false;
                }
            }
            return true;
        });
    }

    private static void shockwave(SkillContext c, Location loc, double radius, double dmg) {
        sound(loc, "entity.generic.explode", 1.3f, 0.7f);
        sound(loc, "block.anvil.land", 1.5f, 0.5f);
        sound(loc, "entity.iron_golem.damage", 1.2f, 0.6f);
        flash(loc.clone().add(0, 0.8, 0), Material.WHITE_CONCRETE, 3.0f, 8);
        waveRing(loc, Material.LIGHT_GRAY_STAINED_GLASS, 0.5, radius * 1.4, 8, 0.6f, 0.4f);
        waveRing(loc, Material.WHITE_STAINED_GLASS, 0.3, radius, 6, 0.3f, 0.2f);
        waveRing(loc, Material.BROWN_STAINED_GLASS, 0.4, radius * 1.15, 9, 0.35f, 0.3f);
        pillar(loc, Material.LIGHT_GRAY_STAINED_GLASS, 2.0f, 5.5f, 14);
        rays(loc.clone().add(0, 0.4, 0), Material.GRAY_STAINED_GLASS, 10, radius * 0.8, 0.14f, 9);
        p(loc, "explosion", 3, 0.5, 0);
        p(loc, "poof", 30, 1.0, 0.1);
        Set<UUID> hit = new HashSet<>();
        int steps = 7;
        c.loop(1, steps, i -> {
            double rad = radius * (i + 1) / steps;
            ring(loc, rad, (int) Math.max(10, rad * 4), l -> {
                Location g = ground(l.clone().add(0, 2, 0));
                Block b = g.clone().subtract(0, 1, 0).getBlock();
                BlockData data = b.getType().isOccluding() ? b.getBlockData() : Material.DIRT.createBlockData();
                Quaternionf tilt = euler(rng().nextDouble(-0.3, 0.3), 0, rng().nextDouble(-0.3, 0.3));
                BlockDisplay chunk = rawBlock(g, data, blockTf(v3(0.98f, 0.98f, 0.98f), new Quaternionf(), v3(0, -0.5f, 0)), 18);
                animateBlock(chunk, 2, v3(0.9f, 0.9f, 0.9f), tilt, v3(0, 0.55f + rng().nextDouble(0, 0.35), 0));
                later(chunk, 8, () -> apply(chunk, 6, blockTf(v3(0.98f, 0.98f, 0.98f), new Quaternionf(), v3(0, -0.5f, 0))));
                p(g, "poof", 1, 0.2, 0.02);
            });
            for (LivingEntity e : c.enemies(loc, rad + 1)) {
                if (!hit.add(e.getUniqueId())) continue;
                c.hit(e, dmg);
                c.pushAway(e, loc, 0.5, 0.9);
            }
            return true;
        });
    }

    // ========================================================================== levitation pulse

    private static void levitationPulse(SkillContext c) {
        Location o = c.loc();
        double radius = c.scale(6.5, 0.2);
        int dur = (int) Math.min(120, 40 + c.level * 8L);
        double dmg = c.scale(3, 0.8);
        sound(o, "entity.breeze.wind_burst", 1.5f, 0.8f);
        sound(o, "entity.phantom.flap", 1.2f, 1.2f);
        sound(o, "entity.wind_charge.wind_burst", 1f, 1.1f);
        flash(o.clone().add(0, 0.8, 0), Material.WHITE_STAINED_GLASS, 2.4f, 8);
        waveRing(o, Material.WHITE_STAINED_GLASS, 0.4, radius, 9, 0.35f, 0.2f);
        waveRing(o, Material.LIGHT_BLUE_STAINED_GLASS, 0.3, radius * 0.7, 8, 0.2f, 0.12f);
        pillar(o, Material.WHITE_STAINED_GLASS, 2.2f, 5.0f, 16);
        for (int k = 0; k < 12; k++) {
            double a = k * Math.PI * 2 / 12;
            ItemDisplay feather = item(o.clone().add(Math.cos(a) * 1.4, 0.2, Math.sin(a) * 1.4), Material.FEATHER, 0.9, 34);
            animateItem(feather, 28, v3(1.0f, 1.0f, 1.0f), rotY(a * 2).rotateZ(1.0f),
                    v3(Math.cos(a + 2.2) * 3.4, 2.4 + rng().nextDouble(1.8), Math.sin(a + 2.2) * 3.4));
        }
        c.loop(1, 14, i -> {
            Location base = c.loc();
            for (int k = 0; k < 3; k++) {
                double a = i * 0.7 + k * Math.PI * 2 / 3;
                double h = i * 0.22;
                double rr = 1.0 + i * 0.12;
                trail(base.clone().add(Math.cos(a) * rr, h, Math.sin(a) * rr), Material.WHITE_STAINED_GLASS, 0.34f, 9);
            }
            ring(base.clone().add(0, 0.4 + i * 0.2, 0), 1.0 + i * 0.35, 18, l -> p(l, "cloud", 1, 0.05, 0.01));
            return true;
        });
        for (LivingEntity e : c.enemies(o, radius)) {
            c.hit(e, dmg);
            c.effect(e, "levitation", dur, 1);
            c.push(e, new Vector(0, 0.8, 0));
            flash(SkillContext.center(e), Material.WHITE_STAINED_GLASS, 1.4f, 6);
            p(SkillContext.center(e), "cloud", 20, 0.4, 0.05);
        }
    }
}
