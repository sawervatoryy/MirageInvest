package org.github.sawervatoryy.mirageInvest.reward;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.github.sawervatoryy.mirageInvest.config.ConfigManager;
import org.github.sawervatoryy.mirageInvest.config.Settings;
import org.github.sawervatoryy.mirageInvest.investment.PointsService;
import org.github.sawervatoryy.mirageInvest.storage.DataSync;
import org.github.sawervatoryy.mirageInvest.storage.StorageManager;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Checks the date every second instead of scheduling one long delay, so server lag,
 * restarts and clock changes cannot shift or skip the 00:00 payout.
 */
public final class RewardScheduler {
    private static final String DAY = "last_daily";
    private static final String WEEK = "last_week";

    private final JavaPlugin plugin;
    private final ConfigManager config;
    private final PointsService points;
    private final StorageManager storage;
    private final DataSync sync;
    private final RewardService rewards;
    private final AtomicBoolean busy = new AtomicBoolean();
    private volatile LocalDate lastDay;
    private volatile LocalDate lastWeek;
    private volatile long retryAt;
    private BukkitTask task;

    public RewardScheduler(JavaPlugin plugin, ConfigManager config, PointsService points,
                           StorageManager storage, DataSync sync, RewardService rewards) {
        this.plugin = plugin;
        this.config = config;
        this.points = points;
        this.storage = storage;
        this.sync = sync;
        this.rewards = rewards;
    }

    public void start(Map<String, String> meta) {
        LocalDate today = LocalDate.now(config.get().settings().zone());
        boolean firstRun = !meta.containsKey(DAY);
        lastDay = firstRun ? today : LocalDate.parse(meta.get(DAY));
        lastWeek = meta.containsKey(WEEK) ? LocalDate.parse(meta.get(WEEK)) : monday(today);
        if (firstRun) storage.commitSchedule(Map.of(DAY, lastDay.toString(), WEEK, lastWeek.toString()), false);
        task = Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, this::tick, 100L, 20L);
    }

    private void tick() {
        if (System.currentTimeMillis() < retryAt) return;
        Settings settings = config.get().settings();
        ZonedDateTime now = ZonedDateTime.now(settings.zone());
        LocalDate today = now.toLocalDate();
        if (!today.isAfter(lastDay) || !busy.compareAndSet(false, true)) return;

        LocalDate week = monday(today);
        boolean reset = settings.weeklyReset() && week.isAfter(lastWeek);
        boolean onTime = today.equals(lastDay.plusDays(1)) && now.toLocalTime().isBefore(LocalTime.of(0, 5));
        boolean pay = onTime || settings.catchUp();

        // The date is saved before paying: a crash can lose a payout but never duplicate it.
        DataSync.Closing closing = sync.closePeriod(settings.topSize(), reset,
                Map.of(DAY, today.toString(), WEEK, week.toString()));
        closing.saved().whenComplete((ok, error) -> {
            if (error != null) {
                points.restore(closing.period().removed());
                retryAt = System.currentTimeMillis() + 60_000;
                busy.set(false);
                return;
            }
            lastDay = today;
            lastWeek = week;
            if (pay) rewards.pay(closing.period().top()).whenComplete((v, e) -> busy.set(false));
            else busy.set(false);
        });
    }

    /** Admin test payout; does not touch the schedule or points. */
    public boolean payNow() {
        if (!busy.compareAndSet(false, true)) return false;
        rewards.pay(points.top(config.get().settings().topSize())).whenComplete((v, e) -> busy.set(false));
        return true;
    }

    public void resetWeekly() {
        DataSync.Closing closing = sync.closePeriod(0, true, Map.of());
        closing.saved().whenComplete((ok, error) -> {
            if (error != null) points.restore(closing.period().removed());
        });
    }

    public Duration untilPayout() {
        ZonedDateTime now = ZonedDateTime.now(config.get().settings().zone());
        return Duration.between(now, now.toLocalDate().plusDays(1).atStartOfDay(now.getZone()));
    }

    public void stop() {
        if (task != null) task.cancel();
    }

    private static LocalDate monday(LocalDate date) {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }
}
