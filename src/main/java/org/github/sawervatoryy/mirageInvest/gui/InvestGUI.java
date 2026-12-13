package org.github.sawervatoryy.mirageInvest.gui;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.github.sawervatoryy.mirageInvest.config.MenuSettings;
import org.github.sawervatoryy.mirageInvest.config.Settings;
import org.github.sawervatoryy.mirageInvest.model.Investment;
import org.github.sawervatoryy.mirageInvest.model.InvestmentState;
import org.github.sawervatoryy.mirageInvest.model.PayoutEntry;
import org.github.sawervatoryy.mirageInvest.util.Text;

import java.util.HashMap;
import java.util.Map;

/** Main /invest menu. */
public final class InvestGUI extends Menu {
    private final GuiContext context;
    private final Map<Integer, Investment> slots = new HashMap<>();
    private final MenuSettings.Main layout;

    private InvestGUI(GuiContext context, Player viewer, MenuSettings.Main layout) {
        super(viewer, layout.size(), layout.title());
        this.context = context;
        this.layout = layout;
    }

    public static void open(GuiContext context, Player viewer) {
        InvestGUI menu = new InvestGUI(context, viewer, context.config().get().menus().main());
        viewer.openInventory(menu.getInventory());
        context.animations().show(menu);
    }

    @Override
    public Map<Integer, ItemStack> render() {
        Map<Integer, ItemStack> items = background(layout.frame(), layout.filler());
        Settings settings = context.config().get().settings();
        slots.clear();
        for (Investment investment : context.registry().all()) {
            if (!fits(investment.slot())) continue;
            slots.put(investment.slot(), investment);
            items.put(investment.slot(), card(investment, settings));
        }
        PayoutEntry own = context.rewards().estimate(viewer.getUniqueId());
        int place = context.points().place(viewer.getUniqueId());
        if (fits(layout.infoSlot())) {
            items.put(layout.infoSlot(), Items.of(layout.info(), Map.of(
                    "points", String.valueOf(context.points().points(viewer.getUniqueId())),
                    "place", place == 0 ? "—" : String.valueOf(place),
                    "reward", String.valueOf(own == null ? 0 : own.reward()),
                    "countdown", Text.duration(context.scheduler().untilPayout()))));
        }
        if (fits(layout.topSlot())) items.put(layout.topSlot(), Items.of(layout.topButton(), Map.of()));
        return items;
    }

    private ItemStack card(Investment investment, Settings settings) {
        InvestmentState state = context.registry().state(investment.id());
        int level = context.registry().level(investment);
        boolean maxed = level >= investment.maxLevel();
        int required = investment.requiredAt(level);
        int filled = (int) Math.min(layout.barLength(), (long) state.progress() * layout.barLength() / required);
        String bar = "&#00ACFF" + "|".repeat(filled) + "&7" + "|".repeat(layout.barLength() - filled);

        Map<String, String> vars = new HashMap<>();
        vars.put("name", investment.name());
        vars.put("level", String.valueOf(level));
        vars.put("max", String.valueOf(investment.maxLevel()));
        vars.put("bonus", Text.number(context.bonuses().bonusAt(investment, level)) + investment.bonusSuffix());
        vars.put("bar", bar);
        vars.put("progress", String.valueOf(state.progress()));
        vars.put("required", String.valueOf(required));
        vars.put("cost", Text.number(investment.costAt(level)));
        vars.put("shift_left", String.valueOf(settings.shiftLeft()));
        vars.put("shift_right", String.valueOf(settings.shiftRight()));

        var template = maxed ? layout.maxed() : layout.investment();
        return Items.create(investment.icon(), template.name(), template.lore(), vars, investment.description(), null);
    }

    @Override
    public void click(int slot, ClickType type) {
        if (slot == layout.topSlot()) {
            context.nextTick(() -> TopInvestorsGUI.open(context, viewer));
            return;
        }
        Investment investment = slots.get(slot);
        if (investment == null) return;
        Settings settings = context.config().get().settings();
        int amount = switch (type) {
            case LEFT -> 1;
            case SHIFT_LEFT -> settings.shiftLeft();
            case SHIFT_RIGHT -> settings.shiftRight();
            default -> 0;
        };
        if (amount > 0 && context.manager().contribute(viewer, investment, amount)) context.refreshOpenMenus();
    }
}
