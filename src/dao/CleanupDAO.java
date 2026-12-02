package dao;

import database.DBConnection;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Owner only: really DELETES records (everything else in CUE 147 only changes a status).
 *   - deleteBill: one bill with its payments, and its game and food if nothing else uses them
 *   - startFresh: all bills, games, payments, food orders, membership sales, bookings and expenses
 *     (for example the demo data before the club opens). Setup stays: tables, prices, plans, menu, staff, logins.
 * Each runs in ONE transaction: either everything is deleted, or nothing.
 */
public class CleanupDAO {

    /** Deletes a bill completely and writes one line in deleted_bills. Returns false if the bill does not exist. */
    public boolean deleteBill(int billId, String deletedBy, String reason) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                String info = "SELECT b.bill_number, b.session_id, b.final_amount, b.created_at, c.name, t.table_name, "
                        + "COALESCE((SELECT p.status FROM payments p WHERE p.bill_id = b.bill_id), 'UNPAID') AS payment "
                        + "FROM bills b JOIN sessions s ON s.session_id = b.session_id "
                        + "JOIN customers c ON c.customer_id = s.customer_id JOIN game_tables t ON t.table_id = s.table_id "
                        + "WHERE b.bill_id = ? FOR UPDATE";
                int sessionId;
                try (PreparedStatement ps = con.prepareStatement(info)) {
                    ps.setInt(1, billId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) { con.rollback(); return false; }
                        sessionId = rs.getInt("session_id");
                        try (PreparedStatement log = con.prepareStatement(
                                "INSERT INTO deleted_bills (bill_number, bill_date, customer_name, table_name, final_amount, payment, "
                                + "deleted_at, deleted_by, reason) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
                            log.setString(1, rs.getString("bill_number"));
                            log.setTimestamp(2, rs.getTimestamp("created_at"));
                            log.setString(3, rs.getString("name"));
                            log.setString(4, rs.getString("table_name"));
                            log.setBigDecimal(5, rs.getBigDecimal("final_amount"));
                            log.setString(6, rs.getString("payment"));
                            log.setTimestamp(7, Timestamp.valueOf(LocalDateTime.now().withNano(0)));
                            log.setString(8, deletedBy);
                            log.setString(9, reason);
                            log.executeUpdate();
                        }
                    }
                }
                update(con, "DELETE FROM payment_parts WHERE payment_id IN (SELECT payment_id FROM payments WHERE bill_id = ?)", billId);
                update(con, "DELETE FROM payments WHERE bill_id = ?", billId);
                update(con, "DELETE FROM bills WHERE bill_id = ?", billId);
                // the game and its food go too, unless the game is running again (reopened) or has another bill
                boolean gameStillUsed;
                try (PreparedStatement ps = con.prepareStatement(
                        "SELECT (SELECT COUNT(*) FROM bills WHERE session_id = ?) + (SELECT COUNT(*) FROM sessions WHERE session_id = ? AND status = 'ACTIVE')")) {
                    ps.setInt(1, sessionId);
                    ps.setInt(2, sessionId);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        gameStillUsed = rs.getInt(1) > 0;
                    }
                }
                if (!gameStillUsed) {
                    update(con, "DELETE FROM order_items WHERE session_id = ?", sessionId);
                    update(con, "DELETE FROM sessions WHERE session_id = ?", sessionId);
                }
                con.commit();
                return true;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    /** How many records "Start fresh" would delete, for example {"Bills" = 23, "Games" = 25, ...}. */
    public Map<String, Integer> historyCounts() throws SQLException {
        Map<String, Integer> counts = new LinkedHashMap<>();
        try (Connection con = DBConnection.getConnection(); Statement st = con.createStatement()) {
            counts.put("Bills", count(st, "SELECT COUNT(*) FROM bills"));
            counts.put("Games", count(st, "SELECT COUNT(*) FROM sessions"));
            counts.put("Membership sales", count(st, "SELECT COUNT(*) FROM memberships"));
            counts.put("Bookings", count(st, "SELECT COUNT(*) FROM bookings"));
            counts.put("Expenses", count(st, "SELECT COUNT(*) FROM expenses"));
            counts.put("Customers", count(st, "SELECT COUNT(*) FROM customers WHERE is_walk_in = FALSE"));
        }
        return counts;
    }

    public int countRunningGames() throws SQLException {
        try (Connection con = DBConnection.getConnection(); Statement st = con.createStatement()) {
            return count(st, "SELECT COUNT(*) FROM sessions WHERE status = 'ACTIVE'");
        }
    }

    /**
     * Deletes all history. Kept: tables, prices, membership plans, menu, Billed-by names, logins, backup list,
     * and (unless alsoCustomers) the customers. Walk-in guests always stay (the app needs them).
     */
    public void startFresh(boolean alsoCustomers) throws SQLException {
        String[] steps = {
                "DELETE FROM payment_parts",
                "DELETE FROM payments",
                "DELETE FROM bills",
                "DELETE FROM order_items",
                "DELETE FROM sessions",
                "DELETE FROM memberships",
                "DELETE FROM bookings",
                "DELETE FROM expense_changes",
                "DELETE FROM expenses",
                "DELETE FROM staff_shifts",
                "DELETE FROM deleted_bills",
        };
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try (Statement st = con.createStatement()) {
                for (String sql : steps) st.executeUpdate(sql);
                if (alsoCustomers) st.executeUpdate("DELETE FROM customers WHERE is_walk_in = FALSE");
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        }
    }

    /** The list of deleted bills, newest first: {bill no, bill date, customer, table, amount, payment, deleted at, by, reason}. */
    public List<Object[]> deletedBills() throws SQLException {
        List<Object[]> rows = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT * FROM deleted_bills ORDER BY deleted_at DESC, deleted_id DESC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(new Object[]{rs.getString("bill_number"), rs.getTimestamp("bill_date").toLocalDateTime(),
                        rs.getString("customer_name"), rs.getString("table_name"), rs.getBigDecimal("final_amount"),
                        rs.getString("payment"), rs.getTimestamp("deleted_at").toLocalDateTime(),
                        rs.getString("deleted_by"), rs.getString("reason")});
            }
        }
        return rows;
    }

    private static void update(Connection con, String sql, int id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private static int count(Statement st, String sql) throws SQLException {
        try (ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getInt(1);
        }
    }
}
