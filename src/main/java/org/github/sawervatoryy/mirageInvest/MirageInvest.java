package org.github.sawervatoryy.mirageInvest;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import org.github.sawervatoryy.mirageInvest.api.MirageInvestAPI;
import org.github.sawervatoryy.mirageInvest.bonus.BonusListener;
import org.github.sawervatoryy.mirageInvest.bonus.BonusService;
import org.github.sawervatoryy.mirageInvest.command.InvestCommand;
import org.github.sawervatoryy.mirageInvest.config.ConfigBundle;
import org.github.sawervatoryy.mirageInvest.config.ConfigManager;
import org.github.sawervatoryy.mirageInvest.gui.GuiAnimationService;
import org.github.sawervatoryy.mirageInvest.gui.GuiContext;
import org.github.sawervatoryy.mirageInvest.gui.GuiListener;
import org.github.sawervatoryy.mirageInvest.hook.PlaceholderHook;
import org.github.sawervatoryy.mirageInvest.hook.PlayerPointsHook;
import org.github.sawervatoryy.mirageInvest.hook.VaultHook;
import org.github.sawervatoryy.mirageInvest.investment.InvestManager;
import org.github.sawervatoryy.mirageInvest.investment.InvestmentRegistry;
import org.github.sawervatoryy.mirageInvest.investment.PointsService;
import org.github.sawervatoryy.mirageInvest.reward.RewardScheduler;
import org.github.sawervatoryy.mirageInvest.reward.RewardService;
import org.github.sawervatoryy.mirageInvest.storage.DataSync;
import org.github.sawervatoryy.mirageInvest.storage.StorageManager;
import org.github.sawervatoryy.mirageInvest.world.WorldBorderService;

import java.util.Objects;
import java.util.logging.Level;

public final class MirageInvest extends JavaPlugin {
    private ConfigManager config;
    private StorageManager storage;
    private DataSync sync;
    private RewardScheduler scheduler;
    private WorldBorderService borders;
    private volatile GuiContext context;

    @Override
    public void onEnable() {
        config = new ConfigManager(this);
        config.set(config.load());

        PluginCommand command = Objects.requireNonNull(getCommand("invest"));
        InvestCommand executor = new InvestCommand(this);
        command.setExecutor(executor);
        command.setTabCompleter(executor);

        storage = new StorageManager(config.get().settings().storage(), getDataFolder(), getLogger());
        storage.init().whenComplete((data, error) -> {
            if (!isEnabled()) return;
            Bukkit.getScheduler().runTask(this, () -> {
                if (error != null) {
                    getLogger().log(Level.SEVERE, "Cannot load data, disabling", error);
                    Bukkit.getPluginManager().disablePlugin(this);
                } else {
                    start(data);
                }
            });
        });
    }

    /** Wires the services once the data is loaded. */
    private void start(StorageManager.Data data) {
        InvestmentRegistry registry = new InvestmentRegistry(config);
        data.states().forEach(registry::setState);
        PointsService points = new PointsService();
        points.load(data.players());

        BonusService bonuses = new BonusService(config, registry);
        borders = new WorldBorderService(config, registry);
        sync = new DataSync(storage, registry, points);
        RewardService rewards = new RewardService(this, config, points, storage, new PlayerPointsHook());
        scheduler = new RewardScheduler(this, config, points, storage, sync, rewards);
        InvestManager manager = new InvestManager(config, registry, points, bonuses, new VaultHook(), sync, borders);
        GuiContext ready = new GuiContext(this, config, registry, points, bonuses, manager, rewards, scheduler,
                new GuiAnimationService(this, config));

        Bukkit.getPluginManager().registerEvents(new GuiListener(ready), this);
        Bukkit.getPluginManager().registerEvents(new BonusListener(config, bonuses), this);
        Bukkit.getServicesManager().register(MirageInvestAPI.class, bonuses, this, ServicePriority.Normal);
        if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) new PlaceholderHook(ready).register();

        borders.apply(false);
        scheduler.start(data.meta());
        Bukkit.getScheduler().runTaskTimerAsynchronously(this, () -> sync.flush(), 40L, 40L);
        Bukkit.getScheduler().runTaskTimer(this, ready::refreshOpenMenus, 20L, 20L);
        context = ready;
    }

    public void reload(CommandSender sender) {
        Bukkit.getScheduler().runTaskAsynchronously(this, () -> {
            try {
                ConfigBundle bundle = config.load();
                Bukkit.getScheduler().runTask(this, () -> {
                    context.closeAll();
                    config.set(bundle);
                    borders.apply(true);
                    bundle.lang().send(sender, "reloaded");
                });
            } catch (RuntimeException e) {
                getLogger().log(Level.SEVERE, "Reload failed", e);
                Bukkit.getScheduler().runTask(this, () -> config.get().lang().send(sender, "reload-failed"));
            }
        });
    }

    @Override
    public void onDisable() {
        if (context != null) context.closeAll();
        if (scheduler != null) scheduler.stop();
        if (sync != null) sync.flush();
        if (storage != null) storage.close();
    }

    public ConfigManager config() {
        return config;
    }

    /** Null while data is loading. */
    public GuiContext context() {
        return context;
    }
}
