package com.beachbox.item.listener;

import com.beachbox.item.BeachBoxItem;
import com.beachbox.item.data.ActionTrigger;
import com.beachbox.item.data.ItemData;
import com.beachbox.item.skill.SkillContext;
import com.beachbox.item.skill.UltimateSkills;
import com.beachbox.item.stat.StatType;
import com.beachbox.item.util.ArmorSlot;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.player.PlayerAnimationType;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.Map;

/** Right / left click handling for skills and actions, plus consumable stats. */
public final class InteractListener implements Listener {

    private final BeachBoxItem plugin;

    public InteractListener(BeachBoxItem plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        Action a = e.getAction();
        if (a == Action.PHYSICAL) return;
        if (e.useItemInHand() == Event.Result.DENY) return;

        ItemStack item = e.getItem();
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return;

        Player p = e.getPlayer();
        boolean right = a == Action.RIGHT_CLICK_AIR || a == Action.RIGHT_CLICK_BLOCK;
        boolean sneak = p.isSneaking();

        if (right) {
            // right clicks also swing the arm (placing blocks...): remember it so only left clicks play the swing animation
            plugin.cooldowns().set(p, "rclick", 0.3);
            ArmorSlot wear = ItemData.armorSlotOf(item);
            if (wear != null && equip(p, item, wear)) {
                e.setCancelled(true);
                return;
            }
        }

        plugin.actions().runClick(p, item, right, sneak);

        if (right) {
            if (a == Action.RIGHT_CLICK_BLOCK && !sneak && e.getClickedBlock() != null
                    && e.getClickedBlock().getType().isInteractable()) {
                return;
            }
            boolean cast = plugin.skillManager().cast(p, item);
            if (cast && item.getType().isBlock()) e.setUseItemInHand(Event.Result.DENY);
        }
    }

    /** Ten Rings swing animation: every left-click swing, whether it hits something or not. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSwing(PlayerAnimationEvent e) {
        if (e.getAnimationType() != PlayerAnimationType.ARM_SWING) return;
        Player p = e.getPlayer();
        ItemStack item = p.getInventory().getItemInMainHand();
        if (item.getType().isAir() || !item.hasItemMeta()) return;
        int level = ItemData.skillLevel(item, UltimateSkills.TEN_RINGS);
        if (level <= 0) return;
        if (!plugin.getConfig().getBoolean("skills.enabled", true)
                || !plugin.getConfig().getBoolean("skills.ten-rings.swing-animation", true)) return;
        if (!plugin.cooldowns().ready(p, "rclick") || !plugin.cooldowns().ready(p, "tenrings_swing")) return;
        if (!plugin.stats().canUse(p, item)) return;
        plugin.cooldowns().set(p, "tenrings_swing", 0.28);
        UltimateSkills.swing(new SkillContext(plugin, p, level, item, plugin.stats().of(p)));
    }

    /** Right-click equip for items made wearable with /bi armor set. */
    private boolean equip(Player p, ItemStack item, ArmorSlot slot) {
        org.bukkit.inventory.PlayerInventory inv = p.getInventory();
        ItemStack current = slot.get(inv);
        boolean occupied = current != null && !current.getType().isAir();
        if (occupied && item.getAmount() > 1) return true;
        ItemStack worn = item.clone();
        worn.setAmount(1);
        slot.set(inv, worn);
        if (item.getAmount() > 1) {
            ItemStack rest = item.clone();
            rest.setAmount(item.getAmount() - 1);
            inv.setItemInMainHand(rest);
        } else {
            inv.setItemInMainHand(occupied ? current : null);
        }
        com.beachbox.item.skill.Fx.sound(p.getLocation(), "item.armor.equip_generic", 1f, 1f);
        plugin.stats().invalidate(p.getUniqueId());
        return true;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSwap(PlayerSwapHandItemsEvent e) {
        ItemStack item = e.getOffHandItem();
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return;
        ItemData d = ItemData.read(item);
        if (!d.actions.containsKey(ActionTrigger.SWAP_HAND)) return;
        e.setCancelled(true);
        plugin.actions().run(e.getPlayer(), item, ActionTrigger.SWAP_HAND);
    }

    @EventHandler(ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent e) {
        ItemStack item = e.getItem();
        if (item == null || !item.hasItemMeta()) return;
        Player p = e.getPlayer();
        if (!plugin.stats().canUse(p, item)) {
            e.setCancelled(true);
            return;
        }
        Map<StatType, Double> stats = ItemData.readStats(item);
        if (!stats.isEmpty()) {
            double health = stats.getOrDefault(StatType.RESTORE_HEALTH, 0.0);
            double food = stats.getOrDefault(StatType.RESTORE_FOOD, 0.0);
            double sat = stats.getOrDefault(StatType.RESTORE_SATURATION, 0.0);
            double mana = stats.getOrDefault(StatType.RESTORE_MANA, 0.0);
            if (health > 0) com.beachbox.item.util.Entities.heal(p, health);
            if (food > 0) p.setFoodLevel((int) Math.min(20, p.getFoodLevel() + food));
            if (sat > 0) p.setSaturation((float) Math.min(p.getFoodLevel(), p.getSaturation() + sat));
            if (mana > 0) plugin.mana().add(p, plugin.stats().of(p), mana);
        }
        if (item.getType() != Material.AIR) plugin.actions().run(p, item, ActionTrigger.CONSUME);
    }
}
