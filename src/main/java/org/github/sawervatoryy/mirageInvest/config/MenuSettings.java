package org.github.sawervatoryy.mirageInvest.config;

import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.List;

/** Typed view of menus.yml. */
public record MenuSettings(Main main, Top top) {

    public record Main(String title, int size, Material frame, Material filler, int infoSlot, int topSlot,
                       int barLength, ItemTemplate info, ItemTemplate topButton, ItemTemplate investment,
                       ItemTemplate maxed) {
    }

    public record Top(String title, int size, Material frame, Material filler, List<Integer> headSlots,
                      int personalSlot, int backSlot, ItemTemplate entry, ItemTemplate empty,
                      ItemTemplate personal, ItemTemplate back) {
    }

    static MenuSettings read(YamlConfiguration y) {
        Main main = new Main(y.getString("main.title", "Invest"), size(y.getInt("main.size", 45)),
                material(y.getString("main.frame")), material(y.getString("main.filler")),
                y.getInt("main.info-slot", 4), y.getInt("main.top-slot", 40),
                Math.max(1, y.getInt("main.bar-length", 20)),
                item(y, "main.info", Material.NETHER_STAR), item(y, "main.top-button", Material.GOLDEN_HELMET),
                item(y, "main.investment", Material.PAPER), item(y, "main.maxed", Material.PAPER));
        Top top = new Top(y.getString("top.title", "Top"), size(y.getInt("top.size", 54)),
                material(y.getString("top.frame")), material(y.getString("top.filler")),
                y.getIntegerList("top.head-slots"), y.getInt("top.personal-slot", 49),
                y.getInt("top.back-slot", 45), item(y, "top.entry", Material.PLAYER_HEAD),
                item(y, "top.empty", Material.SKELETON_SKULL), item(y, "top.personal", Material.PLAYER_HEAD),
                item(y, "top.back", Material.ARROW));
        return new MenuSettings(main, top);
    }

    private static ItemTemplate item(YamlConfiguration y, String path, Material fallback) {
        return ItemTemplate.read(y.getConfigurationSection(path), fallback);
    }

    private static int size(int raw) {
        return Math.clamp(raw / 9 * 9, 9, 54);
    }

    private static Material material(String name) {
        Material material = name == null ? null : Material.matchMaterial(name);
        return material == null ? Material.BLACK_STAINED_GLASS_PANE : material;
    }
}
