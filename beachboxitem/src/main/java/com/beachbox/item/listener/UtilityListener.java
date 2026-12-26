package com.beachbox.item.listener;

import com.beachbox.item.BeachBoxItem;
import com.beachbox.item.manager.StatManager;
import com.beachbox.item.skill.Fx;
import com.beachbox.item.stat.StatType;
import com.beachbox.item.stat.Stats;
import org.bukkit.Location;
import com.beachbox.item.util.Registries;
import org.bukkit.block.BlockState;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerExpChangeEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.FurnaceRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/** Experience, durability, autosmelt, arrows, soulbound and player lifecycle. */
public final class UtilityListener implements Listener {

    private final BeachBoxItem plugin;
    private final Map<Material, Material> smelt = new ConcurrentHashMap<>();
    private boolean smeltLoaded = false;

    public UtilityListener(BeachBoxItem plugin) {
        this.plugin = plugin;
    }

    // ----------------------------------------------------------------------------- lifecycle

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) {
        plugin.players().start(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        plugin.players().stop(p);
        plugin.cooldowns().clear(p.getUniqueId());
        plugin.mana().forget(p.getUniqueId());
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent e) {
        plugin.stats().invalidate(e.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onHeld(PlayerItemHeldEvent e) {
        Player p = e.getPlayer();
        plugin.stats().invalidate(p.getUniqueId());
        // the new item is in the hand one tick after the event
        plugin.scheduler().entityLater(p, 1, () -> plugin.players().refresh(p));
    }

    // -------------------------------------------------------------------------------- stats

    @EventHandler(ignoreCancelled = true)
    public void onExp(PlayerExpChangeEvent e) {
        double bonus = plugin.stats().of(e.getPlayer()).get(StatType.ADDITIONAL_EXPERIENCE);
        if (bonus != 0 && e.getAmount() > 0) {
            e.setAmount((int) Math.max(1, Math.round(e.getAmount() * (1 + bonus / 100.0))));
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onItemDamage(PlayerItemDamageEvent e) {
        ItemStack item = e.getItem();
        if (item == null || !item.hasItemMeta()) return;
        double chance = com.beachbox.item.data.ItemData.readStats(item).getOrDefault(StatType.DURABILITY_SAVE_CHANCE, 0.0);
        if (chance > 0 && ThreadLocalRandom.current().nextDouble() * 100 < chance) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent e) {
        if (!(e.getEntity() instanceof LivingEntity shooter)) return;
        double v = plugin.stats().of(shooter).get(StatType.ARROW_VELOCITY);
        if (v == 0) return;
        Entity proj = e.getProjectile();
        Vector vel = proj.getVelocity().multiply(Math.max(0.1, 1 + v / 100.0));
        proj.setVelocity(vel);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent e) {
        if (e.getKeepInventory()) return;
        Player p = e.getEntity();
        List<ItemStack> keep = new ArrayList<>();
        Iterator<ItemStack> it = e.getDrops().iterator();
        while (it.hasNext()) {
            ItemStack drop = it.next();
            if (drop == null || !drop.hasItemMeta()) continue;
            if (com.beachbox.item.data.ItemData.readStats(drop).getOrDefault(StatType.SOULBOUND, 0.0) > 0) {
                keep.add(drop);
                it.remove();
            }
        }
        if (!keep.isEmpty()) e.getItemsToKeep().addAll(keep);
        plugin.stats().invalidate(p.getUniqueId());
    }

    // ------------------------------------------------------------------------- pickaxe drop stats

    private static final List<String> ORE_DROPS = List.of(
            "COAL", "RAW_IRON", "RAW_COPPER", "RAW_GOLD", "IRON_INGOT", "GOLD_INGOT", "COPPER_INGOT",
            "DIAMOND", "EMERALD", "LAPIS_LAZULI", "REDSTONE", "QUARTZ", "AMETHYST_SHARD",
            "NETHERITE_SCRAP", "NETHERITE_INGOT", "ANCIENT_DEBRIS");

    private static boolean isOreDrop(Material m) {
        if (m == null) return false;
        String name = m.name();
        if (name.endsWith("_ORE")) return true;
        for (String ore : ORE_DROPS) if (name.equals(ore)) return true;
        return false;
    }

    @EventHandler(ignoreCancelled = true)
    public void onMiningDrops(BlockDropItemEvent e) {
        if (plugin.getConfig().getBoolean("debug", false)) {
            plugin.getLogger().info("[mining] event fired held="
                    + e.getPlayer().getInventory().getItemInMainHand().getType()
                    + " items=" + e.getItems().size() + " block=" + e.getBlockState().getType());
        }
        Player p = e.getPlayer();
        if (!StatManager.isPickaxe(p.getInventory().getItemInMainHand())) return;
        Stats s = plugin.stats().of(p);
        double silk = s.get(StatType.SILK_TOUCH_CHANCE);
        double dbl = s.get(StatType.DOUBLE_DROP_CHANCE);
        double fortune = s.get(StatType.MINING_FORTUNE);
        if (plugin.getConfig().getBoolean("debug", false)) {
            plugin.getLogger().info("[mining] pickaxe=" + StatManager.isPickaxe(p.getInventory().getItemInMainHand())
                    + " items=" + e.getItems().size() + " fortune=" + fortune + " dbl=" + dbl + " silk=" + silk
                    + " block=" + e.getBlockState().getType() + " stats=" + s.raw());
        }
        if (silk <= 0 && dbl <= 0 && fortune <= 0) return;

        List<Item> drops = new ArrayList<>(e.getItems());
        if (drops.isEmpty()) return;
        BlockState broken = e.getBlockState();
        World w = broken.getWorld();
        Location spot = broken.getLocation().add(0.5, 0.5, 0.5);
        boolean silkApplied = false;

        // silk touch: swap the drop entities for the block itself
        if (silk > 0 && !(broken instanceof org.bukkit.inventory.InventoryHolder)
                && ThreadLocalRandom.current().nextDouble() * 100 < silk) {
            Enchantment silkTouch = Registries.enchantment("silk_touch");
            if (silkTouch != null) {
                ItemStack tool = new ItemStack(Material.DIAMOND_PICKAXE);
                tool.addUnsafeEnchantment(silkTouch, 1);
                Iterator<ItemStack> next = broken.getDrops(tool).iterator();
                if (next.hasNext()) {
                    drops.get(0).setItemStack(next.next());
                    for (int i = 1; i < drops.size(); i++) drops.get(i).remove();
                    while (next.hasNext()) w.dropItemNaturally(spot, next.next());
                    silkApplied = true;
                    Fx.p(spot, "enchant", 14, 0.3, 0.2, 0.3, 0.1);
                }
            }
        }

        // mining fortune: extra roll of the ore drops
        if (!silkApplied && fortune > 0) {
            List<ItemStack> extra = new ArrayList<>();
            for (Item it : drops) {
                ItemStack stack = it.getItemStack();
                if (isOreDrop(stack.getType())) extra.add(stack.clone());
            }
            if (!extra.isEmpty() && ThreadLocalRandom.current().nextDouble() < fortune / (fortune + 2.0)) {
                for (ItemStack stack : extra) w.dropItemNaturally(spot, stack);
                Fx.p(spot, "happy_villager", 8, 0.3, 0.2, 0.3, 0);
            }
        }

        // double drop: duplicate every drop
        if (dbl > 0 && ThreadLocalRandom.current().nextDouble() * 100 < dbl) {
            for (Item it : drops) w.dropItemNaturally(spot, it.getItemStack().clone());
            Fx.p(spot, "end_rod", 8, 0.3, 0.2, 0.3, 0);
        }
    }

    // ------------------------------------------------------------------------------ autosmelt

    @EventHandler(ignoreCancelled = true)
    public void onDrop(BlockDropItemEvent e) {
        Stats s = plugin.stats().of(e.getPlayer());
        if (!s.has(StatType.AUTOSMELT)) return;
        loadSmelting();
        for (Item item : e.getItems()) {
            ItemStack st = item.getItemStack();
            Material result = smelt.get(st.getType());
            if (result == null) continue;
            ItemStack out = new ItemStack(result, st.getAmount());
            item.setItemStack(out);
            smeltFx(item);
        }
    }

    private void smeltFx(Item item) {
        com.beachbox.item.skill.Fx.p(item.getLocation(), "flame", 4, 0.15, 0.01);
    }

    private synchronized void loadSmelting() {
        if (smeltLoaded) return;
        smeltLoaded = true;
        try {
            Iterator<Recipe> it = Bukkit.recipeIterator();
            while (it.hasNext()) {
                Recipe r = it.next();
                if (!(r instanceof FurnaceRecipe fr)) continue;
                RecipeChoice choice = fr.getInputChoice();
                if (choice instanceof RecipeChoice.MaterialChoice mc) {
                    for (Material m : mc.getChoices()) smelt.putIfAbsent(m, fr.getResult().getType());
                }
            }
        } catch (Throwable t) {
            plugin.getLogger().warning("Could not load furnace recipes for autosmelt: " + t);
        }
    }
}
