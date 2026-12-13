package org.github.sawervatoryy.mirageInvest.gui;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class GuiListener implements Listener {
    private final GuiContext context;

    public GuiListener(GuiContext context) {
        this.context = context;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof Menu menu)) return;
        event.setCancelled(true);
        if (context.animations().isAnimating(event.getWhoClicked().getUniqueId())) return;
        int slot = event.getRawSlot();
        if (slot >= 0 && slot < menu.getInventory().getSize()) menu.click(slot, event.getClick());
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof Menu) event.setCancelled(true);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder() instanceof Menu) {
            context.animations().cancel(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        context.animations().cancel(event.getPlayer().getUniqueId());
        context.manager().forget(event.getPlayer().getUniqueId());
    }
}
