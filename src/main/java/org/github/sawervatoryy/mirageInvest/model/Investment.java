package org.github.sawervatoryy.mirageInvest.model;

import org.bukkit.Material;

import java.util.List;

/** Immutable definition of one investment branch from investments.yml. */
public record Investment(String id, InvestmentType type, String name, List<String> description, Material icon,
                         int slot, int maxLevel, double cost, double costPerLevel, int progressBase,
                         int progressPerLevel, double bonusPerLevel, double maxBonus, String bonusSuffix,
                         List<String> levelUpCommands) {

    public double costAt(int level) {
        return cost + costPerLevel * level;
    }

    public int requiredAt(int level) {
        return Math.max(1, progressBase + progressPerLevel * level);
    }

    public double bonusAt(int level) {
        double bonus = bonusPerLevel * level;
        return maxBonus > 0 ? Math.min(bonus, maxBonus) : bonus;
    }
}
