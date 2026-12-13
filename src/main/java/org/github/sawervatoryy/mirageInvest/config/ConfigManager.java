package org.github.sawervatoryy.mirageInvest.config;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.github.sawervatoryy.mirageInvest.model.Investment;
import org.github.sawervatoryy.mirageInvest.model.InvestmentType;

import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Loads the four configuration files. {@link #load()} is safe to call off the main thread. */
public final class ConfigManager {
    private final JavaPlugin plugin;
    private volatile ConfigBundle current;

    public ConfigManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public ConfigBundle get() {
        return current;
    }

    public void set(ConfigBundle bundle) {
        current = bundle;
    }

    public ConfigBundle load() {
        return new ConfigBundle(Settings.read(yaml("config.yml")), new Lang(yaml("lang.yml")),
                MenuSettings.read(yaml("menus.yml")), readInvestments(yaml("investments.yml")));
    }

    private YamlConfiguration yaml(String name) {
        File file = new File(plugin.getDataFolder(), name);
        if (!file.exists()) plugin.saveResource(name, false);
        YamlConfiguration yaml = new YamlConfiguration();
        try (InputStream defaults = plugin.getResource(name)) {
            yaml.load(file);
            // investments.yml must not get defaults back, otherwise removed branches would reappear
            if (defaults != null && !name.equals("investments.yml")) {
                yaml.setDefaults(YamlConfiguration.loadConfiguration(
                        new InputStreamReader(defaults, StandardCharsets.UTF_8)));
            }
        } catch (IOException | InvalidConfigurationException e) {
            throw new IllegalStateException("Cannot read " + name, e);
        }
        return yaml;
    }

    private Map<String, Investment> readInvestments(YamlConfiguration yaml) {
        Map<String, Investment> result = new LinkedHashMap<>();
        ConfigurationSection root = yaml.getConfigurationSection("investments");
        if (root == null) return result;
        for (String key : root.getKeys(false)) {
            ConfigurationSection s = root.getConfigurationSection(key);
            if (s == null) continue;
            String id = key.toLowerCase(Locale.ROOT);
            InvestmentType type;
            try {
                type = InvestmentType.valueOf(s.getString("type", "").toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Skipping investment " + id + ": unknown type");
                continue;
            }
            Material icon = Material.matchMaterial(s.getString("icon", "PAPER"));
            List<String> description = List.copyOf(s.getStringList("description"));
            result.put(id, new Investment(id, type, s.getString("name", id), description,
                    icon == null ? Material.PAPER : icon, s.getInt("slot", -1),
                    Math.max(1, s.getInt("max-level", 1)), Math.max(0, s.getDouble("cost", 1000)),
                    Math.max(0, s.getDouble("cost-per-level", 0)), Math.max(1, s.getInt("progress-base", 10)),
                    Math.max(0, s.getInt("progress-per-level", 0)), s.getDouble("bonus-per-level", 1),
                    s.getDouble("max-bonus", 0), s.getString("bonus-suffix", ""),
                    List.copyOf(s.getStringList("level-up-commands"))));
        }
        return Collections.unmodifiableMap(result);
    }
}
