package com.cafe.management.dao;

import com.cafe.management.db.DBConnection;
import com.cafe.management.model.Tenant;

import java.sql.*;
import java.util.Optional;

public class TenantDAO {

    public Optional<Tenant> findBySlug(String slug) throws SQLException {
        String sql = "SELECT id, slug, name, logo_url, currency, tax_rate, created_at FROM tenants WHERE slug = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, slug);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    public long count() throws SQLException {
        String sql = "SELECT COUNT(*) FROM tenants";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getLong(1);
            }
        }
        return 0L;
    }

    public Tenant save(Tenant tenant) throws SQLException {
        String sql = "INSERT INTO tenants (slug, name, logo_url, currency, tax_rate, created_at) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, tenant.getSlug());
            ps.setString(2, tenant.getName());
            ps.setString(3, tenant.getLogoUrl());
            ps.setString(4, tenant.getCurrency());
            ps.setDouble(5, tenant.getTaxRate() != null ? tenant.getTaxRate() : 5.0);
            Timestamp ts = Timestamp.valueOf(tenant.getCreatedAt() != null ? tenant.getCreatedAt() : java.time.LocalDateTime.now());
            ps.setTimestamp(6, ts);
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    tenant.setId(keys.getLong(1));
                }
            }
        }
        return tenant;
    }

    private Tenant mapRow(ResultSet rs) throws SQLException {
        Tenant t = new Tenant();
        t.setId(rs.getLong("id"));
        t.setSlug(rs.getString("slug"));
        t.setName(rs.getString("name"));
        t.setLogoUrl(rs.getString("logo_url"));
        t.setCurrency(rs.getString("currency"));
        t.setTaxRate(rs.getDouble("tax_rate"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) t.setCreatedAt(ts.toLocalDateTime());
        return t;
    }
}
