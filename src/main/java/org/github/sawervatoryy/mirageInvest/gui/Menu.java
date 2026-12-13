package org.github.sawervatoryy.mirageInvest.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.github.sawervatoryy.mirageInvest.util.Text;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

/** One opened menu; also serves as the inventory holder that identifies it. */
public abstract class Menu implements InventoryHolder {
    protected final Player viewer;
    private final Inventory inventory;

    protected Menu(Player viewer, int size, String title) {
        this.viewer = viewer;
        this.inventory = Bukkit.createInventory(this, size, Text.color(title));
    }

    /** Full slot to item layout for the current data. */
    public abstract Map<Integer, ItemStack> render();

    public abstract void click(int slot, ClickType type);

    public Player viewer() {
        return viewer;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }

    public void refresh() {
        render().forEach(inventory::setItem);
    }

    protected Map<Integer, ItemStack> background(Material frame, Material filler) {
        Map<Integer, ItemStack> items = new HashMap<>();
        ItemStack border = Items.pane(frame);
        ItemStack inner = Items.pane(filler);
        int size = inventory.getSize();
        for (int i = 0; i < size; i++) {
            boolean edge = i < 9 || i >= size - 9 || i % 9 == 0 || i % 9 == 8;
            items.put(i, edge ? border : inner);
        }
        return items;
    }

    protected boolean fits(int slot) {
        return slot >= 0 && slot < inventory.getSize();
    }
}
