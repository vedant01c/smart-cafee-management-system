package com.cafe.management.dao;

import com.cafe.management.db.DBConnection;
import com.cafe.management.model.BillSplit;
import com.cafe.management.model.Order;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class BillSplitDAO {

    public void deleteByOrder(Connection conn, long orderId) throws SQLException {
        String sql = "DELETE FROM bill_splits WHERE order_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, orderId);
            ps.executeUpdate();
        }
    }

    public BillSplit save(Connection conn, BillSplit split) throws SQLException {
        String sql = "INSERT INTO bill_splits (order_id, split_type, share_number, total_shares, amount_due, amount_paid, payment_status, payment_method) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, split.getOrder().getId());
            ps.setString(2, split.getSplitType());
            ps.setInt(3, split.getShareNumber());
            ps.setInt(4, split.getTotalShares());
            ps.setDouble(5, split.getAmountDue());
            ps.setDouble(6, split.getAmountPaid());
            ps.setString(7, split.getPaymentStatus());
            ps.setString(8, split.getPaymentMethod());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    split.setId(keys.getLong(1));
                }
            }
        }
        return split;
    }

    public void markSplitsPaidByOrder(Connection conn, long orderId, String paymentMethod) throws SQLException {
        String sql = "UPDATE bill_splits SET payment_status = 'PAID', payment_method = ?, amount_paid = amount_due WHERE order_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, paymentMethod);
            ps.setLong(2, orderId);
            ps.executeUpdate();
        }
    }

    public List<BillSplit> findByOrderId(long orderId) throws SQLException {
        List<BillSplit> splits = new ArrayList<>();
        String sql = "SELECT * FROM bill_splits WHERE order_id = ? ORDER BY share_number ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BillSplit s = new BillSplit();
                    s.setId(rs.getLong("id"));
                    s.setOrderId(rs.getLong("order_id"));
                    s.setSplitType(rs.getString("split_type"));
                    s.setShareNumber(rs.getInt("share_number"));
                    s.setTotalShares(rs.getInt("total_shares"));
                    s.setAmountDue(rs.getDouble("amount_due"));
                    s.setAmountPaid(rs.getDouble("amount_paid"));
                    s.setPaymentStatus(rs.getString("payment_status"));
                    s.setPaymentMethod(rs.getString("payment_method"));
                    splits.add(s);
                }
            }
        }
        return splits;
    }
}
