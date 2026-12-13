package org.github.sawervatoryy.mirageInvest.storage;

import org.github.sawervatoryy.mirageInvest.config.Settings;
import org.github.sawervatoryy.mirageInvest.model.InvestmentState;
import org.github.sawervatoryy.mirageInvest.model.PayoutEntry;
import org.github.sawervatoryy.mirageInvest.model.PlayerStats;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/** SQLite/MySQL access. All queries run sequentially on one dedicated thread. */
public final class StorageManager {
    public record Data(Map<String, InvestmentState> states, List<PlayerStats> players, Map<String, String> meta) {
    }

    @FunctionalInterface
    private interface SqlWork<T> {
        T run(Connection connection) throws SQLException;
    }

    private final Settings.Storage settings;
    private final File folder;
    private final Logger logger;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> new Thread(r, "MirageInvest-DB"));
    private Connection connection;

    public StorageManager(Settings.Storage settings, File folder, Logger logger) {
        this.settings = settings;
        this.folder = folder;
        this.logger = logger;
    }

    public CompletableFuture<Data> init() {
        return transaction(c -> {
            try (Statement st = c.createStatement()) {
                st.execute("CREATE TABLE IF NOT EXISTS mi_investments (id VARCHAR(64) PRIMARY KEY, level INT NOT NULL, progress INT NOT NULL)");
                st.execute("CREATE TABLE IF NOT EXISTS mi_players (uuid VARCHAR(36) PRIMARY KEY, name VARCHAR(32), points BIGINT NOT NULL, updated_at BIGINT NOT NULL)");
                st.execute("CREATE TABLE IF NOT EXISTS mi_payouts (paid_at BIGINT NOT NULL, place INT NOT NULL, uuid VARCHAR(36), name VARCHAR(32), points BIGINT, reward BIGINT, success INT, PRIMARY KEY (paid_at, place))");
                st.execute("CREATE TABLE IF NOT EXISTS mi_meta (meta_key VARCHAR(64) PRIMARY KEY, meta_value VARCHAR(64))");
            }
            Map<String, InvestmentState> states = new HashMap<>();
            List<PlayerStats> players = new ArrayList<>();
            Map<String, String> meta = new HashMap<>();
            try (Statement st = c.createStatement()) {
                try (ResultSet rs = st.executeQuery("SELECT id, level, progress FROM mi_investments")) {
                    while (rs.next()) states.put(rs.getString(1), new InvestmentState(rs.getInt(2), rs.getInt(3)));
                }
                try (ResultSet rs = st.executeQuery("SELECT uuid, name, points, updated_at FROM mi_players")) {
                    while (rs.next()) {
                        players.add(new PlayerStats(UUID.fromString(rs.getString(1)), rs.getString(2),
                                rs.getLong(3), rs.getLong(4)));
                    }
                }
                try (ResultSet rs = st.executeQuery("SELECT meta_key, meta_value FROM mi_meta")) {
                    while (rs.next()) meta.put(rs.getString(1), rs.getString(2));
                }
            }
            return new Data(states, players, meta);
        });
    }

    public CompletableFuture<Void> save(Map<String, InvestmentState> states, List<PlayerStats> players) {
        return transaction(c -> {
            try (PreparedStatement ps = c.prepareStatement(upsert("mi_investments", "id", "level", "progress"))) {
                for (Map.Entry<String, InvestmentState> e : states.entrySet()) {
                    bind(ps, e.getKey(), e.getValue().level(), e.getValue().progress());
                }
            }
            try (PreparedStatement ps = c.prepareStatement(upsert("mi_players", "uuid", "name", "points", "updated_at"))) {
                for (PlayerStats s : players) bind(ps, s.id().toString(), s.name(), s.points(), s.updatedAt());
            }
            return null;
        });
    }

    /** Stores schedule markers and optionally clears weekly points in one transaction. */
    public CompletableFuture<Void> commitSchedule(Map<String, String> meta, boolean clearPoints) {
        return transaction(c -> {
            try (PreparedStatement ps = c.prepareStatement(upsert("mi_meta", "meta_key", "meta_value"))) {
                for (Map.Entry<String, String> e : meta.entrySet()) bind(ps, e.getKey(), e.getValue());
            }
            if (clearPoints) {
                try (Statement st = c.createStatement()) {
                    st.executeUpdate("DELETE FROM mi_players");
                }
            }
            return null;
        });
    }

    public CompletableFuture<Void> savePayout(long paidAt, List<PayoutEntry> entries) {
        return transaction(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO mi_payouts (paid_at, place, uuid, name, points, reward, success) VALUES (?,?,?,?,?,?,?)")) {
                for (PayoutEntry e : entries) {
                    bind(ps, paidAt, e.place(), e.id().toString(), e.name(), e.points(), e.reward(), e.success() ? 1 : 0);
                }
            }
            return null;
        });
    }

    private static void bind(PreparedStatement ps, Object... values) throws SQLException {
        for (int i = 0; i < values.length; i++) ps.setObject(i + 1, values[i]);
        ps.executeUpdate();
    }

    private String upsert(String table, String key, String... columns) {
        String all = key + ", " + String.join(", ", columns);
        String marks = "?" + ", ?".repeat(columns.length);
        List<String> updates = new ArrayList<>();
        for (String col : columns) {
            updates.add(col + (settings.mysql() ? " = VALUES(" + col + ")" : " = excluded." + col));
        }
        String conflict = settings.mysql() ? " ON DUPLICATE KEY UPDATE " : " ON CONFLICT(" + key + ") DO UPDATE SET ";
        return "INSERT INTO " + table + " (" + all + ") VALUES (" + marks + ")" + conflict + String.join(", ", updates);
    }

    private <T> CompletableFuture<T> transaction(SqlWork<T> work) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                Connection c = connection();
                c.setAutoCommit(false);
                try {
                    T result = work.run(c);
                    c.commit();
                    return result;
                } catch (SQLException | RuntimeException e) {
                    c.rollback();
                    throw e;
                }
            } catch (Exception e) {
                logger.log(Level.SEVERE, "Database error", e);
                throw new IllegalStateException(e);
            }
        }, executor);
    }

    private Connection connection() throws SQLException, ClassNotFoundException {
        if (connection != null && !connection.isClosed() && connection.isValid(3)) return connection;
        if (settings.mysql()) {
            Class.forName("com.mysql.cj.jdbc.Driver");
            connection = DriverManager.getConnection("jdbc:mysql://" + settings.host() + ":" + settings.port() + "/"
                    + settings.database() + "?useSSL=" + settings.ssl() + "&allowPublicKeyRetrieval=true&characterEncoding=utf8",
                    settings.user(), settings.password());
        } else {
            Class.forName("org.sqlite.JDBC");
            folder.mkdirs();
            connection = DriverManager.getConnection("jdbc:sqlite:" + new File(folder, settings.sqliteFile()));
        }
        return connection;
    }

    /** Waits for queued writes; only used on plugin disable. */
    public void close() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(15, TimeUnit.SECONDS)) logger.severe("Database queue was not flushed in time");
            if (connection != null) connection.close();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (SQLException e) {
            logger.log(Level.WARNING, "Cannot close database", e);
        }
    }
}
