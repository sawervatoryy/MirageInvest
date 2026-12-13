package org.github.sawervatoryy.mirageInvest.investment;

import org.github.sawervatoryy.mirageInvest.model.PlayerStats;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Thread-safe cache of weekly points and the ranking. */
public final class PointsService {
    private static final Comparator<PlayerStats> ORDER = Comparator
            .comparingLong(PlayerStats::points).reversed()
            .thenComparingLong(PlayerStats::updatedAt);

    private record Ranking(List<PlayerStats> list, Map<UUID, Integer> places) {
    }

    private final Map<UUID, PlayerStats> stats = new ConcurrentHashMap<>();
    private final Set<UUID> dirty = ConcurrentHashMap.newKeySet();
    private Ranking ranking;

    public synchronized void load(Iterable<PlayerStats> loaded) {
        loaded.forEach(s -> stats.put(s.id(), s));
        ranking = null;
    }

    public synchronized long add(UUID id, String name, long amount) {
        PlayerStats updated = stats.merge(id, new PlayerStats(id, name, Math.max(0, amount), System.currentTimeMillis()),
                (old, ignored) -> new PlayerStats(id, name, Math.max(0, old.points() + amount),
                        System.currentTimeMillis()));
        dirty.add(id);
        ranking = null;
        return updated.points();
    }

    /** Result of closing a period: the winners and, after a reset, every removed entry. */
    public record Period(List<PlayerStats> top, List<PlayerStats> removed) {
    }

    /** Atomically takes the top and optionally clears all points (weekly reset). */
    public synchronized Period close(int limit, boolean reset) {
        List<PlayerStats> top = top(limit);
        if (!reset) return new Period(top, List.of());
        List<PlayerStats> removed = new ArrayList<>(stats.values());
        stats.clear();
        dirty.clear();
        ranking = null;
        return new Period(top, removed);
    }

    /** Puts drained points back when the reset could not be saved. */
    public synchronized void restore(List<PlayerStats> drained) {
        drained.forEach(s -> add(s.id(), s.name(), s.points()));
    }

    public long points(UUID id) {
        PlayerStats s = stats.get(id);
        return s == null ? 0 : s.points();
    }

    /** 1-based place, 0 if the player has no points. */
    public synchronized int place(UUID id) {
        return ranking().places().getOrDefault(id, 0);
    }

    public synchronized List<PlayerStats> top(int limit) {
        List<PlayerStats> list = ranking().list();
        return List.copyOf(list.subList(0, Math.min(limit, list.size())));
    }

    private Ranking ranking() {
        if (ranking == null) {
            List<PlayerStats> list = stats.values().stream().filter(s -> s.points() > 0).sorted(ORDER).toList();
            Map<UUID, Integer> places = new HashMap<>();
            for (int i = 0; i < list.size(); i++) places.put(list.get(i).id(), i + 1);
            ranking = new Ranking(list, places);
        }
        return ranking;
    }

    /** Removes and returns the changed entries that need saving. */
    public synchronized List<PlayerStats> takeDirty() {
        List<PlayerStats> result = dirty.stream().map(stats::get).filter(java.util.Objects::nonNull).toList();
        dirty.clear();
        return result;
    }

    public void markDirty(UUID id) {
        dirty.add(id);
    }
}
