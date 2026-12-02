package com.cafe.management.dao;

import com.cafe.management.db.DBConnection;
import com.cafe.management.model.MenuCategory;
import com.cafe.management.model.Tenant;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MenuCategoryDAO {

    public List<MenuCategory> findByTenantOrderByDisplayOrderAsc(Tenant tenant) throws SQLException {
        List<MenuCategory> list = new ArrayList<>();
        String sql = "SELECT id, tenant_id, name, display_order FROM menu_categories WHERE tenant_id = ? ORDER BY display_order ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, tenant.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    MenuCategory cat = new MenuCategory();
                    cat.setId(rs.getLong("id"));
                    cat.setTenant(tenant);
                    cat.setName(rs.getString("name"));
                    cat.setDisplayOrder(rs.getInt("display_order"));
                    list.add(cat);
                }
            }
        }
        return list;
    }

    public Optional<MenuCategory> findById(long id) throws SQLException {
        String sql = "SELECT id, tenant_id, name, display_order FROM menu_categories WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    MenuCategory cat = new MenuCategory();
                    cat.setId(rs.getLong("id"));
                    cat.setTenantId(rs.getLong("tenant_id"));
                    cat.setName(rs.getString("name"));
                    cat.setDisplayOrder(rs.getInt("display_order"));
                    return Optional.of(cat);
                }
            }
        }
        return Optional.empty();
    }

    public MenuCategory save(MenuCategory category) throws SQLException {
        String sql = "INSERT INTO menu_categories (tenant_id, name, display_order) VALUES (?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, category.getTenant().getId());
            ps.setString(2, category.getName());
            ps.setInt(3, category.getDisplayOrder() != null ? category.getDisplayOrder() : 0);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    category.setId(keys.getLong(1));
                }
            }
        }
        return category;
    }
}
