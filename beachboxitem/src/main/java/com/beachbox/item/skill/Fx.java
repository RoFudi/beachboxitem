package com.beachbox.item.skill;

import com.beachbox.item.BeachBoxItem;
import com.beachbox.item.util.Registries;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;

/**
 * Visual effect engine.
 * <ul>
 *   <li>Every display pops in (scale from ~0) and fades out (scale to ~0) instead of appearing / vanishing abruptly.</li>
 *   <li>Motion uses client side interpolation (teleport duration / transformation interpolation) so it stays smooth
 *       at any frame rate.</li>
 *   <li>High level building blocks: expanding rings, pillars, beams, rays, comet trails, flashes, orbs, bursts.</li>
 * </ul>
 * Sounds are addressed by vanilla id and particles by vanilla key, keeping the plugin version independent.
 */
public final class Fx {

    /** Ticks a display needs to pop in. */
    public static final int POP = 3;
    /** Ticks a display needs to fade out. */
    public static final int FADE = 4;

    private static BeachBoxItem plugin;
    private static final Set<Entity> TRACKED = ConcurrentHashMap.newKeySet();

    private Fx() {
    }

    public static void init(BeachBoxItem p) {
        plugin = p;
    }

    /** Removes every display that is still alive (plugin shutdown). */
    public static void cleanup() {
        for (Entity e : TRACKED) {
            try {
                e.remove();
            } catch (Throwable ignored) {
                // region thread mismatch on Folia during shutdown, entities are not persistent anyway
            }
        }
        TRACKED.clear();
    }

    public static ThreadLocalRandom rng() {
        return ThreadLocalRandom.current();
    }

    // =============================================================================== particles

    public static void p(Location l, String id, int count, double dx, double dy, double dz, double speed) {
        Particle part = Registries.particle(id);
        if (part == null || l.getWorld() == null) return;
        try {
            l.getWorld().spawnParticle(part, l, count, dx, dy, dz, speed);
        } catch (Throwable ignored) {
            // particle needs extra data on this version
        }
    }

    public static void p(Location l, String id, int count, double spread, double speed) {
        p(l, id, count, spread, spread, spread, speed);
    }

    /** Directional particles (count 0 trick): {@code n} particles flying along {@code dir}. */
    public static void stream(Location from, Vector dir, String id, int n, double speed) {
        for (int i = 0; i < n; i++) p(from, id, 0, dir.getX(), dir.getY(), dir.getZ(), speed);
    }

    public static void dust(Location l, int rgb, float size, int count, double spread) {
        Particle part = Registries.particle("dust");
        if (part == null || l.getWorld() == null) return;
        try {
            l.getWorld().spawnParticle(part, l, count, spread, spread, spread, 0,
                    new Particle.DustOptions(Color.fromRGB(rgb & 0xFFFFFF), size));
        } catch (Throwable ignored) {
            // ignore
        }
    }

    public static void dust2(Location l, int from, int to, float size, int count, double spread) {
        Particle part = Registries.particle("dust_color_transition");
        if (part == null || l.getWorld() == null) return;
        try {
            l.getWorld().spawnParticle(part, l, count, spread, spread, spread, 0,
                    new Particle.DustTransition(Color.fromRGB(from & 0xFFFFFF), Color.fromRGB(to & 0xFFFFFF), size));
        } catch (Throwable ignored) {
            // ignore
        }
    }

    public static void blockParticle(Location l, Material m, int count, double spread) {
        Particle part = Registries.particle("block");
        if (part == null || l.getWorld() == null) return;
        try {
            l.getWorld().spawnParticle(part, l, count, spread, spread, spread, 0.05, m.createBlockData());
        } catch (Throwable ignored) {
            // ignore
        }
    }

    // ================================================================================== sound

    public static void sound(Location l, String id, double volume, double pitch) {
        sound(l, id, (float) volume, (float) pitch);
    }

    public static void sound(Location l, String id, float volume, float pitch) {
        World w = l.getWorld();
        if (w == null) return;
        try {
            w.playSound(l, id, SoundCategory.PLAYERS, volume, pitch);
        } catch (Throwable ignored) {
            // ignore
        }
    }

    // ============================================================================= transforms

    /** Transformation for a block display so that the block is centred on the entity position. */
    public static Transformation blockTf(Vector3f scale, Quaternionf rot, Vector3f offset) {
        Vector3f t = new Vector3f(scale).mul(-0.5f).rotate(rot).add(offset);
        return new Transformation(t, new Quaternionf(rot), new Vector3f(scale), new Quaternionf());
    }

    public static Transformation itemTf(Vector3f scale, Quaternionf rot, Vector3f offset) {
        return new Transformation(new Vector3f(offset), new Quaternionf(rot), new Vector3f(scale), new Quaternionf());
    }

    /** A box that starts at the entity position and extends {@code len} along the rotated +Z axis. */
    public static Transformation beamTf(Quaternionf rot, float thick, float len) {
        Vector3f shift = new Vector3f(-thick / 2f, -thick / 2f, 0).rotate(rot);
        return new Transformation(shift, new Quaternionf(rot), new Vector3f(thick, thick, len), new Quaternionf());
    }

    public static Vector3f v3(float x, float y, float z) {
        return new Vector3f(x, y, z);
    }

    public static Vector3f v3(double x, double y, double z) {
        return new Vector3f((float) x, (float) y, (float) z);
    }

    public static float f(double d) {
        return (float) d;
    }

    public static Vector3f v3(Vector v) {
        return new Vector3f((float) v.getX(), (float) v.getY(), (float) v.getZ());
    }

    public static Quaternionf rotY(double rad) {
        return new Quaternionf().rotateY((float) rad);
    }

    public static Quaternionf rotX(double rad) {
        return new Quaternionf().rotateX((float) rad);
    }

    public static Quaternionf rotZ(double rad) {
        return new Quaternionf().rotateZ((float) rad);
    }

    public static Quaternionf euler(double x, double y, double z) {
        return new Quaternionf().rotateXYZ((float) x, (float) y, (float) z);
    }

    /** Rotation that turns the local +Z axis into {@code dir}. */
    public static Quaternionf align(Vector dir) {
        Vector3f d = v3(dir);
        if (d.lengthSquared() < 1.0E-6f) return new Quaternionf();
        return new Quaternionf().rotationTo(new Vector3f(0, 0, 1), d.normalize());
    }

    /** Rotation for a diagonal sword icon so that its tip points along {@code dir}. */
    public static Quaternionf tip(Vector dir) {
        Vector3f d = v3(dir);
        if (d.lengthSquared() < 1.0E-6f) return new Quaternionf();
        return new Quaternionf().rotationTo(new Vector3f(0, 1, 0), d.normalize()).rotateZ((float) (-Math.PI / 4));
    }

    private static Transformation shrunk(Display d, Transformation t, float k) {
        Vector3f scale = new Vector3f(t.getScale()).mul(k);
        Quaternionf left = new Quaternionf(t.getLeftRotation());
        Vector3f trans;
        if (d instanceof BlockDisplay) {
            Vector3f center = new Vector3f(t.getScale()).mul(0.5f).rotate(left).add(t.getTranslation());
            trans = new Vector3f(scale).mul(0.5f).rotate(left).negate().add(center);
        } else {
            trans = new Vector3f(t.getTranslation());
        }
        return new Transformation(trans, left, scale, new Quaternionf(t.getRightRotation()));
    }

    // ================================================================================= spawning

    private static void configure(Display d, int teleport) {
        d.setPersistent(false);
        d.setInvulnerable(true);
        d.setBrightness(new Display.Brightness(15, 15));
        d.setShadowRadius(0f);
        d.setShadowStrength(0f);
        d.setViewRange(1.6f);
        d.setInterpolationDuration(0);
        d.setTeleportDuration(Math.max(0, Math.min(59, teleport)));
    }

    private static void schedule(Display d, int life, boolean fx) {
        TRACKED.add(d);
        if (life > 0) {
            if (fx && life > FADE + POP + 1) plugin.scheduler().entityLater(d, life - FADE, () -> fade(d));
            plugin.scheduler().entityLater(d, life, () -> killNow(d));
        }
    }

    private static void fade(Display d) {
        if (!d.isValid()) return;
        Transformation cur = d.getTransformation();
        d.setInterpolationDelay(0);
        d.setInterpolationDuration(FADE);
        d.setTransformation(shrunk(d, cur, 0.03f));
    }

    /** Fades the entity out and removes it. */
    public static void kill(Entity e) {
        if (e == null) return;
        if (e instanceof Display d && d.isValid()) {
            fade(d);
            plugin.scheduler().entityLater(e, FADE + 1, () -> killNow(e));
        } else {
            killNow(e);
        }
    }

    public static void killNow(Entity e) {
        if (e == null) return;
        TRACKED.remove(e);
        try {
            if (e.isValid()) e.remove();
        } catch (Throwable ignored) {
            // already gone
        }
    }

    /** Block display with pop-in and fade-out. Do not animate it during its first {@link #POP} ticks. */
    public static BlockDisplay block(Location loc, BlockData data, Transformation tf, int life) {
        BlockDisplay d = loc.getWorld().spawn(upright(loc), BlockDisplay.class, e -> {
            e.setBlock(data);
            e.setTransformation(shrunk(e, tf, 0.04f));
            configure(e, 2);
        });
        schedule(d, life, true);
        plugin.scheduler().entityLater(d, 1, () -> {
            if (!d.isValid()) return;
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(POP);
            d.setTransformation(tf);
        });
        return d;
    }

    public static BlockDisplay block(Location loc, Material m, Transformation tf, int life) {
        return block(loc, m.createBlockData(), tf, life);
    }

    public static BlockDisplay block(Location loc, Material m, float sx, float sy, float sz, int life) {
        return block(loc, m.createBlockData(), blockTf(v3(sx, sy, sz), new Quaternionf(), new Vector3f()), life);
    }

    public static BlockDisplay block(Location loc, Material m, double sx, double sy, double sz, int life) {
        return block(loc, m.createBlockData(), blockTf(v3(sx, sy, sz), new Quaternionf(), new Vector3f()), life);
    }

    /** Block display exactly as given (no pop, no fade) - for pieces that run their own animation. */
    public static BlockDisplay rawBlock(Location loc, BlockData data, Transformation tf, int life) {
        BlockDisplay d = loc.getWorld().spawn(upright(loc), BlockDisplay.class, e -> {
            e.setBlock(data);
            e.setTransformation(tf);
            configure(e, 2);
        });
        schedule(d, life, false);
        return d;
    }

    public static BlockDisplay rawBlock(Location loc, Material m, Transformation tf, int life) {
        return rawBlock(loc, m.createBlockData(), tf, life);
    }

    /** Item display with pop-in and fade-out. */
    public static ItemDisplay item(Location loc, ItemStack stack, Transformation tf, int life) {
        ItemDisplay d = loc.getWorld().spawn(upright(loc), ItemDisplay.class, e -> {
            e.setItemStack(stack);
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            e.setTransformation(shrunk(e, tf, 0.04f));
            configure(e, 2);
        });
        schedule(d, life, true);
        plugin.scheduler().entityLater(d, 1, () -> {
            if (!d.isValid()) return;
            d.setInterpolationDelay(0);
            d.setInterpolationDuration(POP);
            d.setTransformation(tf);
        });
        return d;
    }

    public static ItemDisplay item(Location loc, ItemStack stack, float scale, int life) {
        return item(loc, stack, itemTf(v3(scale, scale, scale), new Quaternionf(), new Vector3f()), life);
    }

    public static ItemDisplay item(Location loc, ItemStack s, double scale, int life) {
        return item(loc, s, (float) scale, life);
    }

    public static ItemDisplay item(Location loc, Material m, double scale, int life) {
        return item(loc, new ItemStack(m), (float) scale, life);
    }

    public static ItemDisplay rawItem(Location loc, ItemStack stack, Transformation tf, int life) {
        ItemDisplay d = loc.getWorld().spawn(upright(loc), ItemDisplay.class, e -> {
            e.setItemStack(stack);
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            e.setTransformation(tf);
            configure(e, 2);
        });
        schedule(d, life, false);
        return d;
    }

    public static void glow(Display d, int rgb) {
        d.setGlowing(true);
        d.setGlowColorOverride(Color.fromRGB(rgb & 0xFFFFFF));
    }

    // ================================================================================ animation

    /** Interpolates a freshly spawned display (runs one tick later so the client has the spawn state). */
    public static void animate(Display d, int ticks, Transformation target) {
        plugin.scheduler().entityLater(d, 1, () -> apply(d, ticks, target));
    }

    public static void animateBlock(BlockDisplay d, int ticks, Vector3f scale, Quaternionf rot, Vector3f offset) {
        animate(d, ticks, blockTf(scale, rot, offset));
    }

    public static void animateItem(ItemDisplay d, int ticks, Vector3f scale, Quaternionf rot, Vector3f offset) {
        animate(d, ticks, itemTf(scale, rot, offset));
    }

    /** Immediate interpolation for displays that have been alive for at least one tick (use inside loops). */
    public static void apply(Display d, int ticks, Transformation tf) {
        if (d == null || !d.isValid()) return;
        d.setInterpolationDelay(0);
        d.setInterpolationDuration(Math.max(1, ticks));
        d.setTransformation(tf);
    }

    public static void applyBlock(BlockDisplay d, int ticks, Vector3f scale, Quaternionf rot, Vector3f offset) {
        apply(d, ticks, blockTf(scale, rot, offset));
    }

    public static void applyItem(ItemDisplay d, int ticks, Vector3f scale, Quaternionf rot, Vector3f offset) {
        apply(d, ticks, itemTf(scale, rot, offset));
    }

    /** Moves an entity (smooth for displays thanks to the teleport duration). */
    public static void move(Entity e, Location to) {
        if (e == null || !e.isValid()) return;
        plugin.scheduler().teleport(e, e instanceof Display ? upright(to) : to.clone());
    }

    /**
     * A copy of the location without yaw / pitch. A display entity rotates by its own yaw / pitch, and the locations
     * the skills use (player eye / feet) carry the player's rotation - every direction that is computed in world space
     * would be rotated a second time and end up pointing somewhere else.
     */
    public static Location upright(Location l) {
        Location c = l.clone();
        c.setYaw(0f);
        c.setPitch(0f);
        return c;
    }

    public static void later(Entity e, long ticks, Runnable r) {
        plugin.scheduler().entityLater(e, ticks, r);
    }

    // ============================================================================== composites

    /** Thin rotated box between two points (laser, lightning, beam). Fades by thinning out. */
    public static BlockDisplay beam(Location a, Location b, float thickness, Material m, int life, boolean fade) {
        Vector dir = b.toVector().subtract(a.toVector());
        double len = dir.length();
        if (len < 0.05) return null;
        Quaternionf rot = align(dir);
        BlockDisplay bd = rawBlock(a, m.createBlockData(), beamTf(rot, thickness, (float) len), life + 2);
        if (fade && life > 1) animate(bd, life, beamTf(rot, 0.001f, (float) len));
        return bd;
    }

    /** A beam that shoots out from {@code a} to {@code b} in two ticks and then thins out. */
    public static BlockDisplay beamGrow(Location a, Location b, float thickness, Material m, int life) {
        Vector dir = b.toVector().subtract(a.toVector());
        double len = dir.length();
        if (len < 0.05) return null;
        Quaternionf rot = align(dir);
        BlockDisplay bd = rawBlock(a, m.createBlockData(), beamTf(rot, thickness, 0.05f), life + 4);
        animate(bd, 2, beamTf(rot, thickness, (float) len));
        later(bd, 3, () -> apply(bd, Math.max(1, life - 2), beamTf(rot, 0.001f, (float) len)));
        return bd;
    }

    /** Star of beams radiating from a point (impact flash). */
    public static void rays(Location c, Material m, int n, double len, float thick, int life) {
        for (int i = 0; i < n; i++) {
            double y = rng().nextDouble(-0.2, 1.0);
            double a = rng().nextDouble(Math.PI * 2);
            double rr = Math.sqrt(Math.max(0, 1 - y * y));
            Vector d = new Vector(Math.cos(a) * rr, y, Math.sin(a) * rr);
            beamGrow(c, c.clone().add(d.multiply(len * rng().nextDouble(0.55, 1.0))), thick, m, life);
        }
    }

    /** Short bright star flash: two crossed cubes that burst open and shrink away. */
    public static void flash(Location at, Material m, float size, int ticks) {
        for (int k = 0; k < 2; k++) {
            Quaternionf q = k == 0 ? euler(0.78, 0.78, rng().nextDouble(0, 1.5)) : euler(rng().nextDouble(0, 1.5), 0.78, 0.78);
            float sz = k == 0 ? size : size * 0.8f;
            BlockDisplay d = rawBlock(at, m.createBlockData(), blockTf(v3(0.1f, 0.1f, 0.1f), q, v3(0, 0, 0)), ticks + 6);
            animate(d, 2, blockTf(v3(sz, sz, sz), q, v3(0, 0, 0)));
            later(d, 3, () -> apply(d, Math.max(2, ticks), blockTf(v3(0.02f, 0.02f, 0.02f), euler(1.4, 0.4, 0.8), v3(0, 0, 0))));
        }
    }

    /** Comet tail piece: a cube that shrinks away where the projectile has been. */
    public static void trail(Location at, Material m, float size, int life) {
        Quaternionf q = euler(rng().nextDouble(6.28), rng().nextDouble(6.28), rng().nextDouble(6.28));
        BlockDisplay d = rawBlock(at, m.createBlockData(), blockTf(v3(size, size, size), q, v3(0, 0, 0)), life + 3);
        animate(d, life, blockTf(v3(0.02f, 0.02f, 0.02f), q, v3(0, size * 0.4f, 0)));
    }

    /** Grows a pillar upwards and thins it out afterwards (beacon, lightning glow, smoke column). */
    public static BlockDisplay pillar(Location base, Material m, float width, float height, int ticks) {
        Quaternionf id = new Quaternionf();
        BlockDisplay d = rawBlock(base, m.createBlockData(), blockTf(v3(width * 0.3f, 0.1f, width * 0.3f), id, v3(0, 0.05f, 0)), ticks + 6);
        animate(d, 3, blockTf(v3(width, height, width), id, v3(0, height / 2f, 0)));
        later(d, 4, () -> apply(d, Math.max(2, ticks - 4), blockTf(v3(0.02f, height, 0.02f), id, v3(0, height / 2f, 0))));
        return d;
    }

    /**
     * A ring of segments that moves from radius {@code r0} to {@code r1} while facing {@code normal}.
     * Radial = thickness inside the ring plane, depth = thickness along the normal.
     */
    public static void ringFacing(Location c, Vector normal, Material m, double r0, double r1, int ticks,
                                  float radial, float depth, int segs) {
        ringTravel(c, normal, new Material[]{m}, r0, r1, 0, 0, 0, ticks, radial, depth, segs);
    }

    /**
     * A ring of segments that, over {@code ticks}, grows from radius {@code r0} to {@code r1}, slides along its axis
     * from {@code d0} to {@code d1} and twists by {@code spin} radians, then fades. Segment {@code i} uses
     * {@code mats[i % mats.length]}, so several materials give a patterned (glyph) band. Keep {@code |spin|} below
     * about 0.5: the client interpolates linearly between the two states.
     */
    public static void ringTravel(Location c, Vector normal, Material[] mats, double r0, double r1, double d0, double d1,
                                  double spin, int ticks, float radial, float depth, int segs) {
        Quaternionf q = align(normal);
        double a0 = Math.max(0.12, r0);
        double a1 = Math.max(0.12, r1);
        for (int i = 0; i < segs; i++) {
            double a = Math.PI * 2 * i / segs;
            double b = a + spin;
            Quaternionf rot0 = new Quaternionf(q).mul(new Quaternionf().rotateZ((float) (a + Math.PI / 2)));
            Quaternionf rot1 = new Quaternionf(q).mul(new Quaternionf().rotateZ((float) (b + Math.PI / 2)));
            float len0 = (float) (Math.PI * 2 * a0 / segs * 1.3);
            float len1 = (float) (Math.PI * 2 * a1 / segs * 1.3);
            Vector3f off0 = new Vector3f((float) (Math.cos(a) * a0), (float) (Math.sin(a) * a0), (float) d0).rotate(q);
            Vector3f off1 = new Vector3f((float) (Math.cos(b) * a1), (float) (Math.sin(b) * a1), (float) d1).rotate(q);
            Material m = mats[i % mats.length];
            BlockDisplay d = rawBlock(c, m.createBlockData(), blockTf(v3(len0, radial * 0.3f, depth * 0.3f), rot0, off0), ticks + FADE + 4);
            animate(d, ticks, blockTf(v3(len1, radial, depth), rot1, off1));
            later(d, ticks + 1, () -> apply(d, FADE, blockTf(v3(len1, 0.02f, 0.02f), rot1, off1)));
        }
    }

    /** Flat shockwave ring on the ground expanding from {@code r0} to {@code r1}. */
    public static void waveRing(Location c, Material m, double r0, double r1, int ticks, float radial, float height) {
        int segs = (int) Math.max(18, Math.min(44, Math.max(r0, r1) * 4.5));
        ringFacing(c.clone().add(0, height / 2f + 0.04, 0), new Vector(0, 1, 0), m, r0, r1, ticks, radial, height, segs);
    }

    public static void waveRing(Location c, Material m, double radius, int ticks, float radial, float height) {
        waveRing(c, m, 0.3, radius, ticks, radial, height);
    }

    /** Cubes flying out of a point on a fibonacci sphere while shrinking and spinning. */
    public static void sphereBurst(Location c, Material m, int n, double radius, float size, int ticks) {
        double golden = Math.PI * (3 - Math.sqrt(5));
        for (int i = 0; i < n; i++) {
            double y = 1 - (i / (double) Math.max(1, n - 1)) * 2;
            double rr = Math.sqrt(Math.max(0, 1 - y * y));
            double th = golden * i;
            Vector d = new Vector(Math.cos(th) * rr, y, Math.sin(th) * rr).multiply(radius * rng().nextDouble(0.7, 1.0));
            Quaternionf q = euler(rng().nextDouble(6.28), rng().nextDouble(6.28), rng().nextDouble(6.28));
            BlockDisplay b = rawBlock(c, m.createBlockData(), blockTf(v3(size, size, size), new Quaternionf(), v3(0, 0, 0)), ticks + 4);
            animate(b, ticks, blockTf(v3(0.02f, 0.02f, 0.02f), q, v3(d)));
        }
    }

    /** Random hemisphere burst of cubes (debris). */
    public static void burst(Location c, Material m, int n, double dist, float size, int ticks) {
        for (int i = 0; i < n; i++) {
            Vector v = new Vector(rng().nextDouble(-1, 1), rng().nextDouble(0.1, 1.2), rng().nextDouble(-1, 1));
            if (v.lengthSquared() < 0.0001) v = new Vector(0, 1, 0);
            v.normalize().multiply(dist * rng().nextDouble(0.5, 1.0));
            Quaternionf q = euler(rng().nextDouble(6.28), rng().nextDouble(6.28), rng().nextDouble(6.28));
            BlockDisplay d = rawBlock(c, m.createBlockData(), blockTf(v3(size, size, size), new Quaternionf(), v3(0, 0, 0)), ticks + 4);
            animate(d, ticks, blockTf(v3(0.02f, 0.02f, 0.02f), q, v3(v)));
        }
    }

    /** A spike (ice, stone...) that grows out of the ground, stays for {@code life} ticks and sinks again. */
    public static BlockDisplay spike(Location base, Material m, float w, float h, int grow, int life) {
        Quaternionf tilt = euler(rng().nextDouble(-0.25, 0.25), rng().nextDouble(0, 6.28), rng().nextDouble(-0.25, 0.25));
        BlockDisplay d = rawBlock(base, m.createBlockData(), blockTf(v3(w, 0.02f, w), tilt, v3(0, 0.01f, 0)), life + grow + 10);
        animate(d, grow, blockTf(v3(w, h, w), tilt, v3(0, h / 2f, 0)));
        later(d, grow + life, () -> apply(d, 6, blockTf(v3(w, 0.02f, w), tilt, v3(0, 0.01f, 0))));
        return d;
    }

    /** A glowing sphere-ish projectile: spinning core inside a translucent shell. */
    public static Orb orb(Location at, Material core, Material shell, float size, int life) {
        BlockDisplay c = block(at, core.createBlockData(), blockTf(v3(size * 0.55f, size * 0.55f, size * 0.55f), new Quaternionf(), v3(0, 0, 0)), life);
        BlockDisplay s = block(at, shell.createBlockData(), blockTf(v3(size, size, size), new Quaternionf(), v3(0, 0, 0)), life);
        return new Orb(c, s, size);
    }

    public static final class Orb {
        private final BlockDisplay core;
        private final BlockDisplay shell;
        private final float size;

        Orb(BlockDisplay core, BlockDisplay shell, float size) {
            this.core = core;
            this.shell = shell;
            this.size = size;
        }

        public void move(Location l) {
            Fx.move(core, l);
            Fx.move(shell, l);
        }

        public void spin(int tick) {
            float pulse = 1f + (float) Math.sin(tick * 0.5) * 0.08f;
            applyBlock(core, 1, v3(size * 0.55f * pulse, size * 0.55f * pulse, size * 0.55f * pulse),
                    euler(tick * 0.35, tick * 0.5, tick * 0.2), v3(0, 0, 0));
            applyBlock(shell, 1, v3(size * pulse, size * pulse, size * pulse),
                    euler(-tick * 0.2, tick * 0.3, -tick * 0.15), v3(0, 0, 0));
        }

        public void kill() {
            Fx.kill(core);
            Fx.kill(shell);
        }
    }

    // ================================================================================ geometry

    public static void ring(Location c, double r, int points, Consumer<Location> f) {
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2 * i / points;
            f.accept(c.clone().add(Math.cos(a) * r, 0, Math.sin(a) * r));
        }
    }

    public static void line(Location a, Location b, double step, Consumer<Location> f) {
        Vector dir = b.toVector().subtract(a.toVector());
        double len = dir.length();
        if (len < 0.01) return;
        dir.normalize().multiply(step);
        Location cur = a.clone();
        for (double d = 0; d <= len; d += step) {
            f.accept(cur.clone());
            cur.add(dir);
        }
    }

    public static Vector rotateY(Vector v, double rad) {
        double cos = Math.cos(rad);
        double sin = Math.sin(rad);
        return new Vector(v.getX() * cos - v.getZ() * sin, v.getY(), v.getX() * sin + v.getZ() * cos);
    }

    /** Surface position below (or at) the given location. */
    public static Location ground(Location l) {
        Location c = l.clone();
        for (int i = 0; i < 10; i++) {
            if (!c.getBlock().isPassable()) {
                c.setY(c.getBlockY() + 1);
                return c;
            }
            c.subtract(0, 1, 0);
        }
        return l.clone();
    }

    /** First material that exists on this server version (for items renamed between versions). */
    public static Material mat(Material fallback, String... names) {
        for (String n : names) {
            Material m = Material.matchMaterial(n);
            if (m != null) return m;
        }
        return fallback;
    }
}
