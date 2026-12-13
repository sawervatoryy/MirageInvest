package org.github.sawervatoryy.mirageInvest.world;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.github.sawervatoryy.mirageInvest.config.ConfigManager;
import org.github.sawervatoryy.mirageInvest.config.Settings;
import org.github.sawervatoryy.mirageInvest.investment.InvestmentRegistry;
import org.github.sawervatoryy.mirageInvest.model.InvestmentType;

/** Keeps world borders in line with the level. Main thread only. */
public final class WorldBorderService {
    private final ConfigManager config;
    private final InvestmentRegistry registry;

    public WorldBorderService(ConfigManager config, InvestmentRegistry registry) {
        this.config = config;
        this.registry = registry;
    }

    public void apply(boolean smooth) {
        Settings settings = config.get().settings();
        var borderInvestments = registry.all().stream().filter(i -> i.type() == InvestmentType.BORDER).toList();
        if (!settings.borderEnabled() || borderInvestments.isEmpty()) return;
        int level = borderInvestments.stream().mapToInt(registry::level).sum();

        settings.borders().forEach((name, border) -> {
            World world = Bukkit.getWorld(name);
            if (world == null) return;
            double size = 2 * (border.baseRadius() + border.radiusPerLevel() * level);
            if (smooth) world.getWorldBorder().setSize(size, settings.borderSeconds());
            else world.getWorldBorder().setSize(size);
        });
    }
}
