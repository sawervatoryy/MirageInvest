package org.github.sawervatoryy.mirageInvest.bonus;

import org.bukkit.Material;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.github.sawervatoryy.mirageInvest.config.ConfigManager;
import org.github.sawervatoryy.mirageInvest.model.InvestmentType;

import java.util.concurrent.ThreadLocalRandom;

/** Applies the gunpowder and experience bonuses. */
public final class BonusListener implements Listener {
    private final ConfigManager config;
    private final BonusService bonuses;

    public BonusListener(ConfigManager config, BonusService bonuses) {
        this.config = config;
        this.bonuses = bonuses;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDeath(EntityDeathEvent event) {
        if (event.getEntity() instanceof Player) return;

        double exp = bonuses.total(InvestmentType.EXPERIENCE);
        if (exp > 0 && event.getDroppedExp() > 0) {
            event.setDroppedExp(randomRound(event.getDroppedExp() * (1 + exp / 100)));
        }

        if (!(event.getEntity() instanceof Creeper creeper)) return;
        SpawnReason reason = creeper.getEntitySpawnReason();
        if (reason == SpawnReason.SPAWNER || reason == SpawnReason.TRIAL_SPAWNER) return;
        if (config.get().settings().gunpowderPlayerKill() && creeper.getKiller() == null) return;
        int extra = randomRound(bonuses.total(InvestmentType.GUNPOWDER) / 100);
        if (extra > 0) event.getDrops().add(new ItemStack(Material.GUNPOWDER, Math.min(extra, 64)));
    }

    /** 2.3 becomes 2, or 3 with a 30% chance. */
    private static int randomRound(double value) {
        int whole = (int) value;
        return whole + (ThreadLocalRandom.current().nextDouble() < value - whole ? 1 : 0);
    }
}
