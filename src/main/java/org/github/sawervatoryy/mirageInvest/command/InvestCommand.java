package org.github.sawervatoryy.mirageInvest.command;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.github.sawervatoryy.mirageInvest.MirageInvest;
import org.github.sawervatoryy.mirageInvest.config.Lang;
import org.github.sawervatoryy.mirageInvest.gui.GuiContext;
import org.github.sawervatoryy.mirageInvest.gui.InvestGUI;
import org.github.sawervatoryy.mirageInvest.model.Investment;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class InvestCommand implements TabExecutor {
    private static final String ADMIN = "mirageinvest.admin";
    private static final List<String> SUBCOMMANDS =
            List.of("reload", "setlevel", "givepoints", "payout", "resetweekly", "wipeall");

    private final MirageInvest plugin;

    public InvestCommand(MirageInvest plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label,
                             String @NotNull [] args) {
        Lang lang = plugin.config().get().lang();
        GuiContext context = plugin.context();
        if (context == null) {
            lang.send(sender, "loading");
            return true;
        }
        if (args.length == 0) {
            if (sender instanceof Player player) InvestGUI.open(context, player);
            else lang.send(sender, "players-only");
            return true;
        }
        if (!sender.hasPermission(ADMIN)) {
            lang.send(sender, "no-permission");
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reload" -> plugin.reload(sender);
            case "setlevel" -> setLevel(sender, context, args);
            case "givepoints" -> givePoints(sender, context, args);
            case "payout" -> lang.send(sender, context.scheduler().payNow() ? "payout-started" : "payout-busy");
            case "resetweekly" -> {
                context.scheduler().resetWeekly();
                context.refreshOpenMenus();
                lang.send(sender, "weekly-reset");
            }
            case "wipeall" -> {
                if (args.length < 2 || !args[1].equalsIgnoreCase("confirm")) {
                    lang.send(sender, "wipe-confirm");
                } else {
                    context.manager().wipeAll();
                    context.refreshOpenMenus();
                    lang.send(sender, "wiped");
                }
            }
            default -> lang.send(sender, "usage");
        }
        return true;
    }

    private void setLevel(CommandSender sender, GuiContext context, String[] args) {
        Lang lang = plugin.config().get().lang();
        if (args.length < 3) {
            lang.send(sender, "usage");
            return;
        }
        Investment investment = context.registry().find(args[1]).orElse(null);
        if (investment == null) {
            lang.send(sender, "unknown-investment", Map.of("id", args[1]));
            return;
        }
        try {
            context.manager().setLevel(investment, Integer.parseInt(args[2]));
        } catch (NumberFormatException e) {
            lang.send(sender, "invalid-number");
            return;
        }
        context.refreshOpenMenus();
        lang.send(sender, "level-set", Map.of("name", investment.name(),
                "level", String.valueOf(context.registry().level(investment))));
    }

    private void givePoints(CommandSender sender, GuiContext context, String[] args) {
        Lang lang = plugin.config().get().lang();
        if (args.length < 3) {
            lang.send(sender, "usage");
            return;
        }
        OfflinePlayer target = Bukkit.getPlayerExact(args[1]);
        if (target == null) target = Bukkit.getOfflinePlayerIfCached(args[1]);
        if (target == null) {
            lang.send(sender, "unknown-player", Map.of("player", args[1]));
            return;
        }
        long amount;
        try {
            amount = Long.parseLong(args[2]);
        } catch (NumberFormatException e) {
            lang.send(sender, "invalid-number");
            return;
        }
        String name = target.getName() == null ? args[1] : target.getName();
        context.points().add(target.getUniqueId(), name, amount);
        context.refreshOpenMenus();
        lang.send(sender, "points-given", Map.of("player", name, "points", String.valueOf(amount)));
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String alias, String @NotNull [] args) {
        if (!sender.hasPermission(ADMIN) || plugin.context() == null) return List.of();
        List<String> options = switch (args.length) {
            case 1 -> SUBCOMMANDS;
            case 2 -> switch (args[0].toLowerCase(Locale.ROOT)) {
                case "setlevel" -> plugin.context().registry().all().stream().map(Investment::id).toList();
                case "givepoints" -> Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
                case "wipeall" -> List.of("confirm");
                default -> List.of();
            };
            default -> List.of();
        };
        String typed = args[args.length - 1].toLowerCase(Locale.ROOT);
        return options.stream().filter(o -> o.toLowerCase(Locale.ROOT).startsWith(typed)).toList();
    }
}
