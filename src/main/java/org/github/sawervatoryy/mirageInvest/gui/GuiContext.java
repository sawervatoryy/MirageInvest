package org.github.sawervatoryy.mirageInvest.gui;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import org.github.sawervatoryy.mirageInvest.bonus.BonusService;
import org.github.sawervatoryy.mirageInvest.config.ConfigManager;
import org.github.sawervatoryy.mirageInvest.investment.InvestManager;
import org.github.sawervatoryy.mirageInvest.investment.InvestmentRegistry;
import org.github.sawervatoryy.mirageInvest.investment.PointsService;
import org.github.sawervatoryy.mirageInvest.reward.RewardScheduler;
import org.github.sawervatoryy.mirageInvest.reward.RewardService;

/** Services shared by the menus. */
public record GuiContext(JavaPlugin plugin, ConfigManager config, InvestmentRegistry registry,
                         PointsService points, BonusService bonuses, InvestManager manager,
                         RewardService rewards, RewardScheduler scheduler, GuiAnimationService animations) {

    void nextTick(Runnable task) {
        Bukkit.getScheduler().runTask(plugin, task);
    }

    /** Redraws all open menus except those still animating. */
    public void refreshOpenMenus() {
        Bukkit.getOnlinePlayers().forEach(player -> {
            if (player.getOpenInventory().getTopInventory().getHolder() instanceof Menu menu
                    && !animations.isAnimating(player.getUniqueId())) {
                menu.refresh();
            }
        });
    }

    public void closeAll() {
        Bukkit.getOnlinePlayers().forEach(player -> {
            if (player.getOpenInventory().getTopInventory().getHolder() instanceof Menu) {
                animations.cancel(player.getUniqueId());
                player.closeInventory();
            }
        });
    }
}
