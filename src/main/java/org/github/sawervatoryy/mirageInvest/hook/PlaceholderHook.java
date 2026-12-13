package org.github.sawervatoryy.mirageInvest.hook;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.github.sawervatoryy.mirageInvest.gui.GuiContext;
import org.github.sawervatoryy.mirageInvest.model.PayoutEntry;
import org.jetbrains.annotations.NotNull;

public final class PlaceholderHook extends PlaceholderExpansion {
    private final GuiContext context;

    public PlaceholderHook(GuiContext context) {
        this.context = context;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "mirageinvest";
    }

    @Override
    public @NotNull String getAuthor() {
        return "sawervatoryy";
    }

    @Override
    public @NotNull String getVersion() {
        return context.plugin().getPluginMeta().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        if (params.startsWith("level_")) {
            return String.valueOf(context.bonuses().getLevel(params.substring(6)));
        }
        if (params.startsWith("bonus_")) {
            // Plain number without grouping so other plugins can parse it
            double value = context.bonuses().getBonus(params.substring(6));
            return java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
        }
        if (player == null) return "";
        return switch (params) {
            case "player_points" -> String.valueOf(context.points().points(player.getUniqueId()));
            case "player_place" -> String.valueOf(context.points().place(player.getUniqueId()));
            case "estimated_reward" -> {
                PayoutEntry entry = context.rewards().estimate(player.getUniqueId());
                yield String.valueOf(entry == null ? 0 : entry.reward());
            }
            default -> null;
        };
    }
}
