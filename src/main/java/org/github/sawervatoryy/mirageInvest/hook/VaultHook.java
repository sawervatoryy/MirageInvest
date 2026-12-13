package org.github.sawervatoryy.mirageInvest.hook;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.RegisteredServiceProvider;

/** Vault access; the provider is resolved lazily because economy plugins may load later. */
public final class VaultHook {
    private Economy economy() {
        RegisteredServiceProvider<Economy> provider = Bukkit.getServicesManager().getRegistration(Economy.class);
        return provider == null ? null : provider.getProvider();
    }

    public boolean available() {
        return economy() != null;
    }

    public double balance(OfflinePlayer player) {
        return economy().getBalance(player);
    }

    public boolean withdraw(OfflinePlayer player, double amount) {
        return economy().withdrawPlayer(player, amount).transactionSuccess();
    }
}
