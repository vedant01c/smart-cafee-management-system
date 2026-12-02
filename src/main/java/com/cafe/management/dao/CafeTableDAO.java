package com.cafe.management.dao;

import com.cafe.management.db.DBConnection;
import com.cafe.management.model.CafeTable;
import com.cafe.management.model.Tenant;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CafeTableDAO {

    public List<CafeTable> findByTenantOrderByTableNumberAsc(Tenant tenant) throws SQLException {
        List<CafeTable> tables = new ArrayList<>();
        String sql = "SELECT id, tenant_id, table_number, seating_capacity, qr_code_token, status " +
                     "FROM cafe_tables WHERE tenant_id = ? ORDER BY table_number ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, tenant.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    tables.add(mapRow(rs, tenant));
                }
            }
        }
        return tables;
    }

    public Optional<CafeTable> findByQrCodeToken(String token) throws SQLException {
        String sql = "SELECT t.id, t.tenant_id, t.table_number, t.seating_capacity, t.qr_code_token, t.status, " +
                     "ten.slug AS t_slug, ten.name AS t_name, ten.logo_url AS t_logo, ten.currency AS t_currency, ten.tax_rate AS t_tax " +
                     "FROM cafe_tables t INNER JOIN tenants ten ON t.tenant_id = ten.id " +
                     "WHERE t.qr_code_token = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, token);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Tenant tenant = new Tenant();
                    tenant.setId(rs.getLong("tenant_id"));
                    tenant.setSlug(rs.getString("t_slug"));
                    tenant.setName(rs.getString("t_name"));
                    tenant.setLogoUrl(rs.getString("t_logo"));
                    tenant.setCurrency(rs.getString("t_currency"));
                    tenant.setTaxRate(rs.getDouble("t_tax"));
                    return Optional.of(mapRow(rs, tenant));
                }
            }
        }
        return Optional.empty();
    }

    public CafeTable save(CafeTable table) throws SQLException {
        String sql = "INSERT INTO cafe_tables (tenant_id, table_number, seating_capacity, qr_code_token, status) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, table.getTenant().getId());
            ps.setString(2, table.getTableNumber());
            ps.setInt(3, table.getSeatingCapacity() != null ? table.getSeatingCapacity() : 4);
            ps.setString(4, table.getQrCodeToken());
            ps.setString(5, table.getStatus() != null ? table.getStatus() : "VACANT");
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    table.setId(keys.getLong(1));
                }
            }
        }
        return table;
    }

    public void updateStatus(Connection conn, long tableId, String status) throws SQLException {
        String sql = "UPDATE cafe_tables SET status = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setLong(2, tableId);
            ps.executeUpdate();
        }
    }

    private CafeTable mapRow(ResultSet rs, Tenant tenant) throws SQLException {
        CafeTable table = new CafeTable();
        table.setId(rs.getLong("id"));
        table.setTenant(tenant);
        table.setTableNumber(rs.getString("table_number"));
        table.setSeatingCapacity(rs.getInt("seating_capacity"));
        table.setQrCodeToken(rs.getString("qr_code_token"));
        table.setStatus(rs.getString("status"));
        return table;
    }
}
