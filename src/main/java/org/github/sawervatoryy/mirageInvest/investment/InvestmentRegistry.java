package org.github.sawervatoryy.mirageInvest.investment;

import org.github.sawervatoryy.mirageInvest.config.ConfigManager;
import org.github.sawervatoryy.mirageInvest.model.Investment;
import org.github.sawervatoryy.mirageInvest.model.InvestmentState;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Definitions (from config) plus cached global levels. */
public final class InvestmentRegistry {
    private final ConfigManager config;
    private final Map<String, InvestmentState> states = new ConcurrentHashMap<>();

    public InvestmentRegistry(ConfigManager config) {
        this.config = config;
    }

    public Collection<Investment> all() {
        return config.get().investments().values();
    }

    public Optional<Investment> find(String id) {
        return Optional.ofNullable(config.get().investments().get(id.toLowerCase(java.util.Locale.ROOT)));
    }

    public InvestmentState state(String id) {
        return states.getOrDefault(id, InvestmentState.EMPTY);
    }

    public void setState(String id, InvestmentState state) {
        states.put(id, state);
    }

    public Map<String, InvestmentState> states() {
        return states;
    }

    /** Level clamped to the configured maximum (it may have been lowered). */
    public int level(Investment investment) {
        return Math.min(state(investment.id()).level(), investment.maxLevel());
    }

    public double bonus(Investment investment) {
        return investment.bonusAt(level(investment));
    }
}
