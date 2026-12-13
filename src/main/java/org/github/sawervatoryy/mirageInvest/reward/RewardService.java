package org.github.sawervatoryy.mirageInvest.reward;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import org.github.sawervatoryy.mirageInvest.config.ConfigManager;
import org.github.sawervatoryy.mirageInvest.config.Lang;
import org.github.sawervatoryy.mirageInvest.hook.PlayerPointsHook;
import org.github.sawervatoryy.mirageInvest.investment.PointsService;
import org.github.sawervatoryy.mirageInvest.model.PayoutEntry;
import org.github.sawervatoryy.mirageInvest.model.PlayerStats;
import org.github.sawervatoryy.mirageInvest.storage.StorageManager;
import org.github.sawervatoryy.mirageInvest.util.Sounds;
import org.github.sawervatoryy.mirageInvest.util.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

/** Reward formula and payout through PlayerPoints. */
public final class RewardService {
    private final JavaPlugin plugin;
    private final ConfigManager config;
    private final PointsService points;
    private final StorageManager storage;
    private final PlayerPointsHook playerPoints;

    public RewardService(JavaPlugin plugin, ConfigManager config, PointsService points,
                         StorageManager storage, PlayerPointsHook playerPoints) {
        this.plugin = plugin;
        this.config = config;
        this.points = points;
        this.storage = storage;
        this.playerPoints = playerPoints;
    }

    /** reward = round(pool * points / sum of top points) */
    public List<PayoutEntry> calculate(List<PlayerStats> top) {
        long sum = top.stream().mapToLong(PlayerStats::points).sum();
        long pool = config.get().settings().prizePool();
        List<PayoutEntry> result = new ArrayList<>();
        for (int i = 0; i < top.size(); i++) {
            PlayerStats s = top.get(i);
            double share = sum == 0 ? 0 : (double) s.points() / sum;
            result.add(new PayoutEntry(i + 1, s.id(), s.name(), s.points(), share, Math.round(pool * share), false));
        }
        return result;
    }

    public List<PayoutEntry> preview() {
        return calculate(points.top(config.get().settings().topSize()));
    }

    public PayoutEntry estimate(UUID player) {
        return preview().stream().filter(e -> e.id().equals(player)).findFirst().orElse(null);
    }

    /** Gives rewards off the main thread, stores history and announces the winners. */
    public CompletableFuture<Void> pay(List<PlayerStats> top) {
        return CompletableFuture.runAsync(() -> {
            List<PayoutEntry> entries = calculate(top).stream().map(entry -> {
                boolean success = false;
                try {
                    success = entry.reward() == 0 || playerPoints.give(entry.id(), entry.reward());
                } catch (RuntimeException e) {
                    plugin.getLogger().log(Level.SEVERE, "PlayerPoints error for " + entry.name(), e);
                }
                if (!success) plugin.getLogger().severe("Not paid: " + entry.name() + " " + entry.reward());
                return entry.withSuccess(success);
            }).toList();
            if (!entries.isEmpty()) storage.savePayout(System.currentTimeMillis(), entries);
            if (plugin.isEnabled()) Bukkit.getScheduler().runTask(plugin, () -> announce(entries));
        }, task -> Bukkit.getScheduler().runTaskAsynchronously(plugin, task));
    }

    private void announce(List<PayoutEntry> entries) {
        Lang lang = config.get().lang();
        if (entries.isEmpty()) {
            Bukkit.broadcast(Text.color(lang.raw("payout-empty")));
            return;
        }
        lang.lines("payout-header").forEach(l -> Bukkit.broadcast(Text.color(l)));
        for (PayoutEntry e : entries) {
            if (!e.success()) continue;
            Bukkit.broadcast(Text.color(Text.apply(lang.raw("payout-line"), Map.of(
                    "place", String.valueOf(e.place()), "player", e.name(),
                    "points", String.valueOf(e.points()), "reward", String.valueOf(e.reward())))));
        }
        lang.lines("payout-footer").forEach(l -> Bukkit.broadcast(Text.color(l)));
        Bukkit.getOnlinePlayers().forEach(p -> Sounds.play(p, config.get().settings(), "payout"));
    }
}
