package org.zkaleejoo.database;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.zkaleejoo.MaxClans;

import java.io.File;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.ResultSet;
import java.util.logging.Level;

public class DatabaseManager {

    private final MaxClans plugin;
    private volatile HikariDataSource dataSource;
    private DatabaseType type;

    public enum DatabaseType {
        SQLITE, MYSQL
    }

    public DatabaseManager(MaxClans plugin) {
        this.plugin = plugin;
    }

    public void initialize() {
        String dbType = plugin.getMainConfigManager().getDatabaseType();

        if ("mysql".equalsIgnoreCase(dbType)) {
            type = DatabaseType.MYSQL;
            connectMySQL();
        } else if ("sqlite".equalsIgnoreCase(dbType)) {
            type = DatabaseType.SQLITE;
            connectSQLite();
        } else {
            throw new IllegalArgumentException("Unknown database.type: " + dbType);
        }

        createTables();
    }

    private void connectSQLite() {
        try {
            File dbFile = new File(plugin.getDataFolder(), "clans.db");
            if (!dbFile.exists()) {
                plugin.getDataFolder().mkdirs();
            }

            HikariConfig config = new HikariConfig();
            config.setPoolName("MaxClans-SQLite-Pool");
            config.setDriverClassName("org.sqlite.JDBC");
            config.setJdbcUrl("jdbc:sqlite:" + dbFile.getAbsolutePath());
            config.addDataSourceProperty("foreign_keys", "true");
            config.addDataSourceProperty("busy_timeout", "5000");
            config.addDataSourceProperty("synchronous", "FULL");
            config.setMaximumPoolSize(1);
            config.setMinimumIdle(1);
            config.setConnectionTimeout(10000);
            config.setIdleTimeout(600000);
            config.setMaxLifetime(1800000);

            dataSource = new HikariDataSource(config);

            try (Connection conn = dataSource.getConnection(); Statement stmt = conn.createStatement()) {
                stmt.execute("PRAGMA journal_mode = WAL;");
            }

            plugin.getLogger().info("SQLite database pool connected successfully with WAL mode.");
        } catch (SQLException e) {
            throw new IllegalStateException("Could not initialize SQLite", e);
        }
    }

    private void connectMySQL() {
        try {
            String host = plugin.getMainConfigManager().getDatabaseHost();
            int port = plugin.getMainConfigManager().getDatabasePort();
            String database = plugin.getMainConfigManager().getDatabaseName();
            if (host == null || !host.matches("[a-zA-Z0-9._:-]+|\\[[0-9a-fA-F:]+\\]") || port < 1 || port > 65535
                    || database == null || !database.matches("[\\p{L}0-9_$-]{1,64}"))
                throw new IllegalArgumentException("Invalid MySQL hostname, port or database name");
            String username = plugin.getMainConfigManager().getDatabaseUsername();
            String password = plugin.getMainConfigManager().getDatabasePassword();

            HikariConfig config = new HikariConfig();
            config.setPoolName("MaxClans-MySQL-Pool");
            config.setDriverClassName("com.mysql.cj.jdbc.Driver");
            config.setJdbcUrl("jdbc:mysql://" + host + ":" + port + "/" + database);
            config.addDataSourceProperty("sslMode", plugin.getMainConfigManager().getConfigFile()
                    .getString("database.ssl-mode", "PREFERRED"));
            config.addDataSourceProperty("connectTimeout", "5000");
            config.addDataSourceProperty("socketTimeout", "15000");
            config.setUsername(username);
            config.setPassword(password);

            org.bukkit.configuration.file.FileConfiguration fileConfig = plugin.getMainConfigManager().getConfigFile();
            int maxPoolSize = (fileConfig != null) ? fileConfig.getInt("database.pool.maximum-pool-size", 10) : 10;
            int minIdle = (fileConfig != null) ? fileConfig.getInt("database.pool.minimum-idle", 2) : 2;
            long timeout = (fileConfig != null) ? fileConfig.getLong("database.pool.connection-timeout", 10000L) : 10000L;

            config.setMaximumPoolSize(Math.clamp(maxPoolSize, 1, 64));
            config.setMinimumIdle(Math.clamp(minIdle, 0, config.getMaximumPoolSize()));
            config.setConnectionTimeout(Math.clamp(timeout, 1000L, 30000L));
            config.setIdleTimeout(600000);
            config.setMaxLifetime(1800000);

            config.addDataSourceProperty("cachePrepStmts", "true");
            config.addDataSourceProperty("prepStmtCacheSize", "250");
            config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
            config.addDataSourceProperty("useServerPrepStmts", "true");

            dataSource = new HikariDataSource(config);
            plugin.getLogger().info("MySQL HikariCP database pool connected successfully.");
        } catch (Exception e) {
            throw new IllegalStateException("Could not open the configured MySQL database", e);
        }
    }

    private void createTables() {
        String engine = (type == DatabaseType.MYSQL) ? " ENGINE=InnoDB DEFAULT CHARSET=utf8mb4" : "";

        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS clans ("
                    + "name VARCHAR(64) PRIMARY KEY,"
                    + "tag VARCHAR(64) NOT NULL,"
                    + "display_name VARCHAR(255) DEFAULT NULL,"
                    + "owner VARCHAR(36) NOT NULL,"
                    + "friendly_fire BOOLEAN DEFAULT 0,"
                    + "open_join BOOLEAN DEFAULT 0,"
                    + "ally_damage BOOLEAN DEFAULT 0,"
                    + "member_invites BOOLEAN DEFAULT 0,"
                    + "visible_in_list BOOLEAN DEFAULT 1,"
                    + "public_home BOOLEAN DEFAULT 0,"
                    + "spy_chat BOOLEAN DEFAULT 0,"
                    + "kills INT DEFAULT 0,"
                    + "deaths INT DEFAULT 0,"
                    + "rival_kills INT DEFAULT 0,"
                    + "level INT DEFAULT 1,"
                    + "exp INT DEFAULT 0,"
                    + "bank_balance DOUBLE DEFAULT 0.0,"
                    + "created_at BIGINT NOT NULL"
                    + ")" + engine);

            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS clan_players ("
                    + "uuid VARCHAR(36) PRIMARY KEY,"
                    + "clan_name VARCHAR(64) NOT NULL,"
                    + "role VARCHAR(16) NOT NULL DEFAULT 'MEMBER',"
                    + "joined_at BIGINT NOT NULL DEFAULT 0,"
                    + "FOREIGN KEY (clan_name) REFERENCES clans(name) ON DELETE CASCADE"
                    + ")" + engine);

            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS clan_homes ("
                    + "clan_name VARCHAR(64) NOT NULL,"
                    + "name VARCHAR(32) NOT NULL,"
                    + "world VARCHAR(64) NOT NULL,"
                    + "x DOUBLE NOT NULL,"
                    + "y DOUBLE NOT NULL,"
                    + "z DOUBLE NOT NULL,"
                    + "yaw FLOAT NOT NULL,"
                    + "pitch FLOAT NOT NULL,"
                    + "created_at BIGINT NOT NULL,"
                    + "PRIMARY KEY (clan_name, name),"
                    + "FOREIGN KEY (clan_name) REFERENCES clans(name) ON DELETE CASCADE"
                    + ")" + engine);

            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS clan_chests ("
                    + "clan_name VARCHAR(64) PRIMARY KEY,"
                    + "inventory_data " + (type == DatabaseType.MYSQL ? "LONGTEXT" : "TEXT") + " NOT NULL,"
                    + "updated_at BIGINT NOT NULL,"
                    + "FOREIGN KEY (clan_name) REFERENCES clans(name) ON DELETE CASCADE"
                    + ")" + engine);

            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS clan_allies ("
                    + "clan_name VARCHAR(64) NOT NULL,"
                    + "ally_name VARCHAR(64) NOT NULL,"
                    + "PRIMARY KEY (clan_name, ally_name),"
                    + "FOREIGN KEY (clan_name) REFERENCES clans(name) ON DELETE CASCADE"
                    + ")" + engine);

            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS clan_quests ("
                    + "clan_name VARCHAR(64) NOT NULL,"
                    + "quest_id VARCHAR(64) NOT NULL,"
                    + "progress INT DEFAULT 0,"
                    + "completed BOOLEAN DEFAULT 0,"
                    + "assigned_date VARCHAR(16) NOT NULL,"
                    + "PRIMARY KEY (clan_name, quest_id, assigned_date),"
                    + "FOREIGN KEY (clan_name) REFERENCES clans(name) ON DELETE CASCADE"
                    + ")" + engine);

            addColumn(conn, "clans", "level", "INT DEFAULT 1");
            addColumn(conn, "clans", "exp", "INT DEFAULT 0");
            addColumn(conn, "clans", "bank_balance", "DOUBLE DEFAULT 0.0");
            addColumn(conn, "clan_players", "joined_at", "BIGINT DEFAULT 0");
            addColumn(conn, "clans", "open_join", "BOOLEAN DEFAULT 0");
            addColumn(conn, "clans", "ally_damage", "BOOLEAN DEFAULT 0");
            addColumn(conn, "clans", "member_invites", "BOOLEAN DEFAULT 0");
            addColumn(conn, "clans", "visible_in_list", "BOOLEAN DEFAULT 1");
            addColumn(conn, "clans", "public_home", "BOOLEAN DEFAULT 0");
            addColumn(conn, "clans", "spy_chat", "BOOLEAN DEFAULT 0");
            addColumn(conn, "clans", "kills", "INT DEFAULT 0");
            addColumn(conn, "clans", "deaths", "INT DEFAULT 0");
            addColumn(conn, "clans", "rival_kills", "INT DEFAULT 0");
            addColumn(conn, "clans", "display_name", "VARCHAR(255) DEFAULT NULL");
            if (type == DatabaseType.MYSQL) {
                widenColumn(conn, "clans", "tag", 64, "VARCHAR(64) NOT NULL");
                widenColumn(conn, "clan_chests", "inventory_data", 16777215, "LONGTEXT NOT NULL");
            }
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS clan_bank_transfers ("
                    + "clan_name VARCHAR(64) PRIMARY KEY, id VARCHAR(36) NOT NULL UNIQUE, player_uuid VARCHAR(36) NOT NULL,"
                    + "amount DOUBLE NOT NULL, withdrawal BOOLEAN NOT NULL, created_at BIGINT NOT NULL,"
                    + "FOREIGN KEY (clan_name) REFERENCES clans(name))" + engine);
            if (type == DatabaseType.SQLITE) {
                stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_players_clan ON clan_players(clan_name)");
            }

            plugin.getLogger().info("Database tables created/verified successfully.");
        } catch (SQLException e) {
            throw new IllegalStateException("Could not prepare clan tables", e);
        }
    }

    private void addColumn(Connection conn, String table, String column, String definition) throws SQLException {
        try (ResultSet found = conn.getMetaData().getColumns(conn.getCatalog(), null, table, column)) {
            if (found.next()) return;
        }
        try (Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
        }
    }

    private void widenColumn(Connection conn, String table, String column, int minimum, String definition) throws SQLException {
        try (ResultSet found = conn.getMetaData().getColumns(conn.getCatalog(), null, table, column)) {
            if (!found.next() || found.getInt("COLUMN_SIZE") >= minimum) return;
        }
        try (Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("ALTER TABLE " + table + " MODIFY COLUMN " + column + " " + definition);
        }
    }

    @FunctionalInterface
    interface SqlWork<T> {
        T execute(Connection connection) throws SQLException;
    }

    <T> T transaction(SqlWork<T> work) throws SQLException {
        try (Connection connection = getConnection()) {
            connection.setAutoCommit(false);
            try {
                T result = work.execute(connection);
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException failure) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackFailure) {
                    failure.addSuppressed(rollbackFailure);
                }
                throw failure;
            }
        }
    }

    public Connection getConnection() throws SQLException {
        HikariDataSource pool = dataSource;
        if (pool == null || pool.isClosed()) {
            throw new SQLException("MaxClans database pool is closed");
        }
        Connection connection = pool.getConnection();
        // The pool proxy can be open while the physical driver connection has already closed.
        try {
            if (!connection.unwrap(Connection.class).isClosed()) return connection;
        } catch (SQLException checkFailed) {
            pool.evictConnection(connection);
            throw checkFailed;
        }
        pool.evictConnection(connection);
        return pool.getConnection();
    }

    public void close() {
        try {
            if (dataSource != null && !dataSource.isClosed()) {
                dataSource.close();
                dataSource = null;
                plugin.getLogger().info("Database connection pool closed.");
            }
        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to close database connection pool!", e);
        }
    }

    public DatabaseType getType() {
        return type;
    }
}
