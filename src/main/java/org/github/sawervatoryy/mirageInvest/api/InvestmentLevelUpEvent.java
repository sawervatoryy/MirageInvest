package org.github.sawervatoryy.mirageInvest.api;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/** Fired on the main thread when a global level changes upwards. */
public class InvestmentLevelUpEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final String investmentId;
    private final int oldLevel;
    private final int newLevel;
    private final double bonus;

    public InvestmentLevelUpEvent(String investmentId, int oldLevel, int newLevel, double bonus) {
        this.investmentId = investmentId;
        this.oldLevel = oldLevel;
        this.newLevel = newLevel;
        this.bonus = bonus;
    }

    public String getInvestmentId() {
        return investmentId;
    }

    public int getOldLevel() {
        return oldLevel;
    }

    public int getNewLevel() {
        return newLevel;
    }

    public double getBonus() {
        return bonus;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
