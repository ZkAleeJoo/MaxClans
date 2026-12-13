package org.zkaleejoo.database;

import org.zkaleejoo.MaxClans;
import org.zkaleejoo.models.*;
import org.zkaleejoo.utils.FoliaCompat;

import java.sql.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.logging.Level;

public class ClanStorage {
    private final MaxClans plugin;
    private final DatabaseManager databaseManager;
    private final ExecutorService writer = Executors.newSingleThreadExecutor(
            Thread.ofPlatform().name("MaxClans-storage").factory());
    private volatile boolean failed;
    private final Map<Clan, Object[]> pendingUpdates = new HashMap<>();

    public ClanStorage(MaxClans plugin, DatabaseManager databaseManager) {
        this.plugin = plugin;
        this.databaseManager = databaseManager;
    }

    public CompletableFuture<Map<String, Clan>> initialize() {
        return CompletableFuture.supplyAsync(() -> {
            databaseManager.initialize();
            return loadAllClans();
        }, writer);
    }

    private <T> CompletableFuture<T> submit(DatabaseManager.SqlWork<T> work) {
        return CompletableFuture.supplyAsync(() -> {
            if (failed) throw new IllegalStateException("Clan storage is unavailable");
            try {
                return databaseManager.transaction(work);
            } catch (SQLException | RuntimeException failure) {
                failed = true;
                plugin.getLogger().log(Level.SEVERE, "Clan persistence failed. Stopping MaxClans to protect stored data.", failure);
                if (plugin.isEnabled()) {
                    FoliaCompat.runGlobal(plugin, () -> plugin.getServer().getPluginManager().disablePlugin(plugin));
                }
                throw new CompletionException(failure);
            }
        }, writer);
    }

    public void close() {
        writer.shutdown();
        boolean interrupted = false;
        while (!writer.isTerminated()) {
            try {
                if (!writer.awaitTermination(30, TimeUnit.SECONDS)) {
                    plugin.getLogger().warning("Waiting for queued clan writes before closing the database.");
                }
            } catch (InterruptedException e) {
                interrupted = true;
            }
        }
        if (interrupted) Thread.currentThread().interrupt();
    }

    private static int execute(Connection conn, String sql, Object... parameters) throws SQLException {
        try (PreparedStatement statement = conn.prepareStatement(sql)) {
            for (int i = 0; i < parameters.length; i++) statement.setObject(i + 1, parameters[i]);
            return statement.executeUpdate();
        }
    }

    private static Object[] clanValues(Clan c) {
        return new Object[]{c.getTag(), c.getRawDisplayName(), c.getOwner().toString(), c.isFriendlyFire(),
                c.isOpenJoin(), c.isAllyDamage(), c.isMemberInvites(), c.isVisibleInList(), c.isPublicHome(),
                c.isSpyChat(), c.getKills(), c.getDeaths(), c.getRivalKills(), c.getLevel(), c.getExp(),
                c.getCreatedAt(), c.getName()};
    }

    public void createClan(Clan clan, ClanPlayer leader) {
        Object[] values = clanValues(clan);
        Object[] member = memberValues(leader);
        submit(conn -> {
            execute(conn, "INSERT INTO clans (tag, display_name, owner, friendly_fire, open_join, ally_damage, member_invites, "
                    + "visible_in_list, public_home, spy_chat, kills, deaths, rival_kills, level, exp, created_at, name) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)", values);
            return insertMember(conn, member);
        });
    }

    public void updateClan(Clan clan) {
        synchronized (clan) {
            if (!clan.isActive()) return;
            synchronized (pendingUpdates) {
                if (pendingUpdates.put(clan, clanValues(clan)) != null) return;
            }
            submit(conn -> {
                Object[] values;
                synchronized (pendingUpdates) { values = pendingUpdates.remove(clan); }
                return execute(conn, "UPDATE clans SET tag=?, display_name=?, owner=?, friendly_fire=?, open_join=?, "
                    + "ally_damage=?, member_invites=?, visible_in_list=?, public_home=?, spy_chat=?, kills=?, deaths=?, "
                    + "rival_kills=?, level=?, exp=?, created_at=? WHERE name=?", values);
            });
        }
    }

    public void deleteClan(String name) {
        submit(conn -> {
            // Early schemas may lack cascading foreign keys.
            execute(conn, "DELETE FROM clan_allies WHERE clan_name=? OR ally_name=?", name, name);
            execute(conn, "DELETE FROM clan_players WHERE clan_name=?", name);
            execute(conn, "DELETE FROM clan_homes WHERE clan_name=?", name);
            execute(conn, "DELETE FROM clan_chests WHERE clan_name=?", name);
            execute(conn, "DELETE FROM clan_quests WHERE clan_name=?", name);
            return execute(conn, "DELETE FROM clans WHERE name=?", name);
        });
    }

    public void saveHome(String clan, ClanHome home) {
        submit(conn -> {
            execute(conn, "DELETE FROM clan_homes WHERE clan_name=? AND LOWER(name)=?", clan, home.getName().toLowerCase(Locale.ROOT));
            return execute(conn, "INSERT INTO clan_homes (clan_name,name,world,x,y,z,yaw,pitch,created_at) VALUES (?,?,?,?,?,?,?,?,?)",
                    clan, home.getName(), home.getWorldName(), home.getX(), home.getY(), home.getZ(), home.getYaw(), home.getPitch(), home.getCreatedAt());
        });
    }

    public void deleteHome(String clan, String home) {
        submit(conn -> execute(conn, "DELETE FROM clan_homes WHERE clan_name=? AND LOWER(name)=?", clan, home.toLowerCase(Locale.ROOT)));
    }

    private static Object[] memberValues(ClanPlayer member) {
        return new Object[]{member.getUuid().toString(), member.getClanName(), member.getRole().name(), member.getJoinedAt()};
    }

    private static int insertMember(Connection conn, Object[] member) throws SQLException {
        return execute(conn, "INSERT INTO clan_players (uuid,clan_name,role,joined_at) VALUES (?,?,?,?)", member);
    }

    public void saveClanPlayer(ClanPlayer member) {
        Object[] values = memberValues(member);
        submit(conn -> insertMember(conn, values));
    }

    public void removeClanPlayer(UUID uuid) {
        submit(conn -> execute(conn, "DELETE FROM clan_players WHERE uuid=?", uuid.toString()));
    }

    public void updateClanPlayerRole(UUID uuid, ClanRole role) {
        submit(conn -> execute(conn, "UPDATE clan_players SET role=? WHERE uuid=?", role.name(), uuid.toString()));
    }

    public Map<String, Clan> loadAllClans() {
        Map<String, Clan> clans = new HashMap<>();

        try (Connection conn = databaseManager.getConnection()) {
            try (Statement stmt = conn.createStatement();
                    ResultSet rs = stmt.executeQuery("SELECT * FROM clans")) {

                while (rs.next()) {
                    String name = rs.getString("name");
                    String tag = rs.getString("tag");
                    UUID owner = UUID.fromString(rs.getString("owner"));
                    boolean friendlyFire = rs.getBoolean("friendly_fire");
                    long createdAt = rs.getLong("created_at");

                    Clan clan = new Clan(name, tag, owner, friendlyFire, createdAt);
                    clan.setDisplayName(rs.getString("display_name"));
                    clan.setOpenJoin(rs.getBoolean("open_join"));
                    clan.setAllyDamage(rs.getBoolean("ally_damage"));
                    clan.setMemberInvites(rs.getBoolean("member_invites"));
                    clan.setVisibleInList(rs.getBoolean("visible_in_list"));
                    clan.setPublicHome(rs.getBoolean("public_home"));
                    clan.setSpyChat(rs.getBoolean("spy_chat"));
                    clan.setKills(rs.getInt("kills"));
                    clan.setDeaths(rs.getInt("deaths"));
                    clan.setRivalKills(rs.getInt("rival_kills"));
                    clan.setLevel(rs.getInt("level"));
                    clan.setExp(rs.getInt("exp"));
                    clan.setBankBalance(rs.getDouble("bank_balance"));

                    if (clans.put(name.toLowerCase(Locale.ROOT), clan) != null) {
                        throw new SQLException("Duplicate case-insensitive clan name: " + name);
                    }
                }
            }

            try (Statement stmt = conn.createStatement();
                    ResultSet rs = stmt.executeQuery("SELECT * FROM clan_players")) {

                while (rs.next()) {
                    UUID uuid = UUID.fromString(rs.getString("uuid"));
                    String clanName = rs.getString("clan_name");
                    ClanRole role = ClanRole.valueOf(rs.getString("role"));
                    long joinedAt = rs.getLong("joined_at");

                    Clan clan = clans.get(clanName.toLowerCase(java.util.Locale.ROOT));
                    if (clan == null || (role == ClanRole.LEADER) != uuid.equals(clan.getOwner())) {
                        throw new SQLException("Invalid member or owner role in clan " + clanName);
                    }
                    if (joinedAt <= 0) {
                        joinedAt = clan.getCreatedAt();
                    }
                    clan.addMember(new ClanPlayer(uuid, clan.getName(), role, joinedAt));
                }
            }

            for (Clan clan : clans.values()) {
                if (!clan.hasMember(clan.getOwner())) {
                    throw new SQLException("Missing leader for clan " + clan.getName());
                }
            }

            try (Statement stmt = conn.createStatement();
                    ResultSet rs = stmt.executeQuery("SELECT * FROM clan_homes")) {

                while (rs.next()) {
                    String clanName = rs.getString("clan_name");
                    String homeName = rs.getString("name");
                    String world = rs.getString("world");
                    double x = rs.getDouble("x");
                    double y = rs.getDouble("y");
                    double z = rs.getDouble("z");
                    float yaw = rs.getFloat("yaw");
                    float pitch = rs.getFloat("pitch");
                    long createdAt = rs.getLong("created_at");

                    Clan clan = clans.get(clanName.toLowerCase(java.util.Locale.ROOT));
                    if (clan != null) {
                        ClanHome home = new ClanHome(homeName, world, x, y, z, yaw, pitch, createdAt);
                        clan.setHome(home);
                    }
                }
            }

            try (Statement stmt = conn.createStatement();
                    ResultSet rs = stmt.executeQuery("SELECT * FROM clan_allies")) {

                while (rs.next()) {
                    String clanName = rs.getString("clan_name");
                    String allyName = rs.getString("ally_name");

                    Clan clan = clans.get(clanName.toLowerCase(java.util.Locale.ROOT));
                    if (clan != null) {
                        clan.addAlly(allyName);
                    }
                }
            }

            try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery("SELECT clan_name FROM clan_bank_transfers")) {
                while (rs.next()) {
                    Clan clan = clans.get(rs.getString(1).toLowerCase(Locale.ROOT));
                    if (clan != null) {
                        clan.beginBankTransfer();
                        plugin.getLogger().warning("Pending Vault transfer for " + clan.getName() + ". Reconcile before using its bank.");
                    }
                }
            }
            plugin.getLogger().info("Loaded " + clans.size() + " clans from database.");
        } catch (SQLException e) {
            throw new IllegalStateException("Could not load complete clan data", e);
        }

        return clans;
    }

    public void saveAlly(String clan, String ally) {
        submit(conn -> {
            String sql = "INSERT INTO clan_allies (clan_name,ally_name) VALUES (?,?)";
            execute(conn, sql, clan, ally);
            return execute(conn, sql, ally, clan);
        });
    }

    public void removeAlly(String clan, String ally) {
        submit(conn -> execute(conn, "DELETE FROM clan_allies WHERE (clan_name=? AND ally_name=?) OR (clan_name=? AND ally_name=?)",
                clan, ally, ally, clan));
    }

    public CompletableFuture<String> loadClanChest(String name) {
        return submit(conn -> {
            try (PreparedStatement ps = conn.prepareStatement("SELECT inventory_data FROM clan_chests WHERE clan_name=?")) {
                ps.setString(1, name);
                try (ResultSet rows = ps.executeQuery()) {
                    return rows.next() ? rows.getString(1) : null;
                }
            }
        });
    }

    public void saveClanChest(String name, String data) {
        boolean mysql = databaseManager.getType() == DatabaseManager.DatabaseType.MYSQL;
        String sql = "INSERT INTO clan_chests (clan_name,inventory_data,updated_at) VALUES (?,?,?) "
                + (mysql ? "ON DUPLICATE KEY UPDATE inventory_data=VALUES(inventory_data),updated_at=VALUES(updated_at)"
                         : "ON CONFLICT(clan_name) DO UPDATE SET inventory_data=excluded.inventory_data,updated_at=excluded.updated_at");
        submit(conn -> execute(conn, sql, name, data, System.currentTimeMillis()));
    }

    public CompletableFuture<Boolean> prepareTransfer(Clan clan, UUID id, UUID player, double amount, boolean withdrawal) {
        return submit(conn -> {
            if (withdrawal && bankBalance(conn, clan.getName()) < amount) return false;
            execute(conn, "INSERT INTO clan_bank_transfers (clan_name,id,player_uuid,amount,withdrawal,created_at) VALUES (?,?,?,?,?,?)",
                    clan.getName(), id.toString(), player.toString(), amount, withdrawal, System.currentTimeMillis());
            return true;
        });
    }

    public CompletableFuture<Double> finishTransfer(String name, UUID id, boolean paid) {
        return submit(conn -> {
            if (paid) {
                java.math.BigDecimal delta;
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT amount, withdrawal FROM clan_bank_transfers WHERE clan_name=? AND id=?")) {
                    ps.setString(1, name);
                    ps.setString(2, id.toString());
                    try (ResultSet row = ps.executeQuery()) {
                        if (!row.next()) throw new SQLException("Missing prepared bank transfer " + id);
                        delta = java.math.BigDecimal.valueOf(row.getDouble(1));
                        if (row.getBoolean(2)) delta = delta.negate();
                    }
                }
                // Keep the existing DOUBLE schema, but add exact decimal amounts before converting back.
                var balance = java.math.BigDecimal.valueOf(bankBalance(conn, name)).add(delta);
                if (balance.signum() < 0 || execute(conn, "UPDATE clans SET bank_balance=? WHERE name=?",
                        balance.doubleValue(), name) != 1) throw new SQLException("Invalid bank balance for " + id);
            }
            if (execute(conn, "DELETE FROM clan_bank_transfers WHERE clan_name=? AND id=?", name, id.toString()) != 1) {
                throw new SQLException("Missing bank transfer " + id);
            }
            return bankBalance(conn, name);
        });
    }

    private static double bankBalance(Connection conn, String name) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT bank_balance FROM clans WHERE name=?")) {
            ps.setString(1, name);
            try (ResultSet rows = ps.executeQuery()) {
                if (!rows.next()) throw new SQLException("Clan unavailable: " + name);
                return rows.getDouble(1);
            }
        }
    }

    public void saveQuestProgress(ClanQuestProgress progress) {
        String sql = "INSERT INTO clan_quests (clan_name,quest_id,progress,completed,assigned_date) VALUES (?,?,?,?,?) "
                + (databaseManager.getType() == DatabaseManager.DatabaseType.MYSQL
                ? "ON DUPLICATE KEY UPDATE progress=VALUES(progress),completed=VALUES(completed)"
                : "ON CONFLICT(clan_name,quest_id,assigned_date) DO UPDATE SET progress=excluded.progress,completed=excluded.completed");
        Object[] values = {progress.getClanName(), progress.getQuestId(), progress.getProgress(), progress.isCompleted(), progress.getAssignedDate()};
        submit(conn -> execute(conn, sql, values));
    }

    public Map<String, org.zkaleejoo.models.ClanQuestProgress> loadQuestProgressForClan(String clanName, String date) {
        Map<String, org.zkaleejoo.models.ClanQuestProgress> result = new HashMap<>();
        String sql = "SELECT quest_id, progress, completed, assigned_date FROM clan_quests WHERE LOWER(clan_name) = ? AND assigned_date = ?";
        try (Connection conn = databaseManager.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, clanName.toLowerCase(java.util.Locale.ROOT));
            ps.setString(2, date);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String questId = rs.getString("quest_id");
                    int prog = rs.getInt("progress");
                    boolean comp = rs.getBoolean("completed");
                    String assignedDate = rs.getString("assigned_date");
                    result.put(questId, new org.zkaleejoo.models.ClanQuestProgress(clanName, questId, prog, comp, assignedDate));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not load clan quest progress for " + clanName, e);
        }
        return result;
    }
}
