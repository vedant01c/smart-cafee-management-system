package com.cafe.management.dao;

import com.cafe.management.db.DBConnection;
import com.cafe.management.model.MenuCategory;
import com.cafe.management.model.MenuItem;
import com.cafe.management.model.Tenant;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MenuItemDAO {

    public List<MenuItem> findByTenantOrderByIdAsc(Tenant tenant) throws SQLException {
        List<MenuItem> items = new ArrayList<>();
        String sql = "SELECT m.id, m.tenant_id, m.category_id, m.name, m.description, m.price, m.image_url, m.is_available, m.dietary_type, " +
                     "c.name AS cat_name, c.display_order AS cat_order " +
                     "FROM menu_items m LEFT JOIN menu_categories c ON m.category_id = c.id " +
                     "WHERE m.tenant_id = ? ORDER BY m.id ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, tenant.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(mapRow(rs, tenant));
                }
            }
        }
        return items;
    }

    public Optional<MenuItem> findById(long id) throws SQLException {
        String sql = "SELECT m.id, m.tenant_id, m.category_id, m.name, m.description, m.price, m.image_url, m.is_available, m.dietary_type, " +
                     "c.name AS cat_name, c.display_order AS cat_order " +
                     "FROM menu_items m LEFT JOIN menu_categories c ON m.category_id = c.id " +
                     "WHERE m.id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs, null));
                }
            }
        }
        return Optional.empty();
    }

    public MenuItem save(MenuItem item) throws SQLException {
        String sql = "INSERT INTO menu_items (tenant_id, category_id, name, description, price, image_url, is_available, dietary_type) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, item.getTenant().getId());
            if (item.getCategory() != null && item.getCategory().getId() != null) {
                ps.setLong(2, item.getCategory().getId());
            } else {
                ps.setNull(2, Types.BIGINT);
            }
            ps.setString(3, item.getName());
            ps.setString(4, item.getDescription());
            ps.setDouble(5, item.getPrice());
            ps.setString(6, item.getImageUrl());
            ps.setBoolean(7, item.getIsAvailable() != null ? item.getIsAvailable() : true);
            ps.setString(8, item.getDietaryType() != null ? item.getDietaryType() : "REGULAR");
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    item.setId(keys.getLong(1));
                }
            }
        }
        return item;
    }

    public boolean updateAvailability(long itemId, boolean available) throws SQLException {
        String sql = "UPDATE menu_items SET is_available = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, available);
            ps.setLong(2, itemId);
            return ps.executeUpdate() > 0;
        }
    }

    private MenuItem mapRow(ResultSet rs, Tenant tenant) throws SQLException {
        MenuItem mi = new MenuItem();
        mi.setId(rs.getLong("id"));
        if (tenant != null) {
            mi.setTenant(tenant);
        } else {
            mi.setTenantId(rs.getLong("tenant_id"));
        }
        long catId = rs.getLong("category_id");
        if (!rs.wasNull()) {
            MenuCategory cat = new MenuCategory();
            cat.setId(catId);
            cat.setName(rs.getString("cat_name"));
            cat.setDisplayOrder(rs.getInt("cat_order"));
            mi.setCategory(cat);
        }
        mi.setName(rs.getString("name"));
        mi.setDescription(rs.getString("description"));
        mi.setPrice(rs.getDouble("price"));
        mi.setImageUrl(rs.getString("image_url"));
        mi.setIsAvailable(rs.getBoolean("is_available"));
        mi.setDietaryType(rs.getString("dietary_type"));
        return mi;
    }
}
