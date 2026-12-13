package org.github.sawervatoryy.mirageInvest.model;

import java.util.UUID;

/** One line of a payout: place, points and Mythics reward. */
public record PayoutEntry(int place, UUID id, String name, long points, double share, long reward, boolean success) {

    public PayoutEntry withSuccess(boolean value) {
        return new PayoutEntry(place, id, name, points, share, reward, value);
    }
}
