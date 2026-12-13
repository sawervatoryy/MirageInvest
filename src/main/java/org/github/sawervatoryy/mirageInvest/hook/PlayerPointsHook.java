package org.github.sawervatoryy.mirageInvest.hook;

import org.black_ixx.playerpoints.PlayerPoints;

import java.util.UUID;

/** Gives Mythics through PlayerPoints (works for offline players). */
public final class PlayerPointsHook {
    public boolean give(UUID player, long amount) {
        return PlayerPoints.getInstance().getAPI().give(player, Math.toIntExact(amount));
    }
}
