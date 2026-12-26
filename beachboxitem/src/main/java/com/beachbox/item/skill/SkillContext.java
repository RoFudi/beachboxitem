package com.beachbox.item.skill;

import com.beachbox.item.BeachBoxItem;
import com.beachbox.item.combat.DamageGuard;
import com.beachbox.item.stat.StatType;
import com.beachbox.item.stat.Stats;
import com.beachbox.item.util.ActionBar;
import com.beachbox.item.util.Registries;
import com.beachbox.item.util.Text;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.IntPredicate;

/** Everything a skill needs while it is being cast: caster, level, targeting, damage and scheduling helpers. */
public final class SkillContext {

    private final BeachBoxItem plugin;
    public final Player player;
    public final int level;
    public final ItemStack item;
    private final Stats stats;

    public SkillContext(BeachBoxItem plugin, Player player, int level, ItemStack item, Stats stats) {
        this.plugin = plugin;
        this.player = player;
        this.level = Math.max(1, level);
        this.item = item;
        this.stats = stats;
    }

    // --------------------------------------------------------------------------------- positions

    public Location eye() {
        return player.getEyeLocation();
    }

    public Vector dir() {
        return player.getEyeLocation().getDirection().normalize();
    }

    /** Horizontal look direction (never zero). */
    public Vector flatDir() {
        Vector d = dir();
        d.setY(0);
        if (d.lengthSquared() < 1.0E-4) d = new Vector(0, 0, 1);
        return d.normalize();
    }

    public Location loc() {
        return player.getLocation();
    }

    public World world() {
        return player.getWorld();
    }

    // ----------------------------------------------------------------------------------- scaling

    public double scale(double base, double perLevel) {
        return base + perLevel * (level - 1);
    }

    public int count(int base, double perLevel, int cap) {
        return (int) Math.min(cap, Math.round(base + perLevel * (level - 1)));
    }

    // --------------------------------------------------------------------------------- targeting

    public boolean isEnemy(Entity e) {
        if (!(e instanceof LivingEntity le) || e.equals(player) || e instanceof ArmorStand) return false;
        if (!le.isValid() || le.isDead()) return false;
        if (e instanceof Player pl) {
            if (pl.getGameMode() == GameMode.SPECTATOR) return false;
            if (!plugin.getConfig().getBoolean("skills.affect-players", true)) return false;
        }
        if (e instanceof Tameable t && player.getUniqueId().equals(t.getOwnerUniqueId())) return false;
        return true;
    }

    public List<LivingEntity> enemies(Location center, double radius) {
        List<LivingEntity> out = new ArrayList<>();
        if (center.getWorld() == null) return out;
        double r2 = (radius + 0.4) * (radius + 0.4);
        for (Entity e : center.getWorld().getNearbyEntities(center, radius, radius, radius)) {
            if (!isEnemy(e)) continue;
            LivingEntity le = (LivingEntity) e;
            if (le.getBoundingBox().getCenter().distanceSquared(center.toVector()) <= r2) out.add(le);
        }
        out.sort(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(center)));
        return out;
    }

    public List<Player> allies(Location center, double radius) {
        List<Player> out = new ArrayList<>();
        out.add(player);
        double r2 = radius * radius;
        for (Player p : center.getWorld().getPlayers()) {
            if (p.equals(player) || p.getGameMode() == GameMode.SPECTATOR) continue;
            if (p.getLocation().distanceSquared(center) <= r2) out.add(p);
        }
        return out;
    }

    /** Entity under the crosshair. */
    public LivingEntity targetEntity(double range) {
        RayTraceResult r = world().rayTraceEntities(eye(), dir(), range, 0.7, this::isEnemy);
        if (r == null || !(r.getHitEntity() instanceof LivingEntity le)) return null;
        return le;
    }

    /** Crosshair target, or the closest enemy around the caster. */
    public LivingEntity targetOrNearest(double lookRange, double nearRadius) {
        LivingEntity t = targetEntity(lookRange);
        if (t != null) return t;
        List<LivingEntity> near = enemies(loc(), nearRadius);
        return near.isEmpty() ? null : near.get(0);
    }

    /** Point the player is looking at (entity, block or the end of the range). */
    public Location aim(double range) {
        RayTraceResult r = world().rayTrace(eye(), dir(), range, FluidCollisionMode.NEVER, true, 0.4, this::isEnemy);
        if (r == null) return eye().add(dir().multiply(range));
        return r.getHitPosition().toLocation(world());
    }

    public static Location center(LivingEntity e) {
        return e.getBoundingBox().getCenter().toLocation(e.getWorld());
    }

    // ---------------------------------------------------------------------------- damage & buffs

    public void hit(LivingEntity target, double base) {
        double mult = (1 + stats.pct(StatType.SKILL_DAMAGE)) * (1 + stats.pct(StatType.MAGIC_DAMAGE)) * (1 + stats.pct(StatType.ABILITY_POWER));
        boolean crit = stats.roll(StatType.SKILL_CRITICAL_STRIKE_CHANCE);
        if (crit) {
            mult *= (plugin.getConfig().getDouble("combat.base-crit-power", 150) + stats.get(StatType.SKILL_CRITICAL_STRIKE_POWER)) / 100.0;
        }
        double dmg = Math.max(0.5, base * mult);
        DamageGuard.run(DamageGuard.Mode.SKILL, () -> {
            target.setNoDamageTicks(0);
            target.damage(dmg, player);
        });
        double vamp = stats.get(StatType.SPELL_VAMPIRISM);
        if (vamp > 0) heal(player, dmg * vamp / 100.0);
        if (crit) Fx.p(center(target), "crit", 14, 0.3, 0.3, 0.3, 0.25);
    }

    public void heal(LivingEntity e, double amount) {
        if (e.isDead() || amount <= 0) return;
        Attribute a = Registries.attribute("max_health");
        AttributeInstance inst = a == null ? null : e.getAttribute(a);
        double max = inst == null ? 20 : inst.getValue();
        e.setHealth(Math.max(0.1, Math.min(max, e.getHealth() + amount)));
    }

    public void effect(LivingEntity e, String id, int ticks, int amplifier) {
        PotionEffectType t = Registries.effect(id);
        if (t == null) return;
        e.addPotionEffect(new PotionEffect(t, Math.max(1, ticks), Math.max(0, amplifier), false, true, true));
    }

    public void push(LivingEntity e, Vector v) {
        Vector c = v.clone();
        if (c.length() > 2.5) c.normalize().multiply(2.5);
        e.setVelocity(c);
    }

    /** Horizontal push away from {@code from} with an upward kick. */
    public void pushAway(LivingEntity e, Location from, double strength, double lift) {
        Vector v = e.getLocation().toVector().subtract(from.toVector());
        v.setY(0);
        if (v.lengthSquared() < 1.0E-4) v = new Vector(rand(), 0, rand());
        v.normalize().multiply(strength).setY(lift);
        push(e, v);
    }

    private static double rand() {
        return Fx.rng().nextDouble(-1, 1);
    }

    // ---------------------------------------------------------------------------------- schedule

    public void later(long ticks, Runnable r) {
        plugin.scheduler().entityLater(player, ticks, r);
    }

    /** Runs {@code body(i)} every {@code period} ticks, at most {@code count} times; return false to stop early. */
    public void loop(long period, int count, IntPredicate body) {
        int[] n = {0};
        plugin.scheduler().entityTimer(player, 1, period, h -> {
            int i = n[0]++;
            if (i >= count) {
                h.cancel();
                return;
            }
            if (!body.test(i)) h.cancel();
        });
    }

    public void msg(String key, String... placeholders) {
        ActionBar.send(player, plugin.messages().getSmall(key, placeholders));
    }
}
