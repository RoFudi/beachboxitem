package com.beachbox.item.skill;

import com.beachbox.item.skill.Fx.Orb;
import com.beachbox.item.util.Mobs;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;

import static com.beachbox.item.skill.Fx.*;

/** Buffs, healing, shields, crowd control and area control. */
final class SupportSkills {

    private SupportSkills() {
    }

    static void register(SkillRegistry r) {
        r.add("healing_aura", "Healing Aura", Material.GLISTERING_MELON_SLICE, 14, 30, "Heals you and your allies with a wave of life energy.", SupportSkills::healingAura);
        r.add("berserk", "Berserk", Material.NETHERITE_AXE, 20, 30, "Fly into a rage: more strength, more speed.", SupportSkills::berserk);
        r.add("stone_shield", "Stone Shield", Material.STONE_BRICKS, 18, 30, "Stone plates orbit you, absorbing damage.", SupportSkills::stoneShield);
        r.add("holy_nova", "Holy Nova", Material.TOTEM_OF_UNDYING, 16, 35, "A burst of holy light heals allies and smites enemies.", SupportSkills::holyNova);
        r.add("phoenix_rise", "Phoenix Rise", Material.BLAZE_ROD, 30, 50, "Rise on flaming wings, healing yourself and scorching foes.", SupportSkills::phoenixRise);
        r.add("chrono_freeze", "Chrono Freeze", Material.CLOCK, 22, 40, "Stops time around you, freezing enemies in place.", SupportSkills::chronoFreeze);
        r.add("void_rift", "Void Rift", Material.ENDER_EYE, 24, 40, "Opens a rift that drags enemies in before collapsing.", SupportSkills::voidRift);
    }

    // ============================================================================= healing aura

    private static void healingAura(SkillContext c) {
        Location o = c.loc();
        double radius = c.scale(6, 0.2);
        double heal = c.scale(6, 1.2);
        sound(o, "block.beacon.power_select", 1.2f, 1.4f);
        sound(o, "entity.player.levelup", 0.8f, 1.5f);
        sound(o, "block.amethyst_block.chime", 1f, 1.8f);
        flash(o.clone().add(0, 1, 0), Material.LIME_STAINED_GLASS, 2.4f, 8);
        waveRing(o, Material.LIME_STAINED_GLASS, 0.3, radius, 10, 0.35f, 0.2f);
        c.later(3, () -> waveRing(o, Material.GREEN_STAINED_GLASS, 0.3, radius * 0.85, 10, 0.25f, 0.15f));
        c.later(6, () -> waveRing(o, Material.WHITE_STAINED_GLASS, 0.3, radius * 0.7, 10, 0.15f, 0.1f));
        pillar(o, Material.LIME_STAINED_GLASS, 1.8f, 4.5f, 22);
        ItemDisplay apple = item(o.clone().add(0, 2.7, 0), Material.GOLDEN_APPLE, 1.1, 52);
        glow(apple, 0xFFE066);
        for (Player a : c.allies(o, radius)) {
            c.heal(a, heal);
            c.effect(a, "regeneration", 100, 1);
            Location al = a.getLocation();
            pillar(al, Material.LIME_STAINED_GLASS, 0.9f, 2.8f, 16);
            flash(al.clone().add(0, 1, 0), Material.WHITE_STAINED_GLASS, 1.2f, 6);
            p(al.clone().add(0, 1, 0), "heart", 6, 0.4, 0.5, 0.4, 0);
        }
        c.loop(1, 30, t -> {
            Location base = c.loc();
            for (int k = 0; k < 3; k++) {
                double ang = t * 0.5 + k * Math.PI * 2 / 3;
                double h = (t / 30.0) * 2.8;
                Location l = base.clone().add(Math.cos(ang) * 1.2, h, Math.sin(ang) * 1.2);
                trail(l, k == 0 ? Material.LIME_STAINED_GLASS : Material.GREEN_STAINED_GLASS, 0.28f, 8);
                p(l, "happy_villager", 1, 0, 0);
                dust(l, 0x7CFC9A, 1.2f, 2, 0.05);
            }
            move(apple, base.clone().add(0, 2.5 + Math.sin(t * 0.3) * 0.15, 0));
            applyItem(apple, 1, v3(1.1f, 1.1f, 1.1f), rotY(t * 0.25), v3(0, 0, 0));
            return true;
        });
    }

    // ================================================================================== berserk

    private static void berserk(SkillContext c) {
        Player pl = c.player;
        Location o = c.loc().add(0, 1, 0);
        int dur = (int) (20 * Math.min(30, c.scale(8, 1.5)));
        int strength = Math.min(3, c.level / 2);
        c.effect(pl, "strength", dur, strength);
        c.effect(pl, "speed", dur, c.level >= 4 ? 1 : 0);
        c.effect(pl, "resistance", dur, 0);
        sound(o, "entity.ravager.roar", 1.4f, 0.8f);
        sound(o, "entity.iron_golem.damage", 1f, 0.5f);
        sound(o, "entity.wither.spawn", 0.4f, 1.6f);
        flash(o, Material.RED_STAINED_GLASS, 3.0f, 9);
        waveRing(c.loc(), Material.RED_STAINED_GLASS, 0.4, 5.5, 9, 0.5f, 0.3f);
        waveRing(c.loc(), Material.ORANGE_STAINED_GLASS, 0.3, 4.0, 8, 0.3f, 0.2f);
        pillar(c.loc(), Material.RED_STAINED_GLASS, 1.6f, 4.0f, 16);
        rays(o, Material.RED_STAINED_GLASS, 12, 2.8, 0.1f, 10);
        sphereBurst(o, Material.RED_CONCRETE, 14, 2.6, 0.25f, 12);
        ItemDisplay axe = item(o.clone().add(0, 1.5, 0), Material.NETHERITE_AXE, 1.4, 34);
        glow(axe, 0xFF2222);
        c.loop(1, 30, t -> {
            Location b = c.loc().add(0, 1, 0);
            for (int k = 0; k < 2; k++) {
                double ang = t * 0.5 + k * Math.PI;
                trail(b.clone().add(Math.cos(ang) * 0.7, -0.9 + (t % 10) * 0.2, Math.sin(ang) * 0.7),
                        k == 0 ? Material.RED_STAINED_GLASS : Material.ORANGE_STAINED_GLASS, 0.32f, 8);
            }
            if (t % 10 == 0) waveRing(c.loc(), Material.RED_STAINED_GLASS, 0.4, 2.8, 6, 0.15f, 0.1f);
            p(b, "angry_villager", 1, 0.4, 0.5, 0.4, 0);
            p(b, "flame", 4, 0.35, 0.6, 0.35, 0.02);
            move(axe, b.clone().add(0, 1.5 + Math.sin(t * 0.5) * 0.1, 0));
            applyItem(axe, 1, v3(1.4f, 1.4f, 1.4f), rotZ(t * 0.45).rotateY(f(t * 0.3)), v3(0, 0, 0));
            return true;
        });
    }

    // ============================================================================ stone shield

    private static void stoneShield(SkillContext c) {
        Player pl = c.player;
        int n = 5;
        int dur = (int) Math.min(400, 20 * c.scale(8, 1));
        c.effect(pl, "absorption", dur, Math.min(4, c.level / 2 + 1));
        c.effect(pl, "resistance", dur, 0);
        sound(c.loc(), "block.stone.place", 1.4f, 0.6f);
        sound(c.loc(), "item.shield.block", 1.2f, 0.8f);
        sound(c.loc(), "block.anvil.land", 0.6f, 1.2f);
        waveRing(c.loc(), Material.LIGHT_GRAY_STAINED_GLASS, 0.3, 3.2, 8, 0.3f, 0.2f);
        waveRing(c.loc(), Material.GRAY_STAINED_GLASS, 1.7, 1.7, 24, 0.1f, 0.06f);
        sphereBurst(c.loc().add(0, 1, 0), Material.STONE_BRICKS, 8, 1.8, 0.22f, 10);
        BlockDisplay[] plates = new BlockDisplay[n];
        for (int i = 0; i < n; i++) {
            plates[i] = block(c.loc().add(0, 1, 0),
                    (i % 2 == 0 ? Material.STONE_BRICKS : Material.MOSSY_STONE_BRICKS).createBlockData(),
                    blockTf(v3(1.0f, 1.3f, 0.3f), new Quaternionf(), v3(0, 0, 0)), dur);
        }
        c.loop(1, dur, t -> {
            if (!pl.isOnline() || pl.isDead()) return false;
            Location b = c.loc().add(0, 1.0, 0);
            double a0 = t * 0.16;
            for (int i = 0; i < n; i++) {
                double ang = a0 + i * Math.PI * 2 / n;
                Location l = b.clone().add(Math.cos(ang) * 1.7, Math.sin(t * 0.1 + i) * 0.12, Math.sin(ang) * 1.7);
                move(plates[i], l);
                applyBlock(plates[i], 1, v3(1.0f, 1.3f, 0.3f), rotY(Math.PI / 2 - ang), v3(0, 0, 0));
                if (t % 3 == 0) {
                    double mid = ang + Math.PI / n;
                    trail(b.clone().add(Math.cos(mid) * 1.7, 0.1, Math.sin(mid) * 1.7), Material.LIGHT_GRAY_STAINED_GLASS, 0.22f, 6);
                }
                if (t % 8 == 0) dust(l, 0x9A9A9A, 1.1f, 2, 0.2);
            }
            return true;
        });
        c.later(dur, () -> {
            Location b = c.loc().add(0, 1, 0);
            sphereBurst(b, Material.STONE_BRICKS, 12, 2.2, 0.25f, 12);
            waveRing(c.loc(), Material.LIGHT_GRAY_STAINED_GLASS, 0.5, 2.8, 6, 0.2f, 0.12f);
            sound(b, "block.stone.break", 1.4f, 0.7f);
        });
    }

    // ================================================================================ holy nova

    private static void holyNova(SkillContext c) {
        Location o = c.loc();
        double radius = c.scale(7, 0.25);
        double dmg = c.scale(5, 1.5);
        double heal = c.scale(5, 1.2);
        sound(o, "block.beacon.activate", 1.6f, 1.4f);
        sound(o, "item.totem.use", 0.7f, 1.4f);
        sound(o, "entity.player.levelup", 1f, 1.2f);
        sound(o, "block.amethyst_block.resonate", 1f, 1.6f);
        pillar(o, Material.WHITE_STAINED_GLASS, 0.9f, 40f, 24);
        pillar(o, Material.YELLOW_STAINED_GLASS, 2.0f, 40f, 20);
        flash(o.clone().add(0, 1, 0), Material.WHITE_CONCRETE, 3.6f, 9);
        flash(o.clone().add(0, 1, 0), Material.YELLOW_STAINED_GLASS, 5.0f, 12);
        waveRing(o, Material.YELLOW_STAINED_GLASS, 0.4, radius, 10, 0.45f, 0.3f);
        c.later(3, () -> waveRing(o, Material.WHITE_STAINED_GLASS, 0.3, radius * 0.85, 9, 0.3f, 0.2f));
        c.later(6, () -> waveRing(o, Material.YELLOW_STAINED_GLASS, 0.3, radius * 0.65, 8, 0.2f, 0.15f));
        ringFacing(o.clone().add(0, 2.9, 0), new Vector(0, 1, 0), Material.YELLOW_STAINED_GLASS, 0.9, 0.9, 26, 0.1f, 0.06f, 18);
        rays(o.clone().add(0, 1, 0), Material.YELLOW_STAINED_GLASS, 14, radius * 0.7, 0.1f, 12);
        sphereBurst(o.clone().add(0, 1, 0), Material.GOLD_BLOCK, 10, radius * 0.6, 0.22f, 12);
        ItemDisplay totem = item(o.clone().add(0, 2.2, 0), Material.TOTEM_OF_UNDYING, 1.6, 30);
        glow(totem, 0xFFE27A);
        animateItem(totem, 26, v3(2.2f, 2.2f, 2.2f), rotY(Math.PI * 4), v3(0, 1.2f, 0));
        p(o.clone().add(0, 1, 0), "totem_of_undying", 40, 0.6, 1.0, 0.6, 0.4);
        p(o.clone().add(0, 1, 0), "glow", 30, 1.0, 1.0, 1.0, 0.1);
        c.loop(1, 12, i -> {
            double rad = radius * (i + 1) / 12;
            ring(o.clone().add(0, 0.2, 0), rad, (int) Math.max(14, rad * 6), l -> {
                dust(l, 0xFFE27A, 1.4f, 1, 0.05);
                p(l, "end_rod", 1, 0.03, 0.0);
            });
            for (int k = 0; k < 2; k++) {
                double a = i * 0.9 + k * Math.PI;
                trail(o.clone().add(Math.cos(a) * 1.2, i * 0.25, Math.sin(a) * 1.2), Material.YELLOW_STAINED_GLASS, 0.3f, 9);
            }
            return true;
        });
        for (Player a : c.allies(o, radius)) {
            c.heal(a, heal);
            pillar(a.getLocation(), Material.YELLOW_STAINED_GLASS, 0.9f, 3f, 16);
            p(a.getLocation().add(0, 1, 0), "heart", 6, 0.4, 0.5, 0.4, 0);
        }
        for (LivingEntity e : c.enemies(o, radius)) {
            c.hit(e, Mobs.isUndead(e) ? dmg * 2 : dmg);
            c.pushAway(e, o, 0.5, 0.3);
            flash(SkillContext.center(e), Material.WHITE_CONCRETE, 1.6f, 6);
            p(SkillContext.center(e), "end_rod", 15, 0.3, 0.1);
        }
    }

    // ============================================================================= phoenix rise

    private static void phoenixRise(SkillContext c) {
        Player pl = c.player;
        Location o = c.loc();
        double heal = c.scale(8, 1.5);
        double dmg = c.scale(4, 1.0);
        c.heal(pl, heal);
        c.effect(pl, "fire_resistance", 160, 0);
        c.effect(pl, "regeneration", 80, 1);
        pl.setVelocity(new Vector(0, 0.75, 0));
        pl.setFallDistance(0);
        sound(o, "entity.blaze.shoot", 1.3f, 0.6f);
        sound(o, "item.totem.use", 0.8f, 1.2f);
        sound(o, "entity.ender_dragon.flap", 1.2f, 0.9f);
        sound(o, "entity.generic.burn", 0.8f, 0.7f);
        flash(o.clone().add(0, 1, 0), Material.ORANGE_STAINED_GLASS, 3.4f, 9);
        flash(o.clone().add(0, 1, 0), Material.WHITE_CONCRETE, 1.8f, 6);
        waveRing(o, Material.ORANGE_STAINED_GLASS, 0.4, 5, 9, 0.5f, 0.3f);
        waveRing(o, Material.RED_STAINED_GLASS, 0.3, 3.8, 8, 0.3f, 0.2f);
        pillar(o, Material.ORANGE_STAINED_GLASS, 1.8f, 6f, 20);
        pillar(o, Material.YELLOW_STAINED_GLASS, 0.8f, 6f, 16);
        rays(o.clone().add(0, 1, 0), Material.ORANGE_STAINED_GLASS, 12, 3.0, 0.1f, 11);
        sphereBurst(o.clone().add(0, 1, 0), Material.ORANGE_CONCRETE, 12, 2.6, 0.24f, 12);
        p(o.clone().add(0, 1, 0), "lava", 30, 1.0, 0);
        for (LivingEntity e : c.enemies(o, 4.5)) {
            c.hit(e, dmg);
            e.setFireTicks(100);
            c.pushAway(e, o, 1.0, 0.5);
        }
        int feathers = 7;
        ItemDisplay[][] wings = new ItemDisplay[2][feathers];
        for (int s = 0; s < 2; s++) {
            for (int k = 0; k < feathers; k++) {
                wings[s][k] = item(o.clone().add(0, 1.1, 0), Material.BLAZE_ROD, 1.6, 54);
                glow(wings[s][k], k % 2 == 0 ? 0xFF7A00 : 0xFFC400);
            }
        }
        c.loop(1, 44, t -> {
            Location b = c.loc().add(0, 1.1, 0);
            double yaw = Math.toRadians(c.player.getLocation().getYaw());
            Vector fwd = new Vector(-Math.sin(yaw), 0, Math.cos(yaw));
            Vector right = new Vector(Math.cos(yaw), 0, Math.sin(yaw));
            double flap = Math.sin(t * 0.35) * 0.4 + 0.55;
            for (int s = 0; s < 2; s++) {
                double side = s == 0 ? -1 : 1;
                Location shoulder = b.clone().subtract(fwd.clone().multiply(0.25)).add(right.clone().multiply(side * 0.3));
                for (int k = 0; k < feathers; k++) {
                    double len = 0.55 + k * 0.42;
                    double phi = flap * (1 - k * 0.08) + k * 0.25;
                    Location l = shoulder.clone()
                            .add(right.clone().multiply(side * Math.cos(phi) * len))
                            .add(0, Math.sin(phi) * len, 0)
                            .subtract(fwd.clone().multiply(0.2 + k * 0.05));
                    move(wings[s][k], l);
                    applyItem(wings[s][k], 1, v3(1.6f, 1.6f, 1.6f), rotY(-yaw).rotateZ(f(side * (phi + 0.8))), v3(0, 0, 0));
                    if (k >= feathers - 3) {
                        trail(l, k % 2 == 0 ? Material.ORANGE_STAINED_GLASS : Material.YELLOW_STAINED_GLASS, 0.3f, 8);
                        dust2(l, 0xFFAA00, 0xFF2200, 1.2f, 2, 0.05);
                        p(l, "flame", 1, 0.05, 0.01);
                    }
                }
            }
            if (t % 8 == 0) waveRing(c.loc(), Material.ORANGE_STAINED_GLASS, 0.4, 2.4, 6, 0.15f, 0.1f);
            if (t % 5 == 0) p(b, "lava", 1, 0.3, 0);
            return true;
        });
    }

    // ============================================================================ chrono freeze

    private static void chronoFreeze(SkillContext c) {
        Location o = c.loc();
        double radius = c.scale(7, 0.3);
        int ticks = (int) (20 * Math.min(6, c.scale(2.5, 0.4)));
        double dmg = c.scale(2, 0.5);
        sound(o, "block.beacon.deactivate", 1.5f, 0.6f);
        sound(o, "block.respawn_anchor.deplete", 1.2f, 0.7f);
        sound(o, "block.bell.use", 1f, 0.5f);
        flash(o.clone().add(0, 1, 0), Material.LIGHT_BLUE_STAINED_GLASS, 3.0f, 9);
        waveRing(o, Material.LIGHT_BLUE_STAINED_GLASS, 0.4, radius, 10, 0.4f, 0.2f);
        waveRing(o, Material.CYAN_STAINED_GLASS, 0.3, radius * 0.8, 9, 0.25f, 0.15f);
        waveRing(o, Material.WHITE_STAINED_GLASS, radius, radius, 28, 0.12f, 0.08f);

        // the time disc above the caster: a ring, twelve hour marks and two spinning hands
        Location center = o.clone().add(0, 2.8, 0);
        ringFacing(center, new Vector(0, 1, 0), Material.WHITE_STAINED_GLASS, 2.3, 2.3, 30, 0.14f, 0.1f, 28);
        for (int h = 0; h < 12; h++) {
            double a = h * Math.PI / 6;
            block(center.clone().add(Math.cos(a) * 2.3, 0, Math.sin(a) * 2.3), (h % 3 == 0 ? Material.YELLOW_STAINED_GLASS : Material.WHITE_CONCRETE).createBlockData(),
                    blockTf(v3(h % 3 == 0 ? 0.3f : 0.18f, 0.18f, h % 3 == 0 ? 0.3f : 0.18f), rotY(-a), v3(0, 0, 0)), 30);
        }
        BlockDisplay minute = rawBlock(center, Material.LIGHT_BLUE_STAINED_GLASS.createBlockData(), beamTf(rotY(0), 0.1f, 2.0f), 36);
        BlockDisplay hour = rawBlock(center, Material.WHITE_CONCRETE.createBlockData(), beamTf(rotY(0), 0.14f, 1.3f), 36);
        c.loop(1, 30, i -> {
            Location cc = c.loc().add(0, 2.8, 0);
            move(minute, cc);
            move(hour, cc);
            apply(minute, 1, beamTf(rotY(-i * 0.5), 0.1f, 2.0f));
            apply(hour, 1, beamTf(rotY(-i * 0.04 + 1.0), 0.14f, 1.3f));
            if (i % 3 == 0) {
                double a = -i * 0.5;
                p(cc.clone().add(Math.sin(a) * 2.0, 0, Math.cos(a) * 2.0), "end_rod", 2, 0.05, 0.0);
            }
            return true;
        });
        c.later(30, () -> {
            kill(minute);
            kill(hour);
        });
        c.loop(1, 8, i -> {
            double rad = radius * (i + 1) / 8;
            ring(o.clone().add(0, 0.3, 0), rad, (int) Math.max(14, rad * 6), l -> {
                p(l, "end_rod", 1, 0.03, 0.0);
                p(l, "enchant", 2, 0.2, 0.3);
            });
            return true;
        });
        for (LivingEntity e : c.enemies(o, radius)) {
            c.hit(e, dmg);
            c.effect(e, "slowness", ticks, 6);
            c.effect(e, "jump_boost", ticks, 200);
            c.effect(e, "weakness", ticks, 1);
            flash(SkillContext.center(e), Material.LIGHT_BLUE_STAINED_GLASS, 1.8f, 7);
            waveRing(e.getLocation(), Material.LIGHT_BLUE_STAINED_GLASS, 1.6, 0.8, 8, 0.12f, 0.08f);
            ItemDisplay mark = item(SkillContext.center(e).add(0, 1.0, 0), Material.CLOCK, 0.9, ticks + 6);
            glow(mark, 0x88DDFF);
            c.loop(2, Math.max(1, ticks / 2), i -> {
                if (!e.isValid() || e.isDead()) {
                    kill(mark);
                    return false;
                }
                Location ctr = SkillContext.center(e).add(0, e.getHeight() / 2 + 0.6, 0);
                move(mark, ctr);
                applyItem(mark, 2, v3(0.9f, 0.9f, 0.9f), rotZ(-i * 0.9), v3(0, 0, 0));
                p(SkillContext.center(e), "enchant", 3, 0.4, 0.5);
                if (i % 3 == 0) trail(SkillContext.center(e).add(rng().nextDouble(-0.4, 0.4), rng().nextDouble(-0.6, 0.6), rng().nextDouble(-0.4, 0.4)), Material.LIGHT_BLUE_STAINED_GLASS, 0.22f, 8);
                e.setVelocity(new Vector(0, Math.min(0, e.getVelocity().getY()), 0));
                return true;
            });
        }
    }

    // ================================================================================== void rift

    private static void voidRift(SkillContext c) {
        Location t = ground(c.aim(14)).add(0, 1.6, 0);
        int dur = 70;
        double radius = 8;
        double dmg = c.scale(3, 0.8);
        sound(t, "block.end_portal.spawn", 0.8f, 0.6f);
        sound(t, "entity.enderman.stare", 1f, 0.6f);
        sound(t, "block.portal.trigger", 0.6f, 0.5f);
        Orb core = orb(t, Material.BLACK_CONCRETE, Material.PURPLE_STAINED_GLASS, 2.4f, dur + 8);
        ItemDisplay eye = item(t, Material.ENDER_EYE, 1.3, dur + 8);
        glow(eye, 0xAA55FF);
        flash(t, Material.PURPLE_STAINED_GLASS, 4.0f, 10);
        ringFacing(t, new Vector(0, 1, 0), Material.PURPLE_STAINED_GLASS, radius, 1.2, 14, 0.18f, 0.1f, 32);
        int n = 14;
        BlockDisplay[] cubes = new BlockDisplay[n];
        for (int k = 0; k < n; k++) {
            cubes[k] = block(t, (k % 2 == 0 ? Material.OBSIDIAN : Material.PURPLE_STAINED_GLASS).createBlockData(),
                    blockTf(v3(0.4f, 0.4f, 0.4f), new Quaternionf(), v3(0, 0, 0)), dur + 6);
        }
        c.loop(1, dur, i -> {
            core.move(t);
            core.spin(i);
            applyItem(eye, 1, v3(1.3f, 1.3f, 1.3f), rotY(i * 0.2), v3(0, 0, 0));
            for (int k = 0; k < n; k++) {
                boolean inner = k % 2 == 0;
                double ang = i * (inner ? 0.32 : -0.22) + k * Math.PI * 2 / (n / 2.0);
                double rad = (inner ? 1.9 : 3.0) + 0.25 * Math.sin(i * 0.2 + k);
                double tilt = inner ? 0.25 : -0.35;
                Location l = t.clone().add(Math.cos(ang) * rad, Math.sin(ang) * rad * tilt, Math.sin(ang) * rad);
                move(cubes[k], l);
                if (i % 2 == 0) applyBlock(cubes[k], 2, v3(0.4f, 0.4f, 0.4f), euler(i * 0.3 + k, i * 0.4, 0), v3(0, 0, 0));
                if (i % 3 == 0) trail(l, inner ? Material.PURPLE_STAINED_GLASS : Material.MAGENTA_STAINED_GLASS, 0.25f, 6);
            }
            p(t, "portal", 10, 2.5, 2.5, 2.5, 0.1);
            p(t, "reverse_portal", 4, 1.2, 1.2, 1.2, 0.05);
            dust2(t.clone().add(rng().nextDouble(-2.5, 2.5), rng().nextDouble(-2, 2), rng().nextDouble(-2.5, 2.5)), 0x8A2BE2, 0x000000, 1.5f, 4, 0.2);
            if (i % 10 == 0) {
                ringFacing(t, new Vector(0, 1, 0), Material.PURPLE_STAINED_GLASS, radius, 1.0, 9, 0.12f, 0.08f, 30);
                ringFacing(t, new Vector(rng().nextDouble(-1, 1), rng().nextDouble(0.2, 1), rng().nextDouble(-1, 1)), Material.MAGENTA_STAINED_GLASS, 5.0, 0.8, 9, 0.1f, 0.06f, 24);
            }
            for (LivingEntity e : c.enemies(t, radius)) {
                Vector pull = t.toVector().subtract(SkillContext.center(e).toVector());
                double dist = pull.length();
                if (dist < 0.3) continue;
                pull.normalize().multiply(Math.min(0.55, 0.15 + 0.6 / (dist + 1)));
                e.setVelocity(e.getVelocity().multiply(0.5).add(pull));
                if (i % 10 == 0 && dist < 5) {
                    c.hit(e, dmg);
                    flash(SkillContext.center(e), Material.PURPLE_STAINED_GLASS, 1.2f, 5);
                }
            }
            if (i % 12 == 0) sound(t, "block.portal.ambient", 0.8f, 0.6f);
            if (i == dur - 1) {
                sound(t, "entity.generic.explode", 1.5f, 0.6f);
                sound(t, "entity.enderman.teleport", 1.5f, 0.5f);
                sound(t, "entity.warden.sonic_boom", 0.8f, 0.6f);
                flash(t, Material.WHITE_CONCRETE, 4.5f, 8);
                flash(t, Material.PURPLE_STAINED_GLASS, 7.0f, 12);
                waveRing(ground(t), Material.PURPLE_STAINED_GLASS, 0.5, radius * 1.3, 9, 0.5f, 0.3f);
                ringFacing(t, new Vector(0, 1, 0), Material.MAGENTA_STAINED_GLASS, 0.5, radius * 1.1, 9, 0.35f, 0.2f, 32);
                rays(t, Material.PURPLE_STAINED_GLASS, 20, 6.0, 0.14f, 12);
                sphereBurst(t, Material.OBSIDIAN, 14, 4.5, 0.4f, 12);
                p(t, "explosion_emitter", 1, 0, 0);
                p(t, "dragon_breath", 60, 1.5, 1.5, 1.5, 0.15);
                for (LivingEntity e : c.enemies(t, radius)) {
                    c.hit(e, dmg * 3);
                    c.pushAway(e, t, 1.2, 0.5);
                }
                core.kill();
                kill(eye);
                for (BlockDisplay cube : cubes) kill(cube);
            }
            return true;
        });
    }
}
