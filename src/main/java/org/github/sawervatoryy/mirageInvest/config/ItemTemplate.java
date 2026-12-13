package org.github.sawervatoryy.mirageInvest.config;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

import java.util.List;

public record ItemTemplate(Material material, String name, List<String> lore) {

    static ItemTemplate read(ConfigurationSection section, Material fallback) {
        if (section == null) return new ItemTemplate(fallback, " ", List.of());
        Material material = Material.matchMaterial(section.getString("material", fallback.name()));
        return new ItemTemplate(material == null ? fallback : material, section.getString("name", " "),
                section.getStringList("lore"));
    }
}
