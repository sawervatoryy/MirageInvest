package org.github.sawervatoryy.mirageInvest.investment;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.github.sawervatoryy.mirageInvest.api.InvestmentLevelUpEvent;
import org.github.sawervatoryy.mirageInvest.bonus.BonusService;
import org.github.sawervatoryy.mirageInvest.config.ConfigManager;
import org.github.sawervatoryy.mirageInvest.config.Lang;
import org.github.sawervatoryy.mirageInvest.hook.VaultHook;
import org.github.sawervatoryy.mirageInvest.model.ContributionPlan;
import org.github.sawervatoryy.mirageInvest.model.Investment;
import org.github.sawervatoryy.mirageInvest.model.InvestmentState;
import org.github.sawervatoryy.mirageInvest.storage.DataSync;
import org.github.sawervatoryy.mirageInvest.util.Sounds;
import org.github.sawervatoryy.mirageInvest.util.Text;
import org.github.sawervatoryy.mirageInvest.world.WorldBorderService;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Business logic of contributions and level changes. Main thread only. */
public final class InvestManager {
    private final ConfigManager config;
    private final InvestmentRegistry registry;
    private final PointsService points;
    private final BonusService bonuses;
    private final VaultHook vault;
    private final DataSync sync;
    private final WorldBorderService borders;
    private final Map<UUID, Long> lastClick = new ConcurrentHashMap<>();

    public InvestManager(ConfigManager config, InvestmentRegistry registry, PointsService points,
                         BonusService bonuses, VaultHook vault, DataSync sync, WorldBorderService borders) {
        this.config = config;
        this.registry = registry;
        this.points = points;
        this.bonuses = bonuses;
        this.vault = vault;
        this.sync = sync;
        this.borders = borders;
    }

    /** @return true if at least one contribution was made */
    public boolean contribute(Player player, Investment investment, int wanted) {
        long now = System.currentTimeMillis();
        Long previous = lastClick.get(player.getUniqueId());
        if (previous != null && now - previous < config.get().settings().clickCooldownMs()) return false;
        lastClick.put(player.getUniqueId(), now);

        Lang lang = config.get().lang();
        InvestmentState state = registry.state(investment.id());
        if (state.level() >= investment.maxLevel()) return fail(player, "maxed", Map.of());
        if (!vault.available()) return fail(player, "economy-missing", Map.of());

        ContributionPlan plan = ContributionPlan.of(investment, state, wanted, vault.balance(player));
        if (plan.amount() == 0 || !vault.withdraw(player, plan.cost())) {
            return fail(player, "not-enough-money",
                    Map.of("cost", Text.number(investment.costAt(state.level()))));
        }

        registry.setState(investment.id(), plan.result());
        sync.markInvestment(investment.id());
        long total = points.add(player.getUniqueId(), player.getName(), plan.amount());

        lang.send(player, "invested", Map.of("amount", String.valueOf(plan.amount()), "name", investment.name(),
                "cost", Text.number(plan.cost()), "points", String.valueOf(total)));
        Sounds.play(player, config.get().settings(), "invest");
        if (plan.result().level() > state.level()) levelUp(investment, state.level(), plan.result().level());
        return true;
    }

    private boolean fail(Player player, String key, Map<String, String> vars) {
        config.get().lang().send(player, key, vars);
        Sounds.play(player, config.get().settings(), "error");
        return false;
    }

    public void setLevel(Investment investment, int level) {
        int old = registry.state(investment.id()).level();
        int value = Math.clamp(level, 0, investment.maxLevel());
        registry.setState(investment.id(), new InvestmentState(value, 0));
        sync.markInvestment(investment.id());
        if (value > old) levelUp(investment, old, value);
        else borders.apply(true);
        sync.flush();
    }

    public void wipeAll() {
        registry.all().forEach(i -> registry.setState(i.id(), InvestmentState.EMPTY));
        registry.states().keySet().forEach(id -> registry.setState(id, InvestmentState.EMPTY));
        registry.states().keySet().forEach(sync::markInvestment);
        borders.apply(false);
        sync.flush();
    }

    private void levelUp(Investment investment, int oldLevel, int newLevel) {
        double bonus = bonuses.bonusAt(investment, newLevel);
        Map<String, String> vars = Map.of("name", investment.name(), "level", String.valueOf(newLevel),
                "bonus", Text.number(bonus) + investment.bonusSuffix());
        config.get().lang().lines("level-up")
                .forEach(line -> Bukkit.broadcast(Text.color(Text.apply(line, vars))));
        Bukkit.getOnlinePlayers().forEach(p -> Sounds.play(p, config.get().settings(), "level-up"));

        Bukkit.getPluginManager().callEvent(
                new InvestmentLevelUpEvent(investment.id(), oldLevel, newLevel, bonus));
        for (String command : investment.levelUpCommands()) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), Text.apply(command,
                    Map.of("level", String.valueOf(newLevel), "bonus", String.valueOf(bonus))));
        }
        borders.apply(true);
    }

    public void forget(UUID player) {
        lastClick.remove(player);
    }
}
