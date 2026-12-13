package org.github.sawervatoryy.mirageInvest.model;

import java.util.UUID;

/** Weekly investment points of a player. */
public record PlayerStats(UUID id, String name, long points, long updatedAt) {
}
