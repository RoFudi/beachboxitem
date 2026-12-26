package com.beachbox.item.skill;

import com.beachbox.item.BeachBoxItem;
import com.beachbox.item.skill.Fx.Orb;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.TileState;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static com.beachbox.item.skill.Fx.*;

/**
 * <b>Chaos Magic</b> - scarlet hex energy tears the ground around the caster apart, holds it in a blood-red storm and
 * hurls it at the enemies.
 *
 * <pre>
 *  0.0s  hex      a blood-red pentagram is drawn, ground fissures glow, pillars of red light rise
 *  0.2s  lift     the blocks around the caster rip out of the ground from the centre outwards and start to orbit
 *  2.1s  infuse   the floating blocks flash and turn blood red
 *  2.7s  charge   the storm tightens, red lightning arcs between the blocks and the caster's hands
 *  3.6s  volleys  four volleys: every block windsup, then curves into its target with a red comet trail
 *  5.6s  burst    all remaining power collapses into one huge orb that is hurled at the main target
 *  8.0s  settle   the ground is shown again
 * </pre>
 * <b>The world is never modified.</b> The flying blocks are display-entity copies. The real blocks are only hidden
 * on the clients of nearby players while the storm is up and are shown again afterwards (taken from the live world,
 * so nothing gets out of sync). The ground around the caster's feet is never touched, nor is any column that has a
 * creature standing on it, so nobody falls, and spawn areas cannot be damaged.
 */
public final class ChaosSkills {

    public static final String CHAOS_MAGIC = "chaos_magic";

    private static final Material GLASS = Material.RED_STAINED_GLASS;
    private static final Material SOLID = Material.RED_CONCRETE;
    private static final Material BLOOD = Material.REDSTONE_BLOCK;
    private static final Material WHITE = Material.WHITE_STAINED_GLASS;
    private static final Material HOT = Material.PINK_CONCRETE;
    private static final Material[] INFUSED = {SOLID, BLOOD, Material.RED_NETHER_BRICKS, Material.MAGMA_BLOCK, SOLID};
    private static final Vector UP = new Vector(0, 1, 0);
    private static final int RGB = 0xFF1A1A;
    private static final int RGB_DARK = 0x5A0000;
    private static final float SIZE = 0.98f;

    private static final Set<Cast> ACTIVE = ConcurrentHashMap.newKeySet();

    private ChaosSkills() {
    }

    static void register(SkillRegistry r) {
        r.add("chaos_magic", "Chaos Magic", Material.REDSTONE_BLOCK, 28, 60,
                "Scarlet chaos magic rips the ground apart, holds it in a blood-red storm and hurls it at your enemies.",
                ChaosSkills::chaosMagic);
    }

    private static void chaosMagic(SkillContext c) {
        new Cast(c).start();
    }

    /** Shows the real ground again for everyone (plugin shutdown / reload). */
    public static void restoreAll() {
        for (Cast cast : new ArrayList<>(ACTIVE)) {
            try {
                cast.restoreGround();
            } catch (Throwable ignored) {
                // shutting down
            }
        }
    }

    private static Location lerp(Location a, Location b, double e) {
        return new Location(a.getWorld(), a.getX() + (b.getX() - a.getX()) * e,
                a.getY() + (b.getY() - a.getY()) * e, a.getZ() + (b.getZ() - a.getZ()) * e);
    }

    private static double clamp01(double v) {
        return Math.max(0, Math.min(1, v));
    }

    /** A jagged red lightning arc made of display beams. */
    private static void arc(Location a, Location b) {
        Vector d = b.toVector().subtract(a.toVector());
        int segs = (int) Math.max(2, d.length() / 1.2);
        Location prev = a.clone();
        for (int s = 1; s <= segs; s++) {
            Location pt = a.clone().add(d.clone().multiply(s / (double) segs));
            if (s < segs) pt.add(rng().nextDouble(-0.35, 0.35), rng().nextDouble(-0.35, 0.35), rng().nextDouble(-0.35, 0.35));
            else pt = b.clone();
            beam(prev, pt, 0.05f, HOT, 5, true);
            beam(prev, pt, 0.2f, GLASS, 5, true);
            prev = pt;
        }
    }

    // ============================================================================================ piece

    /** One block that is lifted out of the ground. */
    private static final class Piece {
        final int index;
        final Block block;
        final BlockData data;
        final Location home;
        final Material infused;
        BlockDisplay display;
        boolean hidden;
        int state;                       // 0 waiting, 1 rising / orbiting, 2 flying, 3 done
        int riseStart;
        int launchTick;
        int flight;
        double theta;
        double speed;
        double orbitR;
        double orbitH;
        double phase;
        double spinX;
        double spinY;
        double spinZ;
        double pulse;
        Location pos;
        Vector vel = new Vector();
        Vector windup = new Vector(0, 1, 0);
        Vector scatter = new Vector();
        LivingEntity target;

        Piece(int index, Block block) {
            this.index = index;
            this.block = block;
            this.data = block.getBlockData();
            this.home = block.getLocation().add(0.5, 0.5, 0.5);
            this.infused = INFUSED[rng().nextInt(INFUSED.length)];
        }
    }

    // ============================================================================================= cast

    private static final class Cast {
        static final int RISE_LEN = 22;
        static final int T_INFUSE = 42;
        static final int T_CHARGE = 54;
        static final int T_RELEASE = 72;
        static final int WAVES = 4;
        static final int WAVE_GAP = 11;
        static final int WINDUP = 4;
        static final int MAX_FLIGHT = 42;
        static final int T_FINALE = 112;
        static final int T_END = 160;

        final SkillContext c;
        final Player pl;
        final BeachBoxItem plugin = BeachBoxItem.inst();
        final Location origin;
        final List<Piece> pieces = new ArrayList<>();
        final List<Player> viewers = new ArrayList<>();
        final Set<UUID> afflicted = new HashSet<>();
        final double blockDmg;
        final double finaleDmg;
        final boolean hideGround;
        Orb handL;
        Orb handR;
        boolean restored;
        boolean cleaned;
        int impacts;
        List<LivingEntity> targets = List.of();
        LivingEntity primary;
        Location aimPoint;

        Cast(SkillContext c) {
            this.c = c;
            this.pl = c.player;
            this.blockDmg = c.scale(1.5, 0.4);
            this.finaleDmg = c.scale(10, 2.5);
            this.hideGround = plugin.getConfig().getBoolean("skills.chaos-magic.hide-ground", true);
            this.origin = ground(c.loc().add(0, 0.5, 0)).add(0, 0.05, 0);
            this.aimPoint = c.aim(30);
        }

        // ------------------------------------------------------------------------------- start

        void start() {
            pieces.addAll(pick());
            for (Player v : origin.getWorld().getPlayers()) {
                if (v.getLocation().distanceSquared(origin) < 72 * 72) viewers.add(v);
            }
            if (pieces.isEmpty()) c.msg("skill.no-blocks");
            ACTIVE.add(this);
            sigil();
            sound(origin, "entity.evoker.prepare_summon", 1.5f, 0.5f);
            sound(origin, "block.beacon.activate", 1.4f, 0.5f);
            sound(origin, "entity.ender_dragon.growl", 0.9f, 0.7f);
            sound(origin, "block.respawn_anchor.charge", 1.2f, 0.5f);
            c.loop(1, T_END + 1, this::tick);
            // safety net: the ground is shown again even if the caster logs out in the middle of the cast
            plugin.scheduler().locationLater(origin, T_END + 50, this::restoreGround);
        }

        // ------------------------------------------------------------------------ block picking

        /** Blocks that may be lifted: the top block of each column around the caster, never the ground at the feet. */
        List<Piece> pick() {
            World w = origin.getWorld();
            int max = Math.max(8, Math.min(80, plugin.getConfig().getInt("skills.chaos-magic.max-blocks", 44)));
            double rMax = Math.max(4.0, Math.min(12.0, plugin.getConfig().getDouble("skills.chaos-magic.radius", 7.0)));
            double rMin = 2.4;
            List<LivingEntity> near = new ArrayList<>();
            for (Entity e : w.getNearbyEntities(origin, rMax + 2, 8, rMax + 2)) {
                if (e instanceof LivingEntity le) near.add(le);
            }
            int cx = origin.getBlockX();
            int cz = origin.getBlockZ();
            int cy = origin.getBlockY();
            int radius = (int) Math.ceil(rMax);
            List<Block> found = new ArrayList<>();
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d < rMin || d > rMax) continue;
                    int bx = cx + dx;
                    int bz = cz + dz;
                    Block top = null;
                    for (int y = cy + 1; y >= cy - 5; y--) {
                        Block b = w.getBlockAt(bx, y, bz);
                        if (b.isPassable()) continue;
                        if (liftable(b) && w.getBlockAt(bx, y + 1, bz).getType().isAir()) top = b;
                        break;
                    }
                    if (top == null || busy(top, near)) continue;
                    found.add(top);
                }
            }
            Collections.shuffle(found);
            if (found.size() > max) found = new ArrayList<>(found.subList(0, max));
            List<Piece> out = new ArrayList<>();
            for (Block b : found) out.add(new Piece(out.size(), b));
            for (Piece pc : out) {
                double dx = pc.home.getX() - origin.getX();
                double dz = pc.home.getZ() - origin.getZ();
                pc.theta = Math.atan2(dz, dx);
                pc.orbitR = rng().nextDouble(2.7, 5.3);
                pc.orbitH = rng().nextDouble(0.9, 5.4);
                pc.speed = 0.20 / Math.sqrt(pc.orbitR);
                pc.phase = rng().nextDouble(Math.PI * 2);
                pc.riseStart = 4 + (int) (Math.hypot(dx, dz) * 2.6) + rng().nextInt(3);
                pc.spinX = rng().nextDouble(0.03, 0.1) * (rng().nextBoolean() ? 1 : -1);
                pc.spinY = rng().nextDouble(0.03, 0.1) * (rng().nextBoolean() ? 1 : -1);
                pc.spinZ = rng().nextDouble(0.03, 0.1) * (rng().nextBoolean() ? 1 : -1);
                pc.scatter = new Vector(rng().nextDouble(-2.4, 2.4), rng().nextDouble(-1.0, 1.5), rng().nextDouble(-2.4, 2.4));
            }
            // launch order: four volleys, blocks of one volley leave within four ticks
            List<Piece> order = new ArrayList<>(out);
            Collections.shuffle(order);
            for (int k = 0; k < order.size(); k++) {
                order.get(k).launchTick = T_RELEASE + (k % WAVES) * WAVE_GAP + (k / WAVES) / 3;
            }
            out.sort(Comparator.comparingDouble(pc -> pc.riseStart));
            return out;
        }

        boolean liftable(Block b) {
            Material m = b.getType();
            if (!m.isOccluding()) return false;
            String n = m.name();
            if (n.contains("BEDROCK") || n.contains("SPAWNER") || n.contains("COMMAND") || n.contains("STRUCTURE")
                    || n.contains("JIGSAW") || n.contains("PORTAL") || n.contains("BARRIER") || n.contains("CRAFTER")
                    || n.equals("REINFORCED_DEEPSLATE")) {
                return false;
            }
            try {
                if (b.getState(false) instanceof TileState) return false;
            } catch (Throwable ignored) {
                // cannot inspect - treat as a plain block
            }
            return true;
        }

        /** A column is skipped when a creature stands on or next to it, so nobody sees the floor vanish. */
        boolean busy(Block top, List<LivingEntity> near) {
            for (LivingEntity le : near) {
                Location l = le.getLocation();
                double hx = l.getX() - (top.getX() + 0.5);
                double hz = l.getZ() - (top.getZ() + 0.5);
                double reach = 1.0 + le.getWidth();
                if (hx * hx + hz * hz < reach * reach && l.getY() < top.getY() + 3.5 && l.getY() > top.getY() - 2.0) return true;
            }
            return false;
        }

        // ---------------------------------------------------------------------------- the sigil

        void sigil() {
            Location o = origin;
            flash(o.clone().add(0, 1.0, 0), GLASS, 3.2f, 9);
            waveRing(o, GLASS, 0.4, 5.6, 12, 0.35f, 0.18f);
            waveRing(o, SOLID, 4.9, 4.9, T_END - 20, 0.16f, 0.1f);
            waveRing(o, GLASS, 3.3, 3.3, T_END - 20, 0.1f, 0.08f);
            double rot = Math.toRadians(c.loc().getYaw());
            Location[] pts = new Location[5];
            for (int i = 0; i < 5; i++) {
                double a = rot + Math.PI * 2 * i / 5;
                pts[i] = o.clone().add(Math.cos(a) * 4.7, 0.03, Math.sin(a) * 4.7);
            }
            for (int i = 0; i < 5; i++) {
                final Location a = pts[i];
                final Location b = pts[(i + 2) % 5];
                final int idx = i;
                c.later(2L + i * 2L, () -> {
                    beamGrow(a, b, 0.13f, SOLID, T_END - 30);
                    pillar(a, GLASS, 0.34f, 6f, 70);
                    flash(a.clone().add(0, 0.3, 0), GLASS, 0.9f, 5);
                    sound(a, "block.amethyst_block.chime", 0.9f, 0.5f + idx * 0.1f);
                });
            }
            for (int k = 0; k < 10; k++) {
                double ang = rng().nextDouble(Math.PI * 2);
                double len = rng().nextDouble(5.5, 8.5);
                Location end = o.clone().add(Math.cos(ang) * len, 0.03, Math.sin(ang) * len);
                c.later(k, () -> beamGrow(o.clone(), end, 0.13f, GLASS, 70));
            }
        }

        // -------------------------------------------------------------------------------- tick

        boolean tick(int t) {
            if (!pl.isOnline() || pl.isDead()) {
                cleanup();
                return false;
            }
            Location base = c.loc();
            double charge = clamp01((t - T_CHARGE) / 16.0);
            for (Piece pc : pieces) pieceTick(pc, t, base, charge);
            if (t == T_INFUSE) infuse(base);
            if (t >= T_CHARGE && t < T_RELEASE) charging(t, base, charge);
            if (t == T_RELEASE - 1) acquire();
            if (t == T_RELEASE) release(base);
            if (t >= T_RELEASE && t < T_RELEASE + WAVES * WAVE_GAP && (t - T_RELEASE) % WAVE_GAP == 0) wave(t, base);
            if (t == T_FINALE) finale();
            ambient(t, base);
            if (t >= T_END) {
                cleanup();
                return false;
            }
            return true;
        }

        void ambient(int t, Location base) {
            if (t % 2 == 0 && t < T_FINALE + 24) {
                ring(origin.clone().add(0, 0.1, 0), 2.1 + Math.sin(t * 0.2) * 0.15, 18, l -> dust(l, RGB, 1.3f, 1, 0.03));
            }
            if (t % 3 == 0 && t > 5 && t < T_FINALE + 10) {
                p(base.clone().add(rng().nextDouble(-1.4, 1.4), rng().nextDouble(0, 2.4), rng().nextDouble(-1.4, 1.4)),
                        "crimson_spore", 3, 0.2, 0.02);
            }
        }

        // --------------------------------------------------------------------------- the pieces

        void pieceTick(Piece pc, int t, Location base, double charge) {
            if (pc.state == 3) return;
            if (pc.state == 0) {
                if (t < pc.riseStart) return;
                startRise(pc, t);
            }
            if (pc.state == 1 && t >= pc.launchTick) launch(pc);
            if (pc.state == 1) {
                pc.theta += pc.speed * (1 + 1.8 * charge);
                double s = Math.min(1.0, (t - pc.riseStart) / (double) RISE_LEN);
                double e = s * s * (3 - 2 * s);
                double rr = pc.orbitR * (1 - 0.4 * charge);
                double hh = pc.orbitH * (1 - 0.12 * charge) + Math.sin(t * 0.2 + pc.phase) * 0.18 * e;
                Location orbit = base.clone().add(Math.cos(pc.theta) * rr, hh + 0.5, Math.sin(pc.theta) * rr);
                Location np = lerp(pc.home, orbit, e);
                if (s < 1) np.add(0, Math.sin(Math.PI * s) * 0.7, 0);
                if (s < 0.4) np.add(rng().nextDouble(-0.05, 0.05), rng().nextDouble(-0.03, 0.05), rng().nextDouble(-0.05, 0.05));
                pc.pos = np;
                move(pc.display, np);
                render(pc, t, 1.0);
            } else if (pc.state == 2) {
                fly(pc, t);
            }
        }

        void startRise(Piece pc, int t) {
            pc.state = 1;
            pc.pos = pc.home.clone();
            BlockData shown = t >= T_INFUSE ? pc.infused.createBlockData() : pc.data;
            pc.display = rawBlock(pc.home, shown, blockTf(v3(SIZE, SIZE, SIZE), new Quaternionf(), v3(0, 0, 0)), T_END + 30);
            glow(pc.display, RGB);
            hide(pc);
            blockParticle(pc.home, pc.data.getMaterial(), 14, 0.45);
            p(pc.home.clone().add(0, 0.7, 0), "crimson_spore", 6, 0.3, 0.3, 0.3, 0);
            if (pc.index % 3 == 0) sound(pc.home, "block.gravel.break", 0.9f, 0.5f + (float) rng().nextDouble(0, 0.3));
            if (pc.index % 5 == 0) sound(pc.home, "block.stone.break", 0.8f, 0.45f);
        }

        /** The real block is only hidden on the clients - the world itself is never touched. */
        void hide(Piece pc) {
            if (!hideGround) return;
            BlockData air = Material.AIR.createBlockData();
            Location l = pc.block.getLocation();
            for (Player v : viewers) {
                if (v.isOnline()) v.sendBlockChange(l, air);
            }
            pc.hidden = true;
        }

        void render(Piece pc, int t, double spinMul) {
            pc.pulse *= 0.78;
            if (pc.display == null || pc.pos == null) return;
            if ((t + pc.index) % 2 == 0) {
                float s = (float) (SIZE + 0.45 * pc.pulse);
                Quaternionf q = euler(pc.spinX * t * spinMul + pc.phase, pc.spinY * t * spinMul, pc.spinZ * t * spinMul);
                applyBlock(pc.display, 2, v3(s, s, s), q, v3(0, 0, 0));
            }
            if ((t + pc.index) % 3 == 0) dust2(pc.pos, RGB, RGB_DARK, 1.5f, 2, 0.32);
            if ((t + pc.index) % 8 == 0) p(pc.pos, "crimson_spore", 2, 0.3, 0.01);
        }

        void infuse(Location base) {
            sound(base, "entity.evoker.cast_spell", 1.6f, 0.5f);
            sound(base, "block.beacon.power_select", 1.2f, 0.5f);
            sound(base, "entity.generic.explode", 0.5f, 0.6f);
            sound(base, "block.respawn_anchor.set_spawn", 1.2f, 0.6f);
            flash(base.clone().add(0, 1.4, 0), GLASS, 4.0f, 8);
            waveRing(origin, GLASS, 0.4, 7.5, 10, 0.4f, 0.22f);
            waveRing(origin, SOLID, 0.4, 5.5, 8, 0.25f, 0.15f);
            rays(base.clone().add(0, 1.3, 0), GLASS, 14, 4.5, 0.09f, 11);
            for (Piece pc : pieces) {
                if (pc.display == null || pc.state != 1) continue;
                pc.display.setBlock(pc.infused.createBlockData());
                pc.pulse = 1.0;
                dust(pc.pos, RGB, 2.0f, 6, 0.4);
            }
        }

        // ------------------------------------------------------------------------------ charge

        Location[] hands(Location base) {
            double yaw = Math.toRadians(base.getYaw());
            Vector fwd = new Vector(-Math.sin(yaw), 0, Math.cos(yaw));
            Vector right = new Vector(Math.cos(yaw), 0, Math.sin(yaw));
            Location centre = base.clone().add(0, 1.15, 0).add(fwd.multiply(0.75));
            return new Location[]{centre.clone().add(right.clone().multiply(-0.6)), centre.clone().add(right.multiply(0.6))};
        }

        void charging(int t, Location base, double charge) {
            Location[] h = hands(base);
            if (t == T_CHARGE) {
                int life = T_RELEASE - T_CHARGE + 14;
                handL = orb(h[0], SOLID, GLASS, 0.9f, life);
                handR = orb(h[1], SOLID, GLASS, 0.9f, life);
                sound(base, "block.beacon.ambient", 1.4f, 0.5f);
                sound(base, "entity.warden.sonic_charge", 1.2f, 0.7f);
            }
            if (handL != null) {
                handL.move(h[0]);
                handR.move(h[1]);
                if (t % 2 == 0) {
                    handL.spin(t);
                    handR.spin(t);
                }
            }
            Vector facing = c.flatDir();
            if (t % 3 == 0) {
                for (Location hand : h) {
                    ringTravel(hand, facing, new Material[]{GLASS, SOLID}, 1.1, 0.2, 0, 0, 0.4, 6, 0.08f, 0.08f, 10);
                }
            }
            if (t % 2 == 0) {
                for (int k = 0; k < 2; k++) {
                    Piece pc = pieces.isEmpty() ? null : pieces.get(rng().nextInt(pieces.size()));
                    if (pc != null && pc.state == 1 && pc.pos != null) arc(h[k % 2], pc.pos);
                    if (pc != null && pc.state == 1 && pc.pos != null) line(pc.pos, h[(k + 1) % 2], 1.2, l -> dust(l, RGB, 1.1f, 1, 0.05));
                }
            }
            if (t % 6 == 0) sound(base, "entity.warden.heartbeat", 1f, (float) (0.7 + charge * 0.5));
            if (t % 8 == 0) sound(base, "block.beacon.ambient", 1.2f, (float) (0.5 + charge * 0.9));
        }

        void acquire() {
            targets = c.enemies(c.loc(), 28);
            primary = targets.isEmpty() ? null : targets.get(0);
            aimPoint = c.aim(30);
        }

        void release(Location base) {
            Location[] h = hands(base);
            sound(base, "entity.generic.explode", 1.2f, 0.6f);
            sound(base, "item.trident.thunder", 1.2f, 0.6f);
            sound(base, "entity.ender_dragon.growl", 1.1f, 0.8f);
            flash(h[0], WHITE, 1.8f, 6);
            flash(h[1], WHITE, 1.8f, 6);
            flash(base.clone().add(0, 1.3, 0), GLASS, 5.0f, 10);
            waveRing(origin, GLASS, 0.5, 9.0, 11, 0.55f, 0.3f);
            waveRing(origin, SOLID, 0.4, 6.5, 9, 0.35f, 0.2f);
            rays(base.clone().add(0, 1.3, 0), GLASS, 14, 4.0, 0.09f, 10);
            if (handL != null) {
                handL.kill();
                handR.kill();
            }
        }

        void wave(int t, Location base) {
            int w = (t - T_RELEASE) / WAVE_GAP;
            aimPoint = c.aim(30);
            sound(base, "entity.firework_rocket.launch", 1.4f, 0.55f + w * 0.08f);
            sound(base, "entity.breeze.wind_burst", 1.2f, 0.8f);
            sound(base, "entity.ghast.shoot", 0.8f, 0.5f);
            sound(base, "entity.wither.shoot", 0.7f, 0.7f);
            waveRing(base, GLASS, 0.4, 5.0, 7, 0.22f, 0.12f);
            for (Location hand : hands(base)) flash(hand, GLASS, 1.2f, 5);
        }

        // ------------------------------------------------------------------------------ flight

        void launch(Piece pc) {
            pc.state = 2;
            pc.flight = 0;
            if (!targets.isEmpty()) pc.target = targets.get(pc.index % targets.size());
            Location tp = targetPoint(pc);
            Vector away = pc.pos.toVector().subtract(tp.toVector());
            if (away.lengthSquared() < 1.0E-4) away = new Vector(0, 1, 0);
            pc.windup = away.normalize().add(new Vector(0, 0.35, 0)).normalize();
            pc.vel = pc.windup.clone().multiply(0.3);
            flash(pc.pos, GLASS, 1.0f, 4);
        }

        Location targetPoint(Piece pc) {
            LivingEntity t = pc.target;
            if (t != null && (!t.isValid() || t.isDead() || t.getWorld() != origin.getWorld())) {
                pc.target = null;
                t = null;
                List<LivingEntity> near = c.enemies(pc.pos, 24);
                if (!near.isEmpty()) {
                    t = near.get(0);
                    pc.target = t;
                }
            }
            if (t != null) return SkillContext.center(t);
            return aimPoint.clone().add(pc.scatter);
        }

        void fly(Piece pc, int t) {
            pc.flight++;
            Location tp = targetPoint(pc);
            Vector want = tp.toVector().subtract(pc.pos.toVector());
            double dist = want.length();
            Vector wd = dist < 1.0E-4 ? c.dir() : want.clone().multiply(1.0 / dist);
            if (pc.flight <= WINDUP) {
                pc.vel = pc.windup.clone().multiply(0.34 * (1 - pc.flight / (WINDUP + 1.0)));
            } else {
                int f = pc.flight - WINDUP;
                double speed = Math.min(2.5, 0.55 + f * 0.22);
                Vector cur = pc.vel.lengthSquared() < 1.0E-4 ? wd.clone() : pc.vel.clone().normalize();
                double steer = Math.min(0.45, 0.14 + f * 0.02);
                Vector dir = cur.multiply(1 - steer).add(wd.clone().multiply(steer)).normalize();
                Vector perp = dir.clone().crossProduct(UP);
                Vector spiral = perp.lengthSquared() < 1.0E-4 ? new Vector()
                        : perp.normalize().multiply(Math.sin(f * 0.8 + pc.phase) * 0.25 * Math.max(0, 1 - f / 12.0));
                pc.vel = dir.multiply(Math.min(speed, Math.max(0.5, dist))).add(spiral);
            }
            pc.pos.add(pc.vel);
            move(pc.display, pc.pos);
            render(pc, t, 2.6);
            if (pc.flight > WINDUP) {
                trail(pc.pos.clone().subtract(pc.vel.clone().multiply(0.5)), GLASS, 0.5f, 7);
                if (pc.index % 2 == 0) trail(pc.pos.clone().subtract(pc.vel.clone().multiply(1.1)), SOLID, 0.3f, 8);
                stream(pc.pos, pc.vel.clone().multiply(-1), "crimson_spore", 2, 0.12);
            }
            double reach = 1.5 + (pc.target != null ? pc.target.getWidth() * 0.5 : 0.6);
            boolean arrived = dist < reach;
            boolean blocked = pc.flight > 6 && !pc.pos.getBlock().isPassable();
            boolean bumped = pc.flight > WINDUP + 2 && pc.flight % 2 == 0 && !c.enemies(pc.pos, 1.3).isEmpty();
            if (arrived || blocked || bumped || pc.flight > MAX_FLIGHT) {
                impact(pc, blocked ? pc.pos.clone().subtract(pc.vel) : pc.pos.clone());
            }
        }

        void impact(Piece pc, Location at) {
            pc.state = 3;
            impacts++;
            for (LivingEntity e : c.enemies(at, 2.0)) {
                c.hit(e, blockDmg);
                c.pushAway(e, at, 0.35, 0.16);
                if (afflicted.add(e.getUniqueId())) {
                    c.effect(e, "nausea", 80, 0);
                    c.effect(e, "slowness", 30, 0);
                }
            }
            flash(at, GLASS, 1.6f, 5);
            if (impacts % 2 == 0) flash(at, WHITE, 0.9f, 4);
            sphereBurst(at, pc.infused, 4, 1.4, 0.22f, 8);
            if (impacts % 2 == 0) rays(at, GLASS, 4, 1.8, 0.07f, 7);
            if (impacts % 3 == 0) {
                ringTravel(at, new Vector(rng().nextDouble(-1, 1), rng().nextDouble(0.2, 1), rng().nextDouble(-1, 1)),
                        new Material[]{GLASS, SOLID}, 0.3, 1.8, 0, 0, 0.3, 6, 0.12f, 0.1f, 12);
                sound(at, "entity.generic.explode", 0.4f, 1.5f);
            }
            blockParticle(at, pc.data.getMaterial(), 8, 0.3);
            dust(at, RGB, 2.0f, 8, 0.4);
            p(at, "crimson_spore", 6, 0.3, 0.05);
            sound(at, "block.stone.break", 0.9f, 0.6f + (float) rng().nextDouble(0, 0.3));
            kill(pc.display);
        }

        // ------------------------------------------------------------------------------ finale

        void finale() {
            Location[] h = hands(c.loc());
            Location start = h[0].clone().add(h[1].toVector()).multiply(0.5);
            Orb big = orb(start, SOLID, GLASS, 2.2f, 70);
            sound(start, "entity.evoker.prepare_attack", 1.6f, 0.5f);
            sound(start, "block.beacon.activate", 1.4f, 0.4f);
            sound(start, "entity.warden.sonic_charge", 1.4f, 0.6f);
            flash(start, GLASS, 3.0f, 8);
            Location pos = start.clone();
            c.loop(1, 46, i -> {
                Location[] hh = hands(c.loc());
                Location hover = hh[0].clone().add(hh[1].toVector()).multiply(0.5).add(c.dir().multiply(0.6)).add(0, 0.2, 0);
                Location aim = primary != null && primary.isValid() && !primary.isDead() ? SkillContext.center(primary) : aimPoint.clone();
                big.spin(i);
                if (i < 10) {
                    pos.setX(hover.getX());
                    pos.setY(hover.getY());
                    pos.setZ(hover.getZ());
                    big.move(pos);
                    if (i % 3 == 0) ringTravel(pos, c.dir(), new Material[]{GLASS, SOLID}, 2.6, 0.5, 0, 0, 0.4, 6, 0.1f, 0.1f, 14);
                    if (i % 2 == 0) {
                        for (int k = 0; k < 2; k++) {
                            arc(pos, pos.clone().add(rng().nextDouble(-2.6, 2.6), rng().nextDouble(-2.6, 2.6), rng().nextDouble(-2.6, 2.6)));
                        }
                    }
                    dust2(pos, RGB, RGB_DARK, 2.0f, 4, 0.9);
                    return true;
                }
                int f = i - 10;
                Vector want = aim.toVector().subtract(pos.toVector());
                double dist = want.length();
                double speed = Math.min(2.6, 0.7 + f * 0.2);
                Vector dir = dist < 1.0E-4 ? c.dir() : want.clone().multiply(1.0 / dist);
                Vector step = dir.clone().multiply(Math.min(speed, dist));
                pos.add(step);
                big.move(pos);
                trail(pos.clone().subtract(step.clone().multiply(0.6)), GLASS, 1.6f, 9);
                trail(pos.clone().subtract(step.clone().multiply(1.3)), SOLID, 1.1f, 9);
                stream(pos, dir.clone().multiply(-1), "crimson_spore", 6, 0.3);
                dust2(pos, RGB, RGB_DARK, 2.2f, 6, 0.8);
                if (f % 4 == 0) sound(pos, "entity.blaze.shoot", 1.0f, 0.5f);
                if (dist < 2.4 || !pos.getBlock().isPassable() || f > 34) {
                    boom(pos.clone());
                    big.kill();
                    return false;
                }
                return true;
            });
        }

        void boom(Location at) {
            Location g = ground(at.clone().add(0, 1, 0));
            sound(at, "entity.generic.explode", 2f, 0.5f);
            sound(at, "entity.dragon_fireball.explode", 2f, 0.6f);
            sound(at, "entity.lightning_bolt.impact", 1.5f, 0.6f);
            sound(at, "block.anvil.land", 1.5f, 0.5f);
            sound(at, "entity.wither.break_block", 1.2f, 0.6f);
            flash(at, WHITE, 4.0f, 8);
            flash(at, GLASS, 8.0f, 12);
            flash(at, GLASS, 11.0f, 16);
            waveRing(g, GLASS, 0.5, 8.5, 10, 0.7f, 0.45f);
            waveRing(g, SOLID, 0.4, 6.5, 9, 0.45f, 0.3f);
            waveRing(g, WHITE, 0.3, 4.5, 7, 0.25f, 0.18f);
            pillar(g, GLASS, 2.8f, 14f, 22);
            pillar(g, WHITE, 1.1f, 14f, 14);
            rays(at, GLASS, 22, 6.5, 0.16f, 14);
            sphereBurst(at, SOLID, 14, 5.5, 0.45f, 16);
            sphereBurst(at, BLOOD, 12, 6.5, 0.38f, 15);
            sphereBurst(at, Material.NETHERRACK, 10, 5.0, 0.34f, 15);
            p(at, "explosion_emitter", 1, 0, 0);
            p(at.clone().add(2.5, 0, 0), "explosion_emitter", 1, 0, 0);
            p(at, "crimson_spore", 80, 2.5, 0.2);
            dust(at, RGB, 2.6f, 120, 2.5);
            p(at, "flash", 1, 0, 0);
            for (LivingEntity e : c.enemies(at, 5.5)) {
                c.hit(e, finaleDmg);
                c.pushAway(e, at, 1.3, 0.7);
                c.effect(e, "nausea", 120, 0);
            }
        }

        // ------------------------------------------------------------------------------ cleanup

        void cleanup() {
            if (cleaned) return;
            cleaned = true;
            for (Piece pc : pieces) {
                if (pc.display != null) kill(pc.display);
            }
            if (handL != null) handL.kill();
            if (handR != null) handR.kill();
            restoreGround();
        }

        /** Shows the real blocks again (read from the live world, so nothing can get out of sync). */
        void restoreGround() {
            if (restored) return;
            restored = true;
            ACTIVE.remove(this);
            boolean any = false;
            for (Piece pc : pieces) {
                if (!pc.hidden) continue;
                any = true;
                Location l = pc.block.getLocation();
                BlockData live = l.getBlock().getBlockData();
                for (Player v : viewers) {
                    if (v.isOnline()) v.sendBlockChange(l, live);
                }
            }
            if (any) {
                sound(origin, "block.stone.place", 1.2f, 0.7f);
                p(origin.clone().add(0, 0.3, 0), "poof", 20, 3.0, 0.05);
            }
        }
    }
}
