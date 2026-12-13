package org.github.sawervatoryy.mirageInvest.util;

import org.bukkit.entity.Player;
import org.github.sawervatoryy.mirageInvest.config.Settings;

public final class Sounds {
    private Sounds() {
    }

    public static void play(Player player, Settings settings, String key) {
        play(player, settings, key, 1f);
    }

    public static void play(Player player, Settings settings, String key, float pitch) {
        String sound = settings.sounds().get(key);
        if (sound != null && !sound.isBlank()) player.playSound(player.getLocation(), sound, 0.7f, pitch);
    }
}
