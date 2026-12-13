package org.github.sawervatoryy.mirageInvest.gui;

import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.github.sawervatoryy.mirageInvest.config.ConfigManager;
import org.github.sawervatoryy.mirageInvest.config.Settings;
import org.github.sawervatoryy.mirageInvest.util.Sounds;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Diagonal cascade that reveals a menu frame by frame. */
public final class GuiAnimationService {
    private final JavaPlugin plugin;
    private final ConfigManager config;
    private final Map<UUID, BukkitTask> running = new ConcurrentHashMap<>();

    public GuiAnimationService(JavaPlugin plugin, ConfigManager config) {
        this.plugin = plugin;
        this.config = config;
    }

    public void show(Menu menu) {
        Settings settings = config.get().settings();
        Sounds.play(menu.viewer(), settings, "open");
        UUID id = menu.viewer().getUniqueId();
        cancel(id);
        if (!settings.animation()) {
            menu.refresh();
            return;
        }
        TreeMap<Integer, Map<Integer, ItemStack>> waves = new TreeMap<>();
        menu.render().forEach((slot, item) ->
                waves.computeIfAbsent(slot / 9 + slot % 9, k -> new java.util.HashMap<>()).put(slot, item));
        List<Map<Integer, ItemStack>> frames = List.copyOf(waves.values());

        BukkitTask task = new BukkitRunnable() {
            private int index;

            @Override
            public void run() {
                if (index >= frames.size()) {
                    cancel();
                    running.remove(id);
                    menu.refresh();
                    return;
                }
                frames.get(index).forEach(menu.getInventory()::setItem);
                if (index % 2 == 0) Sounds.play(menu.viewer(), settings, "frame", 0.8f + index * 0.08f);
                index++;
            }
        }.runTaskTimer(plugin, 1L, settings.animationPeriod());
        running.put(id, task);
    }

    public boolean isAnimating(UUID player) {
        return running.containsKey(player);
    }

    public void cancel(UUID player) {
        BukkitTask task = running.remove(player);
        if (task != null) Bukkit.getScheduler().cancelTask(task.getTaskId());
    }
}
