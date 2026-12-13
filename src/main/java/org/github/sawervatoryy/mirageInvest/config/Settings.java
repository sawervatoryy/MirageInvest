package org.github.sawervatoryy.mirageInvest.config;

import org.bukkit.configuration.ConfigurationSection;

import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;

/** Typed, immutable view of config.yml. */
public record Settings(Storage storage, ZoneId zone, long prizePool, int topSize, boolean catchUp,
                       boolean weeklyReset, long clickCooldownMs, int shiftLeft, int shiftRight,
                       boolean animation, int animationPeriod, boolean gunpowderPlayerKill,
                       boolean borderEnabled, int borderSeconds, Map<String, Border> borders,
                       Map<String, String> sounds) {

    public record Storage(boolean mysql, String sqliteFile, String host, int port, String database,
                          String user, String password, boolean ssl) {
    }

    public record Border(double baseRadius, double radiusPerLevel) {
    }

    static Settings read(ConfigurationSection c) {
        Storage storage = new Storage("mysql".equalsIgnoreCase(c.getString("storage.type", "sqlite")),
                c.getString("storage.sqlite-file", "data.db"), c.getString("storage.mysql.host", "localhost"),
                c.getInt("storage.mysql.port", 3306), c.getString("storage.mysql.database", "minecraft"),
                c.getString("storage.mysql.user", "root"), c.getString("storage.mysql.password", ""),
                c.getBoolean("storage.mysql.use-ssl"));

        Map<String, Border> borders = new HashMap<>();
        ConfigurationSection worlds = c.getConfigurationSection("world-border.worlds");
        if (worlds != null) {
            for (String world : worlds.getKeys(false)) {
                borders.put(world, new Border(worlds.getDouble(world + ".base-radius", 5000),
                        worlds.getDouble(world + ".radius-per-level", 0)));
            }
        }
        Map<String, String> sounds = new HashMap<>();
        ConfigurationSection soundSection = c.getConfigurationSection("sounds");
        if (soundSection != null) {
            soundSection.getKeys(false).forEach(key -> sounds.put(key, soundSection.getString(key, "")));
        }
        return new Settings(storage, ZoneId.of(c.getString("rewards.timezone", "Europe/Moscow")),
                Math.max(0, c.getLong("rewards.prize-pool", 2500)), Math.max(1, c.getInt("rewards.top-size", 10)),
                c.getBoolean("rewards.catch-up-missed", true), c.getBoolean("rewards.weekly-reset", true),
                c.getLong("investing.click-cooldown-ms", 200), c.getInt("investing.shift-left-amount", 5),
                c.getInt("investing.shift-right-amount", 10), c.getBoolean("menu-animation", true),
                Math.max(1, c.getInt("animation-period-ticks", 2)),
                c.getBoolean("gunpowder.require-player-kill", true), c.getBoolean("world-border.enabled", true),
                c.getInt("world-border.transition-seconds", 30), Map.copyOf(borders), Map.copyOf(sounds));
    }
}
