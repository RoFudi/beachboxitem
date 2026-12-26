package com.beachbox.item.gui;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;

/** Inventory holder with per-slot click handlers and an in-place renderer. */
public final class Menu implements InventoryHolder {

    private final Inventory inventory;
    private final Map<Integer, BiConsumer<Player, ClickType>> handlers = new HashMap<>();
    private Runnable renderer = () -> {
    };

    public Menu(String title, int rows) {
        this.inventory = Bukkit.createInventory(this, rows * 9, title);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public int size() {
        return inventory.getSize();
    }

    public void setRenderer(Runnable renderer) {
        this.renderer = renderer;
    }

    /** Clears and renders again without reopening (no cursor flicker). */
    public void refresh() {
        inventory.clear();
        handlers.clear();
        renderer.run();
    }

    public void set(int slot, ItemStack icon, BiConsumer<Player, ClickType> onClick) {
        if (slot < 0 || slot >= inventory.getSize()) return;
        inventory.setItem(slot, icon);
        if (onClick != null) handlers.put(slot, onClick);
        else handlers.remove(slot);
    }

    public void click(Player player, int slot, ClickType type) {
        BiConsumer<Player, ClickType> h = handlers.get(slot);
        if (h != null) h.accept(player, type);
    }
}
