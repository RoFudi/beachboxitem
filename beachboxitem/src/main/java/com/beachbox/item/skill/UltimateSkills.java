package com.beachbox.item.skill;

import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static com.beachbox.item.skill.Fx.*;

/**
 * Ultimate skills. Currently: <b>Ten Rings</b> - the strongest skill (75 mana).
 *
 * <pre>
 *  0.0s  sigil   a golden seal spreads under the caster, ten light pillars rise, ten rings appear on the forearms
 *  0.9s  orbit   the rings leave the arms and spiral around the caster like a golden gyroscope, rings rise like steam
 *  2.2s  barrage the rings fly out one after another, hunt every enemy and bind it with a spinning shackle
 *  3.7s  barrel  ten rings line up in front of the caster like a cannon barrel while a sun charges at the muzzle
 *  4.9s  blast   the barrel bursts forward and a huge energy beam with a ring tunnel and a double helix is fired
 * </pre>
 * Items carrying the skill also play a ring animation on every swing ({@link #swing}) and on every melee hit
 * ({@link #strike}).
 */
public final class UltimateSkills {

    /** Skill id, used by the listeners to detect the swing / hit animations. */
    public static final String TEN_RINGS = "ten_rings";

    private static final Material GOLD = Material.GOLD_BLOCK;
    private static final Material GLYPH = Material.GLOWSTONE;
    private static final Material AMBER = Material.ORANGE_STAINED_GLASS;
    private static final Material SUN = Material.YELLOW_STAINED_GLASS;
    private static final Material WHITE = Material.WHITE_CONCRETE;
    private static final Material FLASH = Material.WHITE_STAINED_GLASS;
    private static final Vector UP = new Vector(0, 1, 0);

    private UltimateSkills() {
    }

    static void register(SkillRegistry r) {
        r.add("ten_rings", "Ten Rings", Material.GOLD_BLOCK, 30, 75,
                "Ten legendary rings spiral around you, bind every enemy and line up into a cannon that fires a devastating energy beam.",
                UltimateSkills::tenRings);
    }

    private static void tenRings(SkillContext c) {
        new Cast(c).start();
    }

    private static Vector unit(Vector v) {
        Vector c = v.clone();
        if (c.lengthSquared() < 1.0E-6) return new Vector(0, 0, 1);
        return c.normalize();
    }

    // ============================================================================================ ring

    /**
     * A band of block display segments (gold with glowstone glyphs, optionally with an amber halo).
     * All segments sit at the ring centre and are placed by their transformation translation, so a ring can spin
     * without teleporting anything and moves by teleporting the segments together.
     */
    private static final class Ring {
        private final int n;
        private final BlockDisplay[] core;
        private final BlockDisplay[] halo;
        private final Location center;
        private final Vector3f[] off;
        private final Quaternionf[] rot;
        private final Transformation[] coreTf;
        private final Transformation[] haloTf;
        private final float band;
        private final float thick;
        private Vector normal;

        Ring(Location at, Vector normal, double radius, int n, boolean withHalo, float band, float thick, int life) {
            this.n = n;
            this.band = band;
            this.thick = thick;
            this.center = at.clone();
            this.normal = unit(normal);
            this.off = new Vector3f[n];
            this.rot = new Quaternionf[n];
            this.coreTf = new Transformation[n];
            this.haloTf = new Transformation[n];
            this.core = new BlockDisplay[n];
            this.halo = withHalo ? new BlockDisplay[n] : null;
            layout(radius, 0);
            for (int i = 0; i < n; i++) {
                Transformation tiny = blockTf(v3(0.02f, 0.02f, 0.02f), rot[i], off[i]);
                core[i] = rawBlock(center, (i % 3 == 0 ? GLYPH : GOLD).createBlockData(), tiny, life);
                if (halo != null) halo[i] = rawBlock(center, AMBER.createBlockData(), tiny, life);
            }
        }

        private void layout(double radius, double spin) {
            Quaternionf q = align(normal);
            float len = (float) (Math.PI * 2 * radius / n * 1.35);
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2 * i / n + spin;
                off[i] = new Vector3f((float) (Math.cos(a) * radius), (float) (Math.sin(a) * radius), 0).rotate(q);
                rot[i] = new Quaternionf(q).mul(new Quaternionf().rotateZ((float) (a + Math.PI / 2)));
                boolean glyph = i % 3 == 0;
                coreTf[i] = blockTf(v3(glyph ? len * 0.85f : len, glyph ? band * 1.6f : band, glyph ? thick * 1.6f : thick), rot[i], off[i]);
                if (halo != null) haloTf[i] = blockTf(v3(len * 1.1f, band * 2.0f, thick * 1.9f), rot[i], off[i]);
            }
        }

        void update(Location to, Vector nrm, double radius, double spin, int interp) {
            boolean moved = to.getWorld() != center.getWorld() || to.distanceSquared(center) > 1.0E-4;
            center.setWorld(to.getWorld());
            center.setX(to.getX());
            center.setY(to.getY());
            center.setZ(to.getZ());
            normal = unit(nrm);
            layout(radius, spin);
            for (int i = 0; i < n; i++) {
                if (moved) {
                    Fx.move(core[i], center);
                    if (halo != null) Fx.move(halo[i], center);
                }
                Fx.apply(core[i], interp, coreTf[i]);
                if (halo != null) Fx.apply(halo[i], interp, haloTf[i]);
            }
        }

        void kill() {
            for (int i = 0; i < n; i++) {
                Fx.kill(core[i]);
                if (halo != null) Fx.kill(halo[i]);
            }
        }
    }

    // ===================================================================================== the cast

    private static final class Cast {
        static final int N = 10;
        static final int T_ORBIT = 18;
        static final int T_LAUNCH = 44;
        static final int T_BARREL = 74;
        static final int T_FIRE = 98;
        static final int T_END = 134;
        static final double ORBIT_R = 3.3;
        static final int LIFE = 190;

        final SkillContext c;
        final Player pl;
        final double ringDmg;
        final double finaleDmg;
        final Location origin;
        final Ring[] rings = new Ring[N];
        final int[] state = new int[N];       // 0 on the arm, 1 orbiting, 2 flying, 3 spent
        final Location[] pos = new Location[N];
        final Vector[] vel = new Vector[N];
        final LivingEntity[] tgt = new LivingEntity[N];
        final int[] flight = new int[N];
        final Set<UUID> shackled = new HashSet<>();
        Ring sigilOuter;
        Ring sigilInner;
        List<LivingEntity> targets = List.of();

        // cannon barrel (locked when it forms)
        final Ring[] barrel = new Ring[8];
        final Location[] barrelAt = new Location[8];
        final double[] barrelR = new double[8];
        Vector aimDir;
        Location aimOrigin;
        Location muzzle;
        final BlockDisplay[] chargeCore = new BlockDisplay[3];
        final BlockDisplay[] chargeShell = new BlockDisplay[3];

        Cast(SkillContext c) {
            this.c = c;
            this.pl = c.player;
            this.ringDmg = c.scale(9, 2.2);
            this.finaleDmg = c.scale(32, 8);
            this.origin = ground(c.loc().add(0, 0.5, 0)).add(0, 0.06, 0);
        }

        // ------------------------------------------------------------------------------- start

        void start() {
            Location o = origin;
            sound(o, "block.beacon.activate", 1.6f, 0.5f);
            sound(o, "entity.evoker.prepare_summon", 1.3f, 0.6f);
            sound(o, "block.respawn_anchor.charge", 1.2f, 0.5f);
            sound(o, "item.trident.thunder", 0.7f, 0.5f);
            flash(o.clone().add(0, 1.2, 0), SUN, 3.4f, 9);
            waveRing(o, SUN, 0.5, 5.8, 12, 0.3f, 0.15f);
            waveRing(o, AMBER, 0.4, 4.2, 10, 0.2f, 0.1f);
            sigilOuter = new Ring(o, UP, 4.9, 24, false, 0.11f, 0.09f, LIFE);
            sigilInner = new Ring(o, UP, 3.0, 18, false, 0.09f, 0.07f, LIFE);
            // ten pillars of light at the edge of the seal
            for (int i = 0; i < N; i++) {
                double a = Math.PI * 2 * i / N;
                Location rp = o.clone().add(Math.cos(a) * 4.9, 0.05, Math.sin(a) * 4.9);
                int delay = i;
                c.later(delay, () -> {
                    pillar(rp, SUN, 0.42f, 10f, 100);
                    pillar(rp, WHITE, 0.14f, 10f, 80);
                    flash(rp.clone().add(0, 0.4, 0), SUN, 1.0f, 5);
                    sound(rp, "block.amethyst_block.chime", 0.7f, 0.6f + delay * 0.08f);
                });
            }
            Location base = c.loc();
            Vector fwd = forward(base);
            for (int i = 0; i < N; i++) {
                pos[i] = arm(i, base, 0);
                rings[i] = new Ring(pos[i], fwd, 0.26, 12, true, 0.07f, 0.1f, LIFE);
            }
            c.loop(1, T_END + 1, this::tick);
        }

        // -------------------------------------------------------------------------------- tick

        boolean tick(int t) {
            if (!pl.isOnline() || pl.isDead()) {
                cleanup();
                return false;
            }
            Location base = c.loc();
            boolean render = (t & 1) == 0;

            if (render && t < T_FIRE + 14) {
                sigilOuter.update(origin, UP, 4.9 + Math.sin(t * 0.2) * 0.06, t * 0.035, 2);
                sigilInner.update(origin, UP, 3.0, -t * 0.06, 2);
            }
            if (t == 10) {
                sound(base, "block.beacon.power_select", 1.3f, 0.7f);
                sound(base, "block.amethyst_block.resonate", 1.4f, 0.5f);
            }
            if (t == T_ORBIT) release(base);
            if (t == T_LAUNCH) acquire();
            if (t >= T_ORBIT - 6 && t < T_LAUNCH + 10 && t % 5 == 0) rise(base);

            for (int i = 0; i < N; i++) ringTick(i, t, base, render);

            if (t >= T_ORBIT + 10 && t < T_LAUNCH + 18 && t % 4 == 0) {
                for (int i = 0; i < N; i++) {
                    int j = (i + 1) % N;
                    if (state[i] == 1 && state[j] == 1) beam(pos[i], pos[j], 0.05f, SUN, 4, true);
                }
            }
            if (t == T_BARREL) barrelForm();
            if (t >= T_BARREL && t < T_FIRE) charge(t, render);
            if (t == T_FIRE) fire();
            aura(t, base);
            if (t == T_END) cleanup();
            return true;
        }

        // ---------------------------------------------------------------------------- positions

        static Vector forward(Location l) {
            double yaw = Math.toRadians(l.getYaw());
            return new Vector(-Math.sin(yaw), 0, Math.cos(yaw));
        }

        Location arm(int i, Location base, int t) {
            double yaw = Math.toRadians(base.getYaw());
            Vector fwd = new Vector(-Math.sin(yaw), 0, Math.cos(yaw));
            Vector right = new Vector(Math.cos(yaw), 0, Math.sin(yaw));
            int side = i < 5 ? -1 : 1;
            int k = i % 5;
            return base.clone().add(0, 1.2 + Math.sin(t * 0.25 + i) * 0.03, 0)
                    .add(right.multiply(side * 0.55))
                    .add(fwd.multiply(0.3 + k * 0.17));
        }

        static Location blend(Location a, Location b, double e) {
            return new Location(a.getWorld(), a.getX() + (b.getX() - a.getX()) * e,
                    a.getY() + (b.getY() - a.getY()) * e, a.getZ() + (b.getZ() - a.getZ()) * e);
        }

        // ----------------------------------------------------------------------------- per ring

        void ringTick(int i, int t, Location base, boolean render) {
            Ring r = rings[i];
            if (r == null || state[i] == 3) return;
            if (state[i] == 0 && t >= T_ORBIT) state[i] = 1;
            if (state[i] == 1 && t >= T_LAUNCH + 2 * i) launch(i);

            Vector fwd = forward(base);
            switch (state[i]) {
                case 0 -> {
                    pos[i] = arm(i, base, t);
                    if (render) {
                        r.update(pos[i], fwd, 0.26 + 0.03 * Math.sin(t * 0.6 + i), t * 0.5, 2);
                        p(pos[i], "end_rod", 1, 0.08, 0.01);
                        dust2(pos[i], 0xFFE27A, 0xFF8800, 1.2f, 2, 0.12);
                    }
                }
                case 1 -> {
                    double s = Math.min(1.0, (t - T_ORBIT) / 22.0);
                    double e = s * s * (3 - 2 * s);
                    double theta = (t - T_ORBIT) * 0.30 + i * Math.PI * 2 / N;
                    double rr = 0.9 + (ORBIT_R - 0.9) * e;
                    double h = 1.2 + (0.5 + i * 0.2 + Math.sin(t * 0.15 + i) * 0.12 - 1.2) * e;
                    Location orbit = base.clone().add(Math.cos(theta) * rr, h, Math.sin(theta) * rr);
                    pos[i] = blend(arm(i, base, t), orbit, e);
                    Vector radial = new Vector(Math.cos(theta), 0, Math.sin(theta));
                    double tilt = (i % 2 == 0 ? 0.55 : -0.55) * e;
                    Vector hoop = radial.multiply(Math.cos(tilt)).add(new Vector(0, Math.sin(tilt), 0));
                    Vector normal = fwd.clone().multiply(1 - e).add(hoop.clone().multiply(e));
                    if (normal.lengthSquared() < 1.0E-4) normal = hoop;
                    if (render) {
                        r.update(pos[i], normal, 0.26 + 0.85 * e, t * 0.4 * (i % 2 == 0 ? 1 : -1), 2);
                        trail(pos[i], i % 2 == 0 ? SUN : AMBER, 0.34f, 8);
                        dust2(pos[i], 0xFFE27A, 0xFF8800, 1.5f, 3, 0.25);
                        p(pos[i], "end_rod", 1, 0.1, 0.01);
                    }
                }
                case 2 -> fly(i, render);
                default -> {
                }
            }
        }

        void launch(int i) {
            state[i] = 2;
            flight[i] = 0;
            if (!targets.isEmpty()) tgt[i] = targets.get(i % targets.size());
            Vector dir;
            if (tgt[i] != null) {
                dir = SkillContext.center(tgt[i]).toVector().subtract(pos[i].toVector());
            } else {
                dir = rotateY(c.dir(), (i - (N - 1) / 2.0) * 0.16);
            }
            if (dir.lengthSquared() < 1.0E-4) dir = c.dir();
            vel[i] = dir.normalize().multiply(1.9);
            flash(pos[i], FLASH, 1.4f, 5);
            sound(pos[i], "item.trident.throw", 1.1f, 0.7f + i * 0.05f);
            sound(pos[i], "entity.firework_rocket.launch", 0.8f, 0.6f + i * 0.04f);
            sound(pos[i], "block.chain.place", 0.8f, 1.2f);
        }

        void fly(int i, boolean render) {
            Ring r = rings[i];
            flight[i]++;
            LivingEntity tg = tgt[i];
            if (tg != null && (!tg.isValid() || tg.isDead())) {
                tg = null;
                tgt[i] = null;
            }
            Vector cur = vel[i].clone().normalize();
            if (tg != null) {
                Vector want = SkillContext.center(tg).toVector().subtract(pos[i].toVector());
                if (want.lengthSquared() > 1.0E-4) cur = cur.multiply(0.62).add(want.normalize().multiply(0.38)).normalize();
            }
            vel[i] = cur.clone().multiply(1.9);
            Location prev = pos[i].clone();
            pos[i].add(vel[i]);
            Vector perp = cur.clone().crossProduct(UP);
            if (perp.lengthSquared() > 1.0E-4) {
                // a short corkscrew right after the launch
                double decay = Math.max(0, 1 - flight[i] / 10.0);
                pos[i].add(perp.normalize().multiply(Math.sin(flight[i] * 1.1 + i) * 0.45 * decay));
            }

            if (render) r.update(pos[i], cur, 0.95 + 0.08 * Math.sin(flight[i] * 0.9 + i), flight[i] * 0.6, 2);
            Vector back = cur.clone().multiply(-1);
            if (prev.distanceSquared(pos[i]) > 0.04) {
                beam(prev, pos[i], 0.24f, AMBER, 7, true);
                beam(prev, pos[i], 0.1f, WHITE, 5, true);
            }
            trail(pos[i].clone().subtract(cur.clone().multiply(0.8)), SUN, 0.5f, 7);
            trail(pos[i].clone().subtract(cur.clone().multiply(1.6)).add(rng().nextDouble(-0.3, 0.3), rng().nextDouble(-0.3, 0.3), rng().nextDouble(-0.3, 0.3)),
                    AMBER, 0.4f, 8);
            stream(pos[i], back, "end_rod", 3, 0.2);
            stream(pos[i], back, "flame", 3, 0.12);
            dust2(pos[i], 0xFFE27A, 0xFF5500, 1.7f, 4, 0.35);

            boolean blocked = !pos[i].getBlock().isPassable();
            boolean touched = !c.enemies(pos[i], 1.5).isEmpty();
            boolean arrived = tg != null && SkillContext.center(tg).distanceSquared(pos[i]) < 4.0;
            int maxFlight = tgt[i] != null ? 32 : 13;
            if (blocked || touched || arrived || flight[i] > maxFlight) {
                Location at = blocked ? pos[i].clone().subtract(vel[i]) : pos[i].clone();
                impact(at, cur);
                r.kill();
                state[i] = 3;
            }
        }

        void impact(Location at, Vector dir) {
            flash(at, FLASH, 2.2f, 6);
            flash(at, SUN, 3.4f, 9);
            ringTravel(at.clone().subtract(dir.clone().multiply(0.6)), dir, new Material[]{GOLD, AMBER}, 0.5, 2.2, 0, 1.6, 0.4, 7, 0.18f, 0.15f, 16);
            ringTravel(at.clone().subtract(dir.clone().multiply(0.2)), dir, new Material[]{SUN}, 0.3, 1.5, 0, 1.0, -0.4, 6, 0.1f, 0.1f, 12);
            rays(at, AMBER, 6, 2.3, 0.08f, 8);
            sphereBurst(at, GOLD, 5, 1.8, 0.2f, 9);
            p(at, "flash", 1, 0, 0);
            p(at, "end_rod", 14, 0.3, 0.2);
            p(at, "flame", 18, 0.35, 0.15);
            sound(at, "entity.generic.explode", 0.9f, 1.3f);
            sound(at, "block.anvil.land", 0.7f, 1.9f);
            sound(at, "block.amethyst_block.break", 1.0f, 0.8f);
            for (LivingEntity e : c.enemies(at, 2.4)) {
                c.hit(e, ringDmg);
                c.pushAway(e, at, 0.4, 0.3);
                if (shackled.add(e.getUniqueId())) shackle(e);
            }
        }

        /** A spinning golden band that clamps around the enemy for two seconds and slows it down. */
        void shackle(LivingEntity e) {
            c.effect(e, "slowness", 50, 2);
            Ring band = new Ring(SkillContext.center(e), new Vector(0.2, 1, 0.12), 0.85, 12, false, 0.1f, 0.12f, 80);
            sound(e.getLocation(), "block.chain.place", 1.0f, 0.8f);
            c.loop(2, 18, k -> {
                if (!e.isValid() || e.isDead()) {
                    band.kill();
                    return false;
                }
                band.update(SkillContext.center(e), new Vector(0.2, 1, 0.12), 0.85 + 0.12 * Math.sin(k * 0.6), k * 0.5, 2);
                if (k == 17) {
                    flash(SkillContext.center(e), SUN, 1.6f, 6);
                    sphereBurst(SkillContext.center(e), GOLD, 5, 1.4, 0.16f, 8);
                    band.kill();
                }
                return true;
            });
        }

        void acquire() {
            targets = c.enemies(c.loc(), 26);
            sound(c.loc(), "block.beacon.power_select", 1.4f, 1.5f);
            sound(c.loc(), "entity.warden.sonic_charge", 1.0f, 1.4f);
        }

        void release(Location base) {
            Location chest = base.clone().add(0, 1.2, 0);
            sound(base, "entity.breeze.wind_burst", 1.6f, 0.6f);
            sound(base, "item.trident.riptide_3", 1.2f, 1.0f);
            sound(base, "entity.ender_dragon.flap", 1.0f, 0.7f);
            sound(base, "block.amethyst_block.resonate", 1.2f, 1.4f);
            flash(chest, FLASH, 3.0f, 8);
            flash(chest, SUN, 5.0f, 11);
            waveRing(origin, GOLD, 0.5, 7.0, 10, 0.4f, 0.25f);
            waveRing(origin, SUN, 0.4, 5.0, 8, 0.25f, 0.15f);
            rays(chest, SUN, 14, 3.6, 0.1f, 10);
            sphereBurst(chest, GOLD, 12, 3.0, 0.22f, 12);
        }

        /** A band of light that rises around the caster, shrinking as it climbs. */
        void rise(Location base) {
            ringTravel(base.clone().add(0, 0.05, 0), UP, new Material[]{GOLD, AMBER}, 2.7, 0.9, 0.1, 3.2, 0.3, 14, 0.12f, 0.09f, 18);
        }

        void aura(int t, Location base) {
            if (t >= T_FIRE + 24 || (t & 1) != 0) return;
            double rr = t < T_ORBIT ? 1.3 : 1.9;
            ring(base.clone().add(0, 0.1 + (t % 20) * 0.1, 0), rr, 16, l -> dust(l, 0xFFC400, 1.3f, 1, 0.03));
            for (int k = 0; k < 2; k++) {
                double a = rng().nextDouble(Math.PI * 2);
                p(base.clone().add(Math.cos(a) * 1.2, rng().nextDouble(0, 2.2), Math.sin(a) * 1.2), "end_rod", 1, 0.02, 0.01);
            }
        }

        // ---------------------------------------------------------------------------- cannon

        /** Re-reads the player's eye and look direction: the cannon always points where the player looks. */
        void trackAim() {
            aimOrigin = c.eye();
            aimDir = c.dir();
            muzzle = aimOrigin.clone().add(aimDir.clone().multiply(2.8));
            for (int k = 0; k < barrel.length; k++) {
                barrelAt[k] = aimOrigin.clone().add(aimDir.clone().multiply(3.6 + k * 1.1));
            }
        }

        void barrelForm() {
            trackAim();
            sound(aimOrigin, "entity.warden.sonic_charge", 1.4f, 0.8f);
            sound(aimOrigin, "block.beacon.ambient", 1.4f, 0.5f);
            sound(aimOrigin, "block.respawn_anchor.charge", 1.2f, 0.6f);
            for (int k = 0; k < barrel.length; k++) {
                int kk = k;
                barrelR[k] = 0.7 + k * 0.14;
                c.later(1 + k, () -> {
                    barrel[kk] = new Ring(barrelAt[kk], aimDir, barrelR[kk], 12, true, 0.1f, 0.12f, 70);
                    flash(barrelAt[kk], SUN, 1.0f, 5);
                    sound(barrelAt[kk], "block.amethyst_block.chime", 1.0f, 0.5f + kk * 0.12f);
                });
            }
            for (int j = 0; j < 3; j++) {
                Transformation tiny = blockTf(v3(0.1f, 0.1f, 0.1f), new Quaternionf(), v3(0, 0, 0));
                chargeCore[j] = rawBlock(muzzle, WHITE.createBlockData(), tiny, 70);
                chargeShell[j] = rawBlock(muzzle, SUN.createBlockData(), tiny, 70);
            }
        }

        void charge(int t, boolean render) {
            trackAim();
            double prog = (t - T_BARREL) / (double) (T_FIRE - T_BARREL);
            if (render) {
                for (int j = 0; j < 3; j++) {
                    Fx.move(chargeCore[j], muzzle);
                    Fx.move(chargeShell[j], muzzle);
                }
                double size = 0.3 + 1.5 * prog * prog;
                for (int j = 0; j < 3; j++) {
                    Fx.apply(chargeCore[j], 2, blockTf(v3(size * 0.5, size * 0.5, size * 0.5), euler(t * 0.3 + j * 1.05, t * 0.4 + j * 0.7, t * 0.2 + j * 0.5), v3(0, 0, 0)));
                    Fx.apply(chargeShell[j], 2, blockTf(v3(size, size, size), euler(-t * 0.2 + j * 0.9, t * 0.3 + j * 1.3, -t * 0.15 + j * 0.6), v3(0, 0, 0)));
                }
                for (int k = 0; k < barrel.length; k++) {
                    if (barrel[k] == null) continue;
                    barrel[k].update(barrelAt[k], aimDir, barrelR[k] * (1 + 0.07 * Math.sin(t * 0.5 + k)), t * 0.3 * (k % 2 == 0 ? 1 : -1), 2);
                }
            }
            for (int k = 0; k < 3; k++) {
                Location from = muzzle.clone().add(rng().nextDouble(-3.4, 3.4), rng().nextDouble(-3.4, 3.4), rng().nextDouble(-3.4, 3.4));
                Vector in = muzzle.toVector().subtract(from.toVector());
                if (in.lengthSquared() > 1.0E-4) stream(from, in.normalize(), "end_rod", 1, 0.45);
            }
            if (t % 4 == 0) rays(muzzle, AMBER, 3, 1.0 + prog * 1.6, 0.05f, 5);
            if (t % 8 == 0) sound(muzzle, "block.beacon.ambient", 1.0f, (float) (0.5 + prog));
        }

        // ------------------------------------------------------------------------------ finale

        void fire() {
            trackAim();
            Vector d = aimDir.clone();
            Location s = muzzle.clone().add(d.clone().multiply(1.0));
            RayTraceResult blk = c.world().rayTraceBlocks(s, d, 34, FluidCollisionMode.NEVER, true);
            double len = blk == null ? 34 : Math.max(5, s.toVector().distance(blk.getHitPosition()));
            Location end = s.clone().add(d.clone().multiply(len));

            sound(s, "entity.warden.sonic_boom", 2f, 0.7f);
            sound(s, "entity.generic.explode", 1.6f, 0.6f);
            sound(s, "entity.lightning_bolt.thunder", 1.5f, 0.8f);
            sound(s, "entity.ender_dragon.growl", 1.2f, 0.7f);
            sound(s, "block.beacon.deactivate", 1.4f, 0.6f);
            // flashes sit ahead of the muzzle: a cube around the camera would hide the shot from the caster
            Location blastFlash = muzzle.clone().add(d.clone().multiply(1.6));
            flash(blastFlash, Material.WHITE_STAINED_GLASS, 2.4f, 8);
            flash(blastFlash, SUN, 3.8f, 12);
            rays(muzzle, AMBER, 12, 4.2, 0.07f, 12);
            sphereBurst(muzzle, GOLD, 12, 3.2, 0.3f, 11);
            killCharge();

            // the barrel bursts forward
            for (int k = 0; k < barrel.length; k++) {
                if (barrel[k] == null) continue;
                ringTravel(barrelAt[k], d, new Material[]{GOLD, GLYPH}, barrelR[k], barrelR[k] * 2.8, 0, 2.6, 0.4, 8, 0.2f, 0.18f, 20);
                barrel[k].kill();
            }

            // the beam: amber shell, sun body, white core
            beamGrow(s, end, 2.2f, AMBER, 24);
            beamGrow(s, end, 1.3f, SUN, 22);
            beamGrow(s, end, 0.55f, WHITE, 18);
            line(s, end, 1.2, l -> {
                p(l, "end_rod", 2, 0.4, 0.05);
                dust2(l, 0xFFD54A, 0xFF6A00, 2.4f, 4, 0.6);
            });
            line(s, end, 2.4, l -> p(l, "flame", 4, 0.5, 0.06));
            line(s, end, 3.0, l -> p(l, "explosion", 1, 0.2, 0));

            // a double helix of sparks wraps the beam
            Vector u0 = d.clone().crossProduct(UP);
            Vector u = u0.lengthSquared() < 1.0E-4 ? new Vector(1, 0, 0) : u0.normalize();
            Vector w = d.clone().crossProduct(u).normalize();
            for (double dist = 2.0; dist < len; dist += 0.8) {
                double dd = dist;
                double ph = dist * 1.15;
                c.later(Math.max(1, (long) (dist / 4.0)), () -> {
                    for (int strand = 0; strand < 2; strand++) {
                        double a = ph + strand * Math.PI;
                        Location hp = s.clone().add(d.clone().multiply(dd)).add(u.clone().multiply(Math.cos(a) * 1.5)).add(w.clone().multiply(Math.sin(a) * 1.5));
                        trail(hp, strand == 0 ? SUN : WHITE, 0.3f, 10);
                    }
                });
            }

            // a tunnel of rings further down the beam
            for (int k = 0; k < 9; k++) {
                int kk = k;
                c.later(1 + k, () -> {
                    double dist = 9.5 + kk * 2.7;
                    if (dist > len) return;
                    Location at = s.clone().add(d.clone().multiply(dist));
                    double r1 = 1.4 + kk * 0.28;
                    ringTravel(at, d, new Material[]{GOLD, GLYPH, AMBER}, r1 * 0.5, r1, -1.0, 1.6, 0.5, 9, 0.24f, 0.22f, 22);
                    ringTravel(at, d, new Material[]{SUN}, r1 * 0.35, r1 * 0.75, -1.0, 1.6, -0.5, 8, 0.1f, 0.1f, 16);
                    sound(at, "block.amethyst_block.chime", 1.0f, 0.5f + kk * 0.1f);
                    p(at, "end_rod", 10, r1 * 0.5, 0.05);
                });
            }

            // scorch marks along the path
            for (double dist = 3; dist < len; dist += 3.2) {
                Location at = s.clone().add(d.clone().multiply(dist));
                Location g = ground(at.clone().add(0, 2, 0));
                if (at.getY() - g.getY() > 7) continue;
                block(g.clone().add(0, 0.05, 0), AMBER, 2.8f, 0.06f, 2.8f, 22);
                p(g, "flame", 6, 0.8, 0.02);
            }

            c.later(2, () -> {
                Set<UUID> hit = new HashSet<>();
                line(s, end, 1.0, l -> {
                    for (LivingEntity e : c.enemies(l, 2.8)) {
                        if (!hit.add(e.getUniqueId())) continue;
                        c.hit(e, finaleDmg);
                        c.push(e, d.clone().multiply(1.9).setY(0.45));
                        Location ec = SkillContext.center(e);
                        flash(ec, SUN, 2.4f, 7);
                        rays(ec, AMBER, 6, 2.0, 0.08f, 8);
                    }
                });
            });
            c.later(5, () -> endBlast(end));
            c.push(pl, pl.getVelocity().add(d.clone().multiply(-0.6)));
        }

        void endBlast(Location end) {
            Location g = ground(end.clone().add(0, 1, 0));
            sound(end, "entity.generic.explode", 2f, 0.5f);
            sound(end, "entity.dragon_fireball.explode", 2f, 0.6f);
            sound(end, "entity.lightning_bolt.impact", 1.5f, 0.7f);
            sound(end, "block.anvil.land", 1.5f, 0.5f);
            flash(end, FLASH, 5.5f, 9);
            flash(end, SUN, 9f, 14);
            flash(end, AMBER, 13f, 18);
            waveRing(g, AMBER, 0.6, 9.5, 11, 0.8f, 0.5f);
            waveRing(g, GOLD, 0.4, 7.0, 9, 0.5f, 0.35f);
            waveRing(g, WHITE, 0.3, 5.0, 7, 0.3f, 0.2f);
            pillar(g, SUN, 3.2f, 14f, 20);
            pillar(g, WHITE, 1.4f, 14f, 14);
            rays(end, AMBER, 24, 7.0, 0.2f, 14);
            sphereBurst(end, GOLD, 16, 6.0, 0.5f, 16);
            sphereBurst(end, AMBER, 14, 7.5, 0.4f, 14);
            p(end, "explosion_emitter", 1, 0, 0);
            p(end.clone().add(3, 0, 0), "explosion_emitter", 1, 0, 0);
            p(end.clone().add(-3, 1, 2), "explosion_emitter", 1, 0, 0);
            p(end, "flame", 150, 2.5, 0.35);
            p(end, "lava", 40, 2.0, 0);
            p(end, "flash", 1, 0, 0);
            for (LivingEntity e : c.enemies(end, 6.0)) {
                c.hit(e, finaleDmg * 0.6);
                c.pushAway(e, end, 1.4, 0.7);
                e.setFireTicks(80);
            }
            c.loop(2, 12, k -> {
                p(end.clone().add(rng().nextDouble(-4, 4), rng().nextDouble(0, 3), rng().nextDouble(-4, 4)), "lava", 2, 0.3, 0);
                p(end.clone().add(rng().nextDouble(-3, 3), rng().nextDouble(0, 4), rng().nextDouble(-3, 3)), "end_rod", 3, 0.2, 0.05);
                return true;
            });
        }

        void cleanup() {
            for (Ring r : rings) {
                if (r != null) r.kill();
            }
            for (Ring r : barrel) {
                if (r != null) r.kill();
            }
            if (sigilOuter != null) sigilOuter.kill();
            if (sigilInner != null) sigilInner.kill();
            killCharge();
        }

        void killCharge() {
            for (int j = 0; j < 3; j++) {
                Fx.kill(chargeCore[j]);
                Fx.kill(chargeShell[j]);
            }
        }
    }

    // ============================================================================ swing and hit animation

    /**
     * Swing animation: plays on every left-click swing of an item that carries the skill, hit or miss. Golden
     * bracelets flash on the fist and a stack of rings is thrown forward along the look direction.
     */
    public static void swing(SkillContext c) {
        Player p = c.player;
        Location eye = p.getEyeLocation();
        Vector dir = eye.getDirection().normalize();
        Vector right = dir.clone().crossProduct(UP);
        right = right.lengthSquared() < 1.0E-4 ? new Vector(1, 0, 0) : right.normalize();
        Location hand = eye.clone().add(dir.clone().multiply(1.1)).add(right.multiply(0.38)).add(0, -0.42, 0);

        // bracelets flashing around the fist
        ringTravel(hand.clone().add(dir.clone().multiply(0.1)), dir, new Material[]{GOLD, GLYPH}, 0.12, 0.26, 0, 0.12, 0.3, 4, 0.04f, 0.06f, 10);
        ringTravel(hand.clone().add(dir.clone().multiply(0.35)), dir, new Material[]{GOLD, SUN}, 0.16, 0.34, 0, 0.1, -0.3, 5, 0.04f, 0.06f, 10);
        // a stack of rings thrown forward
        for (int k = 0; k < 4; k++) {
            int kk = k;
            Runnable ring = () -> ringTravel(hand, dir, kk % 2 == 0 ? new Material[]{GOLD, GLYPH, GOLD} : new Material[]{AMBER, SUN},
                    0.35 + 0.1 * kk, 1.0 + 0.28 * kk, 0.2, 2.8 + 0.7 * kk, 0.5 * (kk % 2 == 0 ? 1 : -1), 6,
                    (float) (0.14 - kk * 0.015), 0.12f, 14);
            if (k == 0) ring.run();
            else c.later(k, ring);
        }
        flash(hand.clone().add(dir.clone().multiply(0.4)), SUN, 1.1f, 5);
        stream(hand, dir, "end_rod", 6, 0.35);
        dust2(hand.clone().add(dir.clone().multiply(0.8)), 0xFFE27A, 0xFF6A00, 1.5f, 8, 0.25);
        sound(hand, "entity.player.attack.sweep", 0.8f, 1.5f);
        sound(hand, "block.amethyst_block.chime", 0.9f, 1.9f);
        sound(hand, "entity.breeze.wind_burst", 0.5f, 1.8f);
    }

    /**
     * Hit animation: three rings sweep through the victim along the punch axis, golden cage rings contract around it,
     * a shockwave rolls over the ground and light bursts out of the impact. Purely visual - the normal hit damage is
     * untouched.
     */
    public static void strike(SkillContext c, LivingEntity victim) {
        Player p = c.player;
        Location eye = p.getEyeLocation();
        Location at = SkillContext.center(victim);
        final Vector axis = eye.getDirection().normalize();   // the rings follow where the player looks
        double size = Math.max(0.7, Math.max(victim.getWidth(), victim.getHeight() * 0.55));
        Material[] band = {GOLD, GLYPH, GOLD, AMBER};

        // rings sweep through the body along the punch axis
        for (int k = 0; k < 3; k++) {
            int kk = k;
            Runnable ring = () -> ringTravel(at.clone().subtract(axis.clone().multiply(1.0)), axis, band,
                    size * 0.45, size * (1.5 + kk * 0.35), 0, 2.4, 0.4 * (kk % 2 == 0 ? 1 : -1), 6,
                    (float) (0.17 - kk * 0.03), 0.15f, 16);
            if (k == 0) ring.run();
            else c.later(k * 2L, ring);
        }
        // cage rings contract around the victim
        Vector n1 = new Vector(rng().nextDouble(-1, 1), rng().nextDouble(0.3, 1), rng().nextDouble(-1, 1));
        ringTravel(at, n1, new Material[]{GOLD, AMBER}, size * 1.9, size * 0.8, 0, 0, 0.35, 9, 0.12f, 0.1f, 14);
        ringTravel(at, new Vector(-n1.getZ(), 0.6, n1.getX()), new Material[]{SUN}, size * 2.3, size * 1.0, 0, 0, -0.35, 9, 0.08f, 0.08f, 14);
        waveRing(victim.getLocation(), GOLD, 0.3, size * 2.1, 9, 0.3f, 0.18f);

        flash(at, FLASH, 1.3f, 4);
        flash(at, SUN, 3.0f, 7);
        rays(at, AMBER, 9, 2.7, 0.08f, 9);
        sphereBurst(at, GOLD, 6, 1.9, 0.2f, 9);
        p(at, "end_rod", 12, 0.4, 0.2);
        p(at, "flame", 10, 0.35, 0.08);
        p(at, "crit", 10, 0.4, 0.3);
        dust2(at, 0xFFE27A, 0xFF6A00, 1.8f, 14, size * 0.5);
        sound(at, "entity.player.attack.crit", 1.0f, 1.3f);
        sound(at, "block.amethyst_block.chime", 1.3f, 1.7f);
        sound(at, "item.trident.hit", 0.8f, 1.5f);
        sound(at, "entity.generic.explode", 0.5f, 1.8f);
        sound(at, "block.anvil.land", 0.5f, 1.8f);
    }
}
