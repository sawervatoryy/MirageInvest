package org.github.sawervatoryy.mirageInvest.model;

/** Result of simulating several contributions before money is taken. */
public record ContributionPlan(int amount, double cost, InvestmentState result) {

    /** Plans up to {@code wanted} contributions limited by max level and balance. */
    public static ContributionPlan of(Investment investment, InvestmentState state, int wanted, double balance) {
        int level = state.level();
        int progress = state.progress();
        int amount = 0;
        double total = 0;
        while (amount < wanted && level < investment.maxLevel()) {
            double price = investment.costAt(level);
            if (total + price > balance) break;
            total += price;
            amount++;
            if (++progress >= investment.requiredAt(level)) {
                level++;
                progress = 0;
            }
        }
        return new ContributionPlan(amount, total, new InvestmentState(level, progress));
    }
}
