package org.github.sawervatoryy.mirageInvest.gui;

import com.destroystokyo.paper.profile.PlayerProfile;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.github.sawervatoryy.mirageInvest.config.MenuSettings;
import org.github.sawervatoryy.mirageInvest.model.PayoutEntry;
import org.github.sawervatoryy.mirageInvest.util.Text;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Weekly top investors with their estimated rewards. */
public final class TopInvestorsGUI extends Menu {
    /** Skin lookups are slow, so profiles are completed asynchronously and cached. */
    private static final Map<UUID, PlayerProfile> PROFILES = new ConcurrentHashMap<>();

    private final GuiContext context;
    private final MenuSettings.Top layout;

    private TopInvestorsGUI(GuiContext context, Player viewer, MenuSettings.Top layout) {
        super(viewer, layout.size(), layout.title());
        this.context = context;
        this.layout = layout;
    }

    public static void open(GuiContext context, Player viewer) {
        if (!viewer.isOnline()) return;
        TopInvestorsGUI menu = new TopInvestorsGUI(context, viewer, context.config().get().menus().top());
        viewer.openInventory(menu.getInventory());
        context.animations().show(menu);
    }

    @Override
    public Map<Integer, ItemStack> render() {
        Map<Integer, ItemStack> items = background(layout.frame(), layout.filler());
        List<PayoutEntry> top = context.rewards().preview();
        List<Integer> slots = layout.headSlots();
        for (int i = 0; i < slots.size(); i++) {
            if (!fits(slots.get(i))) continue;
            if (i < top.size()) {
                PayoutEntry e = top.get(i);
                items.put(slots.get(i), Items.head(layout.entry(), vars(e, e.name(), e.points(),
                        String.valueOf(e.place())), profile(e.id(), e.name())));
            } else {
                items.put(slots.get(i), Items.of(layout.empty(), Map.of("place", String.valueOf(i + 1))));
            }
        }
        UUID id = viewer.getUniqueId();
        int place = context.points().place(id);
        PayoutEntry own = top.stream().filter(e -> e.id().equals(id)).findFirst().orElse(null);
        if (fits(layout.personalSlot())) {
            items.put(layout.personalSlot(), Items.head(layout.personal(), vars(own, viewer.getName(),
                    context.points().points(id), place == 0 ? "—" : String.valueOf(place)), viewer.getPlayerProfile()));
        }
        if (fits(layout.backSlot())) items.put(layout.backSlot(), Items.of(layout.back(), Map.of()));
        return items;
    }

    private Map<String, String> vars(PayoutEntry entry, String name, long points, String place) {
        return Map.of("player", name, "points", String.valueOf(points), "place", place,
                "share", Text.number(entry == null ? 0 : entry.share() * 100),
                "reward", String.valueOf(entry == null ? 0 : entry.reward()),
                "countdown", Text.duration(context.scheduler().untilPayout()));
    }

    private static PlayerProfile profile(UUID id, String name) {
        Player online = Bukkit.getPlayer(id);
        if (online != null) return online.getPlayerProfile();
        PlayerProfile cached = PROFILES.get(id);
        if (cached != null) return cached;
        PlayerProfile profile = Bukkit.createProfile(id, name);
        PROFILES.put(id, profile);
        profile.update().thenAccept(updated -> PROFILES.put(id, (PlayerProfile) updated));
        return profile;
    }

    @Override
    public void click(int slot, ClickType type) {
        if (slot == layout.backSlot()) context.nextTick(() -> InvestGUI.open(context, viewer));
    }
}
