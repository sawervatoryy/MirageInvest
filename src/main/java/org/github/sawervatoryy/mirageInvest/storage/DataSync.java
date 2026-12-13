package org.github.sawervatoryy.mirageInvest.storage;

import org.github.sawervatoryy.mirageInvest.investment.InvestmentRegistry;
import org.github.sawervatoryy.mirageInvest.investment.PointsService;
import org.github.sawervatoryy.mirageInvest.model.InvestmentState;
import org.github.sawervatoryy.mirageInvest.model.PlayerStats;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/** Writes changed data to storage. Called periodically, so bursts of clicks become one transaction. */
public final class DataSync {
    private final StorageManager storage;
    private final InvestmentRegistry registry;
    private final PointsService points;
    private final Set<String> dirtyInvestments = ConcurrentHashMap.newKeySet();

    public DataSync(StorageManager storage, InvestmentRegistry registry, PointsService points) {
        this.storage = storage;
        this.registry = registry;
        this.points = points;
    }

    public void markInvestment(String id) {
        dirtyInvestments.add(id);
    }

    /** Snapshots dirty data now and queues it on the database thread (FIFO order). */
    public synchronized CompletableFuture<Void> flush() {
        Map<String, InvestmentState> states = new HashMap<>();
        for (String id : Set.copyOf(dirtyInvestments)) {
            dirtyInvestments.remove(id);
            states.put(id, registry.state(id));
        }
        List<PlayerStats> players = points.takeDirty();
        if (states.isEmpty() && players.isEmpty()) return CompletableFuture.completedFuture(null);
        return storage.save(states, players).whenComplete((ok, error) -> {
            if (error == null) return;
            dirtyInvestments.addAll(states.keySet());
            players.forEach(p -> points.markDirty(p.id()));
        });
    }

    public record Closing(PointsService.Period period, CompletableFuture<Void> saved) {
    }

    /**
     * Closes a period. Shares the lock with {@link #flush()}, so an older snapshot can never be written
     * after the points table has been cleared.
     */
    public synchronized Closing closePeriod(int limit, boolean reset, Map<String, String> meta) {
        PointsService.Period period = points.close(limit, reset);
        return new Closing(period, storage.commitSchedule(meta, reset));
    }
}
