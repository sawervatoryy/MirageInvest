package org.github.sawervatoryy.mirageInvest.bonus;

import org.github.sawervatoryy.mirageInvest.api.MirageInvestAPI;
import org.github.sawervatoryy.mirageInvest.config.ConfigManager;
import org.github.sawervatoryy.mirageInvest.config.Settings;
import org.github.sawervatoryy.mirageInvest.investment.InvestmentRegistry;
import org.github.sawervatoryy.mirageInvest.model.Investment;
import org.github.sawervatoryy.mirageInvest.model.InvestmentType;

/** Current bonus values; safe to read from any thread. */
public final class BonusService implements MirageInvestAPI {
    private final ConfigManager config;
    private final InvestmentRegistry registry;

    public BonusService(ConfigManager config, InvestmentRegistry registry) {
        this.config = config;
        this.registry = registry;
    }

    public double bonusAt(Investment investment, int level) {
        if (investment.type() != InvestmentType.BORDER) return investment.bonusAt(level);
        Settings.Border overworld = config.get().settings().borders().get("world");
        return overworld == null ? 0 : overworld.radiusPerLevel() * level;
    }

    /** Sum over all investments of one type. */
    public double total(InvestmentType type) {
        return registry.all().stream().filter(i -> i.type() == type)
                .mapToDouble(i -> bonusAt(i, registry.level(i))).sum();
    }

    @Override
    public int getLevel(String investmentId) {
        return registry.find(investmentId).map(registry::level).orElse(0);
    }

    @Override
    public double getBonus(String investmentId) {
        return registry.find(investmentId).map(i -> bonusAt(i, registry.level(i))).orElse(0.0);
    }
}
