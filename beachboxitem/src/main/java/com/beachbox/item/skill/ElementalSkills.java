package com.beachbox.item.skill;

import com.beachbox.item.skill.Fx.Orb;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static com.beachbox.item.skill.Fx.*;

/** Fire, ice, lightning, poison, wind, meteor and star skills. */
final class ElementalSkills {

    private ElementalSkills() {
    }

    static void register(SkillRegistry r) {
        r.add("fireball", "Fireball", Material.FIRE_CHARGE, 6, 15, "Hurls a blazing comet that explodes on impact.", ElementalSkills::fireball);
        r.add("frost_nova", "Frost Nova", Material.BLUE_ICE, 12, 25, "A wave of ice spikes freezes everything around you.", ElementalSkills::frostNova);
        r.add("thunder_smite", "Thunder Smite", Material.LIGHTNING_ROD, 10, 25, "Calls down a lightning bolt on the targeted spot.", ElementalSkills::thunderSmite);
        r.add("glacial_lance", "Glacial Lance", Material.PACKED_ICE, 9, 20, "Hurls an ice lance that raises spikes along its path.", ElementalSkills::glacialLance);
        r.add("inferno_wave", "Inferno Wave", Material.MAGMA_BLOCK, 14, 30, "A ring of flame pillars sweeps outwards from you.", ElementalSkills::infernoWave);
        r.add("poison_cloud", "Poison Cloud", Material.SPIDER_EYE, 16, 25, "Leaves a toxic cloud that poisons everyone inside.", ElementalSkills::poisonCloud);
        r.add("chain_lightning", "Chain Lightning", Material.COPPER_INGOT, 9, 22, "Lightning jumps between nearby enemies.", ElementalSkills::chainLightning);
        r.add("tornado", "Tornado", Material.FEATHER, 15, 30, "Summons a roaring tornado that drags enemies in.", ElementalSkills::tornado);
        r.add("meteor_strike", "Meteor Strike", Material.MAGMA_CREAM, 25, 45, "A huge meteor crashes down on the targeted area.", ElementalSkills::meteorStrike);
        r.add("starfall", "Starfall", Material.NETHER_STAR, 20, 40, "Stars rain from the sky and explode on impact.", ElementalSkills::starfall);
    }

    // ================================================================================ fireball

    private static void fireball(SkillContext c) {
        Vector dir = c.dir();
        Location pos = c.eye().add(dir.clone().multiply(1.3)).add(0, -0.25, 0);
        double speed = 1.2;
        double radius = c.scale(3.5, 0.1);
        double dmg = c.scale(8, 2);
        Orb orb = orb(pos, Material.MAGMA_BLOCK, Material.ORANGE_STAINED_GLASS, 1.0f, 120);
        ItemDisplay core = item(pos, Material.FIRE_CHARGE, 1.2, 120);
        flash(pos, Material.YELLOW_STAINED_GLASS, 1.8f, 7);
        rays(pos, Material.ORANGE_STAINED_GLASS, 6, 2.2, 0.08f, 8);
        sound(pos, "entity.blaze.shoot", 1.3f, 0.7f);
        sound(pos, "item.firecharge.use", 1f, 0.8f);
        sound(pos, "entity.ghast.shoot", 0.5f, 1.4f);
        Vector back = dir.clone().multiply(-1);
        c.loop(1, 80, i -> {
            pos.add(dir.clone().multiply(speed));
            orb.move(pos);
            move(core, pos);
            orb.spin(i);
            applyItem(core, 1, v3(1.2f, 1.2f, 1.2f), rotZ(i * 0.4).rotateY(f(i * 0.25)), v3(0, 0, 0));
            Location tail = pos.clone().subtract(dir.clone().multiply(0.5));
            trail(tail, Material.ORANGE_STAINED_GLASS, 0.8f, 9);
            trail(tail.clone().add(rng().nextDouble(-0.2, 0.2), rng().nextDouble(-0.2, 0.2), rng().nextDouble(-0.2, 0.2)), Material.YELLOW_STAINED_GLASS, 0.4f, 6);
            trail(tail.clone().add(rng().nextDouble(-0.3, 0.3), rng().nextDouble(-0.3, 0.3), rng().nextDouble(-0.3, 0.3)), Material.RED_STAINED_GLASS, 0.5f, 12);
            stream(pos, back, "flame", 4, 0.14);
            p(pos, "smoke", 2, 0.12, 0.01);
            dust2(pos, 0xFFD200, 0xFF3300, 1.5f, 4, 0.25);
            if (i % 4 == 0) sound(pos, "block.fire.ambient", 0.6f, 1.2f);
            boolean blocked = !pos.getBlock().isPassable();
            boolean touched = !c.enemies(pos, 1.3).isEmpty();
            if (blocked || touched) {
                Location at = blocked ? pos.clone().subtract(dir.clone().multiply(speed)) : pos.clone();
                fireExplosion(c, at, radius, dmg);
                orb.kill();
                kill(core);
                return false;
            }
            return true;
        });
    }

    static void fireExplosion(SkillContext c, Location at, double radius, double dmg) {
        sound(at, "entity.generic.explode", 1.4f, 0.9f);
        sound(at, "entity.dragon_fireball.explode", 1f, 1.2f);
        sound(at, "block.lava.pop", 1f, 0.7f);
        flash(at, Material.WHITE_CONCRETE, f(radius * 0.9), 6);
        flash(at, Material.ORANGE_STAINED_GLASS, f(radius * 1.7), 10);
        waveRing(at, Material.ORANGE_STAINED_GLASS, 0.5, radius * 1.7, 8, 0.45f, 0.35f);
        waveRing(at, Material.YELLOW_STAINED_GLASS, 0.3, radius * 1.1, 6, 0.25f, 0.2f);
        rays(at, Material.ORANGE_STAINED_GLASS, 12, radius * 1.3, 0.12f, 10);
        sphereBurst(at, Material.MAGMA_BLOCK, 12, radius * 0.9, 0.35f, 12);
        sphereBurst(at, Material.ORANGE_CONCRETE, 10, radius * 1.25, 0.22f, 10);
        p(at, "explosion_emitter", 1, 0, 0);
        p(at, "flame", 90, radius * 0.3, 0.25);
        p(at, "lava", 20, 0.6, 0);
        for (LivingEntity e : c.enemies(at, radius)) {
            c.hit(e, dmg);
            e.setFireTicks(100);
            c.pushAway(e, at, 0.8, 0.45);
        }
    }

    // ============================================================================= frost nova

    private static void frostNova(SkillContext c) {
        Location o = c.loc();
        double radius = c.scale(6, 0.25);
        double dmg = c.scale(6, 1.5);
        sound(o, "block.glass.break", 1.4f, 0.6f);
        sound(o, "entity.player.hurt_freeze", 1.2f, 0.8f);
        sound(o, "block.powder_snow.break", 1f, 0.7f);
        sound(o, "block.amethyst_cluster.break", 1.2f, 0.5f);

        BlockDisplay crystal = block(o, Material.BLUE_ICE.createBlockData(),
                blockTf(v3(1.3f, 1.9f, 1.3f), euler(0, 0.78, 0), v3(0, 1.1f, 0)), 26);
        flash(o.clone().add(0, 1, 0), Material.WHITE_STAINED_GLASS, 2.6f, 8);
        waveRing(o, Material.LIGHT_BLUE_STAINED_GLASS, 0.5, radius, 9, 0.45f, 0.3f);
        waveRing(o, Material.WHITE_STAINED_GLASS, 0.3, radius * 0.8, 7, 0.2f, 0.15f);
        waveRing(o, Material.CYAN_STAINED_GLASS, 0.2, radius * 1.05, 11, 0.15f, 0.1f);
        sphereBurst(o.clone().add(0, 1, 0), Material.ICE, 10, 2.2, 0.28f, 12);
        p(o.clone().add(0, 1, 0), "snowflake", 60, 1.2, 0.05);

        Set<UUID> hit = new HashSet<>();
        int steps = 9;
        c.loop(1, steps, i -> {
            double rad = radius * (i + 1) / steps;
            applyBlock(crystal, 1, v3(1.3f, 1.9f, 1.3f), euler(0, 0.78 + i * 0.4, 0), v3(0, 1.1f, 0));
            ring(o, rad, (int) Math.max(12, rad * 5), l -> {
                p(l.clone().add(0, 0.2, 0), "snowflake", 2, 0.1, 0.02);
                if (rng().nextInt(3) == 0) p(l.clone().add(0, 0.4, 0), "end_rod", 1, 0.05, 0.0);
            });
            if (i % 2 == 1) {
                ring(o, rad, (int) Math.max(6, rad * 2.8), l -> {
                    Location g = ground(l.clone().add(0, 1.5, 0));
                    spike(g, rng().nextBoolean() ? Material.PACKED_ICE : Material.BLUE_ICE, 0.4f, (float) rng().nextDouble(0.9, 1.9), 3, 15);
                    trail(g.clone().add(0, 0.3, 0), Material.WHITE_STAINED_GLASS, 0.45f, 8);
                });
                sound(o.clone().add(Math.cos(i) * rad, 0, Math.sin(i) * rad), "block.amethyst_cluster.place", 0.8f, 1.3f);
            }
            for (LivingEntity e : c.enemies(o, rad + 0.8)) {
                if (!hit.add(e.getUniqueId())) continue;
                c.hit(e, dmg);
                c.effect(e, "slowness", 80, 2);
                e.setFreezeTicks(140);
                sound(e.getLocation(), "block.glass.break", 1f, 1.3f);
                flash(SkillContext.center(e), Material.WHITE_STAINED_GLASS, 1.1f, 6);
                p(SkillContext.center(e), "snowflake", 25, 0.4, 0.05);
            }
            return true;
        });
        c.later(14, () -> {
            sound(o, "block.glass.break", 1.2f, 1.4f);
            sphereBurst(o.clone().add(0, 1, 0), Material.PACKED_ICE, 8, 2.0, 0.25f, 10);
        });
    }

    // =========================================================================== thunder smite

    private static void thunderSmite(SkillContext c) {
        Location t = ground(c.aim(28));
        double radius = 3.5;
        double dmg = c.scale(10, 2.5);
        sound(c.loc(), "item.trident.thunder", 0.8f, 1.4f);
        // telegraph: a ring that converges on the target spot
        waveRing(t, Material.YELLOW_STAINED_GLASS, radius * 2.2, radius, 16, 0.22f, 0.12f);
        waveRing(t, Material.WHITE_STAINED_GLASS, radius, radius, 16, 0.12f, 0.08f);
        ItemDisplay rod = item(t.clone().add(0, 3.2, 0), Material.LIGHTNING_ROD, 1.6, 24);
        glow(rod, 0xFFF176);
        c.loop(2, 8, i -> {
            double rad = radius * (1.9 - i * 0.11);
            ring(t.clone().add(0, 0.15, 0), rad, 20, l -> p(l, "electric_spark", 1, 0.02, 0));
            applyItem(rod, 2, v3(1.6f, 1.6f, 1.6f), rotY(i * 0.9), v3(0, 0, 0));
            sound(t, "block.respawn_anchor.charge", 0.7f, 0.8f + i * 0.12f);
            p(t.clone().add(0, 1 + i * 0.3, 0), "end_rod", 2, 0.3, 0.02);
            return true;
        });
        c.later(17, () -> {
            Location top = t.clone().add(0, 34, 0);
            for (int pass = 0; pass < 2; pass++) {
                Location prev = top.clone();
                int segs = 11;
                for (int s = 1; s <= segs; s++) {
                    Location pt = top.clone().add(t.toVector().subtract(top.toVector()).multiply(s / (double) segs));
                    if (s < segs) pt.add(rng().nextDouble(-1.4, 1.4), 0, rng().nextDouble(-1.4, 1.4));
                    else pt = t.clone();
                    beam(prev, pt, 0.2f, Material.WHITE_CONCRETE, 8, true);
                    beam(prev, pt, 0.7f, Material.LIGHT_BLUE_STAINED_GLASS, 8, true);
                    prev = pt;
                }
            }
            pillar(t, Material.LIGHT_BLUE_STAINED_GLASS, 2.4f, 34f, 12);
            pillar(t, Material.WHITE_STAINED_GLASS, 0.9f, 34f, 9);
            t.getWorld().strikeLightningEffect(t);
            flash(t.clone().add(0, 1, 0), Material.WHITE_CONCRETE, 3.6f, 9);
            waveRing(t, Material.LIGHT_BLUE_STAINED_GLASS, 0.4, radius * 1.9, 8, 0.4f, 0.3f);
            waveRing(t, Material.WHITE_STAINED_GLASS, 0.3, radius * 1.2, 6, 0.2f, 0.15f);
            rays(t.clone().add(0, 0.2, 0), Material.YELLOW_STAINED_GLASS, 14, radius * 1.4, 0.1f, 10);
            sphereBurst(t.clone().add(0, 0.3, 0), Material.YELLOW_STAINED_GLASS, 12, radius * 1.2, 0.25f, 11);
            p(t, "electric_spark", 90, 1.5, 0.35);
            p(t, "flash", 1, 0, 0);
            sound(t, "entity.lightning_bolt.thunder", 2f, 1.1f);
            sound(t, "entity.lightning_bolt.impact", 1.5f, 1f);
            for (LivingEntity e : c.enemies(t, radius)) {
                c.hit(e, dmg);
                c.effect(e, "slowness", 30, 3);
                e.setFireTicks(40);
            }
        });
    }

    // ============================================================================ glacial lance

    private static void glacialLance(SkillContext c) {
        Vector dir = c.flatDir();
        Location start = c.loc();
        double dmg = c.scale(7, 1.8);
        int count = 12 + Math.min(8, c.level / 2);
        double spacing = 1.3;
        double speed = 1.8;
        Quaternionf rot = align(dir);
        Location pos = start.clone().add(0, 1.0, 0).add(dir.clone().multiply(1.2));
        BlockDisplay lance = block(pos, Material.BLUE_ICE.createBlockData(), blockTf(v3(0.45f, 0.45f, 2.8f), rot, v3(0, 0, 0)), 90);
        BlockDisplay shell = block(pos, Material.LIGHT_BLUE_STAINED_GLASS.createBlockData(), blockTf(v3(0.85f, 0.85f, 3.2f), rot, v3(0, 0, 0)), 90);
        sound(start, "block.glass.break", 1.2f, 0.5f);
        sound(start, "entity.player.hurt_freeze", 1f, 1f);
        sound(start, "item.trident.throw", 1f, 0.7f);
        flash(pos, Material.WHITE_STAINED_GLASS, 1.6f, 6);
        waveRing(start, Material.LIGHT_BLUE_STAINED_GLASS, 0.4, 3, 6, 0.3f, 0.2f);
        Set<UUID> hit = new HashSet<>();
        int[] spawned = {0};
        double[] travelled = {0};
        int ticks = (int) Math.ceil(count * spacing / speed) + 2;
        c.loop(1, ticks, i -> {
            travelled[0] += speed;
            pos.add(dir.clone().multiply(speed));
            Location g = ground(pos.clone().add(0, 2, 0));
            pos.setY(pos.getY() + (g.getY() + 1.0 - pos.getY()) * 0.5);
            move(lance, pos);
            move(shell, pos);
            trail(pos.clone().subtract(dir.clone().multiply(1.0)), Material.WHITE_STAINED_GLASS, 0.7f, 9);
            trail(pos.clone().add(rng().nextDouble(-0.3, 0.3), rng().nextDouble(-0.3, 0.3), rng().nextDouble(-0.3, 0.3)), Material.LIGHT_BLUE_STAINED_GLASS, 0.45f, 11);
            stream(pos, dir.clone().multiply(-1), "snowflake", 6, 0.12);
            while (spawned[0] < count && (spawned[0] + 1) * spacing <= travelled[0]) {
                int idx = ++spawned[0];
                Location l = start.clone().add(dir.clone().multiply(idx * spacing));
                Location sg = ground(l.clone().add(0, 2, 0));
                float h = (float) (1.3 + idx * 0.09);
                spike(sg, idx % 2 == 0 ? Material.PACKED_ICE : Material.BLUE_ICE, 0.6f, h, 2, 18);
                spike(sg.clone().add(rng().nextDouble(-0.6, 0.6), 0, rng().nextDouble(-0.6, 0.6)), Material.ICE, 0.32f, h * 0.7f, 2, 16);
                spike(sg.clone().add(rng().nextDouble(-0.6, 0.6), 0, rng().nextDouble(-0.6, 0.6)), Material.ICE, 0.28f, h * 0.55f, 3, 15);
                waveRing(sg, Material.WHITE_STAINED_GLASS, 0.2, 1.4, 5, 0.18f, 0.12f);
                p(sg, "snowflake", 14, 0.4, 0.03);
                p(sg, "item_snowball", 4, 0.3, 0.02);
                sound(sg, "block.amethyst_cluster.break", 0.8f, 1.5f);
                for (LivingEntity e : c.enemies(sg.clone().add(0, 1, 0), 1.8)) {
                    if (!hit.add(e.getUniqueId())) continue;
                    c.hit(e, dmg);
                    c.effect(e, "slowness", 70, 2);
                    e.setFreezeTicks(120);
                    c.push(e, new Vector(0, 0.7, 0));
                    flash(SkillContext.center(e), Material.WHITE_STAINED_GLASS, 1.2f, 6);
                }
            }
            if (spawned[0] >= count) {
                sphereBurst(pos, Material.PACKED_ICE, 10, 2.2, 0.3f, 10);
                flash(pos, Material.WHITE_STAINED_GLASS, 2.2f, 8);
                sound(pos, "block.glass.break", 1.3f, 1.1f);
                kill(lance);
                kill(shell);
                return false;
            }
            return true;
        });
    }

    // ============================================================================ inferno wave

    private static void infernoWave(SkillContext c) {
        Location o = c.loc();
        double radius = c.scale(8, 0.3);
        double dmg = c.scale(7, 1.6);
        sound(o, "entity.blaze.shoot", 1.5f, 0.5f);
        sound(o, "item.firecharge.use", 1.2f, 0.7f);
        sound(o, "entity.generic.burn", 0.8f, 0.6f);
        flash(o.clone().add(0, 0.6, 0), Material.ORANGE_STAINED_GLASS, 2.8f, 8);
        waveRing(o, Material.ORANGE_STAINED_GLASS, 0.5, radius, 10, 0.55f, 0.45f);
        waveRing(o, Material.RED_STAINED_GLASS, 0.3, radius * 0.88, 9, 0.35f, 0.3f);
        waveRing(o, Material.YELLOW_STAINED_GLASS, 0.2, radius * 0.7, 8, 0.2f, 0.2f);
        Set<UUID> hit = new HashSet<>();
        int steps = 10;
        c.loop(1, steps, i -> {
            double rad = radius * (i + 1) / steps;
            ring(o, rad, (int) Math.max(12, rad * 5), l -> {
                p(l.clone().add(0, 0.3, 0), "flame", 3, 0.15, 0.02);
                if (rng().nextInt(4) == 0) p(l.clone().add(0, 0.7, 0), "smoke", 1, 0.1, 0.01);
                if (rng().nextInt(6) == 0) p(l.clone().add(0, 0.5, 0), "lava", 1, 0.1, 0);
            });
            if (i % 2 == 0) {
                ring(o, rad, (int) Math.max(6, rad * 2.2), l -> {
                    Location g = ground(l.clone().add(0, 1.5, 0));
                    block(g, Material.FIRE.createBlockData(), blockTf(v3(1.3f, 1.3f, 1.3f), new Quaternionf(), v3(0, 0.65f, 0)), 16);
                    pillar(g, Material.ORANGE_STAINED_GLASS, 0.6f, (float) rng().nextDouble(1.8, 3.2), 11);
                    trail(g.clone().add(0, 1.4, 0), Material.YELLOW_STAINED_GLASS, 0.35f, 9);
                });
                sound(o.clone().add(Math.cos(i * 1.7) * rad, 0, Math.sin(i * 1.7) * rad), "block.fire.ambient", 1f, 0.8f);
            }
            for (LivingEntity e : c.enemies(o, rad + 1)) {
                if (!hit.add(e.getUniqueId())) continue;
                c.hit(e, dmg);
                e.setFireTicks(100);
                c.pushAway(e, o, 0.9, 0.35);
                flash(SkillContext.center(e), Material.ORANGE_STAINED_GLASS, 1.4f, 6);
            }
            return true;
        });
    }

    // ============================================================================ poison cloud

    private static void poisonCloud(SkillContext c) {
        Location t = ground(c.aim(14)).add(0, 0.1, 0);
        double radius = 4;
        int dur = (int) Math.min(240, 100 + c.level * 10L);
        double dmg = c.scale(2.5, 0.6);
        sound(t, "entity.splash_potion.break", 1.3f, 0.8f);
        sound(t, "block.brewing_stand.brew", 1.2f, 0.6f);
        sound(t, "entity.witch.drink", 0.8f, 0.7f);
        waveRing(t, Material.LIME_STAINED_GLASS, 0.3, radius, 10, 0.35f, 0.2f);
        waveRing(t, Material.GREEN_STAINED_GLASS, radius, radius, dur, 0.16f, 0.1f);
        flash(t.clone().add(0, 0.8, 0), Material.LIME_STAINED_GLASS, 2.2f, 8);
        int n = 9;
        BlockDisplay[] blobs = new BlockDisplay[n];
        float[] base = new float[n];
        double[] ox = new double[n];
        double[] oz = new double[n];
        for (int k = 0; k < n; k++) {
            ox[k] = rng().nextDouble(-2.6, 2.6);
            oz[k] = rng().nextDouble(-2.6, 2.6);
            base[k] = (float) rng().nextDouble(1.6, 2.6);
            Location l = t.clone().add(ox[k], 0.5 + rng().nextDouble(0, 0.9), oz[k]);
            blobs[k] = block(l, (k % 3 == 0 ? Material.GREEN_STAINED_GLASS : Material.LIME_STAINED_GLASS).createBlockData(),
                    blockTf(v3(base[k], 0.9f, base[k]), new Quaternionf(), v3(0, 0, 0)), dur + 10);
        }
        c.loop(4, Math.max(1, dur / 4), i -> {
            for (int k = 0; k < n; k++) {
                float s = base[k] + (float) Math.sin(i * 0.45 + k) * 0.45f;
                applyBlock(blobs[k], 4, v3(s, 0.85f + (k % 3) * 0.2f, s), rotY(i * 0.3 + k),
                        v3(Math.sin(i * 0.2 + k) * 0.35, Math.cos(i * 0.17 + k) * 0.1, Math.cos(i * 0.2 + k) * 0.35));
            }
            for (int k = 0; k < 3; k++) {
                Location l = t.clone().add(rng().nextDouble(-radius, radius), 0.1, rng().nextDouble(-radius, radius));
                if (l.distanceSquared(t) > radius * radius) continue;
                trail(l, Material.SLIME_BLOCK, 0.26f, 16);
                dust(l.clone().add(0, 0.8, 0), 0x57D938, 1.6f, 4, 0.35);
                p(l.clone().add(0, 0.8, 0), "happy_villager", 1, 0.2, 0);
            }
            p(t.clone().add(0, 0.5, 0), "spore_blossom_air", 8, radius * 0.5, 0);
            if (i % 5 == 0) {
                ItemDisplay eye = item(t.clone().add(rng().nextDouble(-2, 2), 0.3, rng().nextDouble(-2, 2)), Material.FERMENTED_SPIDER_EYE, 0.8, 34);
                animateItem(eye, 30, v3(0.8f, 0.8f, 0.8f), rotY(Math.PI * 3), v3(0, 2.2f, 0));
            }
            if (i % 3 == 0) {
                for (LivingEntity e : c.enemies(t.clone().add(0, 1, 0), radius)) {
                    c.hit(e, dmg);
                    c.effect(e, "poison", 60, 1);
                    c.effect(e, "slowness", 30, 0);
                    p(SkillContext.center(e), "happy_villager", 4, 0.3, 0);
                }
                sound(t, "entity.slime.squish", 0.6f, 0.6f);
            }
            return true;
        });
    }

    // ========================================================================== chain lightning

    private static void chainLightning(SkillContext c) {
        LivingEntity first = c.targetOrNearest(24, 12);
        if (first == null) {
            c.msg("skill.no-target");
            return;
        }
        int jumps = c.count(3, 0.5, 9);
        double dmg = c.scale(6, 1.4);
        sound(c.loc(), "item.trident.thunder", 1f, 1.6f);
        Set<UUID> visited = new HashSet<>();
        LivingEntity[] cur = {first};
        Location[] from = {c.eye().add(c.dir().multiply(0.8)).add(0, -0.3, 0)};
        flash(from[0], Material.CYAN_STAINED_GLASS, 1.0f, 5);
        c.loop(3, jumps, i -> {
            LivingEntity t = cur[0];
            if (t == null || !t.isValid() || t.isDead()) return false;
            Location to = SkillContext.center(t);
            bolt(c, from[0], to);
            c.hit(t, dmg * Math.pow(0.9, i));
            visited.add(t.getUniqueId());
            LivingEntity next = null;
            double best = 49;
            for (LivingEntity e : c.enemies(to, 7)) {
                if (visited.contains(e.getUniqueId())) continue;
                double d = e.getLocation().distanceSquared(to);
                if (d < best) {
                    best = d;
                    next = e;
                }
            }
            from[0] = to;
            cur[0] = next;
            return next != null;
        });
    }

    private static void zigzag(Location a, Location b, double jitter) {
        Vector d = b.toVector().subtract(a.toVector());
        int segs = (int) Math.max(3, d.length() / 1.1);
        Location prev = a.clone();
        for (int s = 1; s <= segs; s++) {
            Location pt = a.clone().add(d.clone().multiply(s / (double) segs));
            if (s < segs) pt.add(rng().nextDouble(-jitter, jitter), rng().nextDouble(-jitter, jitter), rng().nextDouble(-jitter, jitter));
            else pt = b.clone();
            beam(prev, pt, 0.07f, Material.WHITE_CONCRETE, 7, true);
            beam(prev, pt, 0.3f, Material.CYAN_STAINED_GLASS, 7, true);
            p(pt, "electric_spark", 3, 0.1, 0.05);
            prev = pt;
        }
    }

    private static void bolt(SkillContext c, Location a, Location b) {
        zigzag(a, b, 0.45);
        c.later(2, () -> zigzag(a, b, 0.6));
        flash(b, Material.WHITE_CONCRETE, 1.5f, 6);
        rays(b, Material.CYAN_STAINED_GLASS, 7, 1.7, 0.07f, 7);
        waveRing(b.clone().subtract(0, 0.9, 0), Material.CYAN_STAINED_GLASS, 0.2, 1.7, 5, 0.15f, 0.1f);
        sound(b, "entity.lightning_bolt.impact", 0.7f, 1.8f);
        sound(b, "block.amethyst_block.chime", 0.8f, 2f);
        p(b, "end_rod", 12, 0.3, 0.1);
    }

    // ===================================================================================== tornado

    private static void tornado(SkillContext c) {
        Vector dir = c.flatDir();
        Location center = c.loc().add(dir.clone().multiply(2.5));
        double dmg = c.scale(2.5, 0.7);
        int layers = 12;
        BlockDisplay[] parts = new BlockDisplay[layers * 2];
        for (int y = 0; y < layers; y++) {
            for (int k = 0; k < 2; k++) {
                float w = 0.55f + y * 0.07f;
                parts[y * 2 + k] = block(center.clone().add(0, y * 0.55, 0),
                        (y % 2 == 0 ? Material.LIGHT_GRAY_STAINED_GLASS : Material.WHITE_STAINED_GLASS).createBlockData(),
                        blockTf(v3(w, 0.4f, w), new Quaternionf(), v3(0, 0, 0)), 84);
            }
        }
        Material[] junk = {Material.GRAVEL, Material.DIRT, Material.COBBLESTONE, Material.COARSE_DIRT};
        BlockDisplay[] debris = new BlockDisplay[8];
        for (int k = 0; k < debris.length; k++) {
            debris[k] = block(center, junk[k % junk.length].createBlockData(),
                    blockTf(v3(0.28f, 0.28f, 0.28f), new Quaternionf(), v3(0, 0, 0)), 84);
        }
        sound(center, "entity.phantom.flap", 1.2f, 0.5f);
        sound(center, "entity.breeze.wind_burst", 1.2f, 0.7f);
        waveRing(center, Material.WHITE_STAINED_GLASS, 0.3, 4.5, 9, 0.3f, 0.15f);
        c.loop(1, 70, t -> {
            Location next = center.clone().add(dir.clone().multiply(0.22));
            if (next.clone().add(0, 1, 0).getBlock().isPassable() || next.getBlock().isPassable()) {
                center.add(dir.clone().multiply(0.22));
                center.setY(ground(center.clone().add(0, 2, 0)).getY());
            }
            for (int idx = 0; idx < parts.length; idx++) {
                int y = idx / 2;
                int k = idx % 2;
                double ang = t * 0.6 + y * 0.5 + k * Math.PI;
                double rad = 0.45 + y * 0.3 + Math.sin(t * 0.15 + y) * 0.1;
                move(parts[idx], center.clone().add(Math.cos(ang) * rad, y * 0.55, Math.sin(ang) * rad));
                if (t % 2 == 0) {
                    float w = 0.55f + y * 0.07f;
                    applyBlock(parts[idx], 2, v3(w, 0.4f, w), rotY(-ang * 1.3), v3(0, 0, 0));
                }
            }
            for (int k = 0; k < debris.length; k++) {
                double ang = -t * 0.45 + k * Math.PI / 4;
                double h = 0.4 + ((t * 0.05 + k * 0.37) % 1.0) * 5.2;
                double rad = 1.2 + h * 0.3;
                move(debris[k], center.clone().add(Math.cos(ang) * rad, h, Math.sin(ang) * rad));
                if (t % 2 == 0) applyBlock(debris[k], 2, v3(0.28f, 0.28f, 0.28f), euler(t * 0.5, k, t * 0.3), v3(0, 0, 0));
            }
            for (int y = 0; y < layers; y += 3) {
                p(center.clone().add(0, y * 0.55, 0), "cloud", 2, 0.5 + y * 0.18, 0.03);
            }
            p(center.clone().add(0, 0.2, 0), "poof", 3, 0.8, 0.02);
            if (t % 12 == 0) waveRing(center, Material.LIGHT_GRAY_STAINED_GLASS, 0.5, 3.6, 8, 0.2f, 0.1f);
            if (t % 4 == 0) {
                for (LivingEntity e : c.enemies(center.clone().add(0, 2, 0), 3.8)) {
                    Vector pull = center.toVector().subtract(e.getLocation().toVector()).setY(0);
                    if (pull.lengthSquared() > 0.01) pull.normalize().multiply(0.45);
                    pull.setY(0.35);
                    c.push(e, pull);
                    if (t % 12 == 0) c.hit(e, dmg);
                }
            }
            if (t % 10 == 0) sound(center, "item.elytra.flying", 0.6f, 0.6f);
            return true;
        });
    }

    // ================================================================================ meteor strike

    private static void meteorStrike(SkillContext c) {
        Location t = ground(c.aim(32));
        double radius = c.scale(5, 0.2);
        double dmg = c.scale(14, 3.5);
        Location from = t.clone().add(rng().nextDouble(-6, 6), 28, rng().nextDouble(-6, 6));
        sound(c.loc(), "entity.ender_dragon.growl", 0.8f, 1.4f);
        // telegraph: converging red rings and a pulsing core marker
        waveRing(t, Material.RED_STAINED_GLASS, radius * 1.8, radius, 14, 0.3f, 0.15f);
        waveRing(t, Material.ORANGE_STAINED_GLASS, radius, radius, 20, 0.15f, 0.1f);
        BlockDisplay mark = block(t.clone().add(0, 0.1, 0), Material.RED_STAINED_GLASS.createBlockData(),
                blockTf(v3(radius * 0.8, 0.06f, radius * 0.8), new Quaternionf(), v3(0, 0, 0)), 22);
        c.loop(2, 7, i -> {
            ring(t.clone().add(0, 0.2, 0), radius, 30, l -> dust(l, 0xFF3300, 1.4f, 1, 0));
            sound(t, "block.respawn_anchor.charge", 0.6f, 0.5f + i * 0.1f);
            applyBlock(mark, 2, v3(radius * (0.4 + i * 0.15), 0.06f, radius * (0.4 + i * 0.15)), new Quaternionf(), v3(0, 0, 0));
            return true;
        });
        Orb orb = orb(from, Material.MAGMA_BLOCK, Material.ORANGE_STAINED_GLASS, 3.4f, 80);
        BlockDisplay rock = block(from, Material.OBSIDIAN.createBlockData(), blockTf(v3(1.7f, 1.7f, 1.7f), euler(0.3, 0.5, 0.2), v3(0, 0, 0)), 80);
        c.later(14, () -> {
            Location cur = from.clone();
            Vector step = t.toVector().subtract(from.toVector()).multiply(1.0 / 18.0);
            Vector back = step.clone().normalize().multiply(-1);
            sound(from, "entity.blaze.shoot", 1.5f, 0.5f);
            c.loop(1, 18, i -> {
                cur.add(step);
                orb.move(cur);
                move(rock, cur);
                orb.spin(i);
                applyBlock(rock, 1, v3(1.7f, 1.7f, 1.7f), euler(i * 0.3, i * 0.2, i * 0.25), v3(0, 0, 0));
                trail(cur.clone().subtract(step.clone().multiply(0.6)), Material.ORANGE_STAINED_GLASS, 2.6f, 11);
                trail(cur.clone().subtract(step.clone().multiply(1.2)), Material.RED_STAINED_GLASS, 2.0f, 13);
                trail(cur.clone().subtract(step.clone().multiply(1.8)).add(rng().nextDouble(-0.8, 0.8), rng().nextDouble(-0.8, 0.8), rng().nextDouble(-0.8, 0.8)),
                        Material.YELLOW_STAINED_GLASS, 1.0f, 9);
                stream(cur, back, "flame", 14, 0.35);
                stream(cur, back, "large_smoke", 6, 0.25);
                p(cur, "lava", 4, 1.0, 0);
                if (i % 6 == 0) sound(cur, "entity.generic.explode", 0.4f, 0.5f);
                if (i == 17) {
                    impact(c, t, radius, dmg);
                    orb.kill();
                    kill(rock);
                }
                return true;
            });
        });
    }

    private static void impact(SkillContext c, Location t, double radius, double dmg) {
        sound(t, "entity.generic.explode", 2f, 0.6f);
        sound(t, "entity.dragon_fireball.explode", 2f, 0.7f);
        sound(t, "block.anvil.land", 1.5f, 0.5f);
        sound(t, "entity.lightning_bolt.impact", 1f, 0.5f);
        flash(t.clone().add(0, 1, 0), Material.WHITE_CONCRETE, f(radius * 1.3), 8);
        flash(t.clone().add(0, 1, 0), Material.ORANGE_STAINED_GLASS, f(radius * 2.4), 12);
        waveRing(t, Material.ORANGE_STAINED_GLASS, 0.5, radius * 2.6, 9, 0.7f, 0.5f);
        waveRing(t, Material.RED_STAINED_GLASS, 0.3, radius * 2.0, 8, 0.45f, 0.35f);
        waveRing(t, Material.GRAY_STAINED_GLASS, 0.3, radius * 3.0, 12, 0.35f, 0.25f);
        pillar(t, Material.GRAY_STAINED_GLASS, f(radius * 0.9), 9f, 18);
        pillar(t, Material.ORANGE_STAINED_GLASS, f(radius * 0.6), 6f, 10);
        rays(t.clone().add(0, 0.5, 0), Material.ORANGE_STAINED_GLASS, 18, radius * 1.6, 0.16f, 12);
        sphereBurst(t.clone().add(0, 0.5, 0), Material.NETHERRACK, 12, radius * 1.4, 0.5f, 16);
        sphereBurst(t.clone().add(0, 0.5, 0), Material.MAGMA_BLOCK, 10, radius * 1.2, 0.42f, 16);
        sphereBurst(t.clone().add(0, 0.5, 0), Material.BLACKSTONE, 10, radius * 1.5, 0.36f, 16);
        p(t, "explosion_emitter", 1, 0, 0);
        p(t.clone().add(2, 0, 0), "explosion_emitter", 1, 0, 0);
        p(t.clone().add(-2, 0, 1), "explosion_emitter", 1, 0, 0);
        p(t, "flame", 120, radius * 0.4, 0.3);
        p(t, "lava", 40, radius * 0.4, 0);
        blockParticle(t, Material.NETHERRACK, 60, radius * 0.4);
        for (LivingEntity e : c.enemies(t, radius)) {
            c.hit(e, dmg);
            e.setFireTicks(120);
            c.pushAway(e, t, 1.3, 0.7);
        }
    }

    // ================================================================================== starfall

    private static void starfall(SkillContext c) {
        Location t = c.aim(26);
        int stars = c.count(7, 0.5, 14);
        double dmg = c.scale(6, 1.5);
        sound(c.loc(), "block.amethyst_block.chime", 1.5f, 1.2f);
        sound(c.loc(), "block.beacon.power_select", 1f, 1.8f);
        waveRing(ground(t), Material.YELLOW_STAINED_GLASS, 6.5, 6.5, 4 * 10, 0.12f, 0.08f);
        waveRing(ground(t), Material.WHITE_STAINED_GLASS, 0.5, 6.5, 12, 0.1f, 0.06f);
        c.loop(4, 10, i -> {
            ring(t.clone().add(0, 0.2, 0), 6.5, 40, l -> p(l, "end_rod", 1, 0.0, 0.0));
            return true;
        });
        for (int s = 0; s < stars; s++) {
            c.later(4 + s * 4L, () -> dropStar(c, t, dmg));
        }
    }

    private static void dropStar(SkillContext c, Location center, double dmg) {
        double ang = rng().nextDouble(Math.PI * 2);
        double dist = Math.sqrt(rng().nextDouble()) * 5.5;
        Location land = ground(center.clone().add(Math.cos(ang) * dist, 2, Math.sin(ang) * dist));
        Location from = land.clone().add(rng().nextDouble(-3, 3), 18, rng().nextDouble(-3, 3));
        ItemDisplay star = item(from, Material.NETHER_STAR, 1.7, 30);
        glow(star, 0xFFE066);
        waveRing(land, Material.YELLOW_STAINED_GLASS, 2.4, 0.6, 8, 0.14f, 0.1f);
        Location cur = from.clone();
        Vector step = land.toVector().subtract(from.toVector()).multiply(1.0 / 8.0);
        sound(from, "entity.firework_rocket.launch", 0.8f, 1.6f);
        c.loop(1, 8, i -> {
            cur.add(step);
            move(star, cur);
            applyItem(star, 1, v3(1.7f, 1.7f, 1.7f), rotY(i * 0.8).rotateZ(f(i * 0.3)), v3(0, 0, 0));
            trail(cur.clone().subtract(step.clone().multiply(0.5)), Material.YELLOW_STAINED_GLASS, 0.5f, 8);
            trail(cur.clone().subtract(step.clone().multiply(1.0)), Material.WHITE_STAINED_GLASS, 0.3f, 6);
            p(cur, "end_rod", 4, 0.15, 0.02);
            dust2(cur, 0xFFE066, 0xFF8800, 1.4f, 6, 0.2);
            if (i == 7) {
                kill(star);
                starImpact(c, land, dmg);
            }
            return true;
        });
    }

    private static void starImpact(SkillContext c, Location land, double dmg) {
        sound(land, "entity.firework_rocket.blast", 1.2f, 1.1f);
        sound(land, "block.amethyst_block.chime", 1.5f, 1.8f);
        flash(land.clone().add(0, 0.6, 0), Material.WHITE_CONCRETE, 2.2f, 7);
        waveRing(land, Material.YELLOW_STAINED_GLASS, 0.3, 2.8, 7, 0.22f, 0.15f);
        rays(land.clone().add(0, 0.4, 0), Material.YELLOW_STAINED_GLASS, 9, 2.4, 0.08f, 8);
        sphereBurst(land.clone().add(0, 0.4, 0), Material.GOLD_BLOCK, 6, 1.9, 0.22f, 9);
        sphereBurst(land.clone().add(0, 0.4, 0), Material.YELLOW_STAINED_GLASS, 7, 2.3, 0.2f, 9);
        p(land, "firework", 25, 0.4, 0.15);
        p(land, "flash", 1, 0, 0);
        for (LivingEntity e : c.enemies(land, 2.6)) {
            c.hit(e, dmg);
            c.pushAway(e, land, 0.5, 0.4);
        }
    }
}
