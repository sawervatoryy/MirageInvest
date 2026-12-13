package org.github.sawervatoryy.mirageInvest.gui;

import com.destroystokyo.paper.profile.PlayerProfile;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.github.sawervatoryy.mirageInvest.config.ItemTemplate;
import org.github.sawervatoryy.mirageInvest.util.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

final class Items {
    private Items() {
    }

    static ItemStack pane(Material material) {
        return create(material, " ", List.of(), Map.of(), List.of(), null);
    }

    static ItemStack of(ItemTemplate template, Map<String, String> vars) {
        return create(template.material(), template.name(), template.lore(), vars, List.of(), null);
    }

    static ItemStack head(ItemTemplate template, Map<String, String> vars, PlayerProfile profile) {
        return create(Material.PLAYER_HEAD, template.name(), template.lore(), vars, List.of(), profile);
    }

    static ItemStack create(Material material, String name, List<String> lore, Map<String, String> vars,
                            List<String> description, PlayerProfile profile) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
        meta.displayName(Text.color(Text.apply(name, vars)));
        List<Component> lines = new ArrayList<>();
        for (String line : lore) {
            if (line.equals("%description%")) description.forEach(d -> lines.add(Text.color(d)));
            else lines.add(Text.color(Text.apply(line, vars)));
        }
        meta.lore(lines);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
        if (profile != null && meta instanceof SkullMeta skull) skull.setPlayerProfile(profile);
        item.setItemMeta(meta);
        return item;
    }
}
