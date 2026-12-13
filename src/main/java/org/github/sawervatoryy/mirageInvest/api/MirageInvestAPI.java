package org.github.sawervatoryy.mirageInvest.api;

/** Public API, obtained from Bukkit's ServicesManager. */
public interface MirageInvestAPI {
    int getLevel(String investmentId);

    double getBonus(String investmentId);
}
