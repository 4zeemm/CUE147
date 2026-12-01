package dao;

import database.DBConnection;
import model.MembershipPlan;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** The three membership plans (Silver, Gold, Platinum). The owner changes name, price, months and discount. */
public class MembershipPlanDAO {

    public List<MembershipPlan> findAll() throws SQLException {
        List<MembershipPlan> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT * FROM membership_plans ORDER BY sort_order");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new MembershipPlan(rs.getInt("plan_id"), rs.getString("name"), rs.getInt("duration_months"),
                        rs.getBigDecimal("price"), rs.getBigDecimal("discount_percent")));
            }
        }
        return list;
    }

    /** Error 1062 (duplicate) means another plan already has this name. */
    public void update(int planId, String name, int months, BigDecimal price, BigDecimal discountPercent) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "UPDATE membership_plans SET name = ?, duration_months = ?, price = ?, discount_percent = ? WHERE plan_id = ?")) {
            ps.setString(1, name);
            ps.setInt(2, months);
            ps.setBigDecimal(3, price);
            ps.setBigDecimal(4, discountPercent);
            ps.setInt(5, planId);
            ps.executeUpdate();
        }
    }
}
