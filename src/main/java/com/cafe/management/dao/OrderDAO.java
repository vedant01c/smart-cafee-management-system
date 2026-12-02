package com.cafe.management.dao;

import com.cafe.management.db.DBConnection;
import com.cafe.management.model.*;

import java.sql.*;
import java.util.*;

public class OrderDAO {

    public Optional<Order> findById(long id) throws SQLException {
        String sql = "SELECT o.*, t.table_number, t.qr_code_token, t.seating_capacity, t.status AS tbl_status, " +
                     "ten.slug AS ten_slug, ten.name AS ten_name, ten.currency AS ten_currency, ten.tax_rate AS ten_tax " +
                     "FROM orders o " +
                     "INNER JOIN cafe_tables t ON o.table_id = t.id " +
                     "INNER JOIN tenants ten ON o.tenant_id = ten.id " +
                     "WHERE o.id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Order order = mapOrderRow(rs);
                    order.setItems(findItemsByOrderId(conn, order.getId()));
                    return Optional.of(order);
                }
            }
        }
        return Optional.empty();
    }

    public Optional<Order> findFirstByTableAndStatusNotOrderByIdDesc(CafeTable table, String excludedStatus) throws SQLException {
        String sql = "SELECT o.* FROM orders o WHERE o.table_id = ? AND o.status <> ? ORDER BY o.id DESC LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, table.getId());
            ps.setString(2, excludedStatus);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Order order = mapOrderBasic(rs, table.getTenant(), table);
                    order.setItems(findItemsByOrderId(conn, order.getId()));
                    return Optional.of(order);
                }
            }
        }
        return Optional.empty();
    }

    public List<Order> findByTenantOrderByIdDesc(Tenant tenant) throws SQLException {
        List<Order> orders = new ArrayList<>();
        String sql = "SELECT o.*, t.table_number, t.qr_code_token, t.seating_capacity, t.status AS tbl_status " +
                     "FROM orders o INNER JOIN cafe_tables t ON o.table_id = t.id " +
                     "WHERE o.tenant_id = ? ORDER BY o.id DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, tenant.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    CafeTable table = new CafeTable();
                    table.setId(rs.getLong("table_id"));
                    table.setTenant(tenant);
                    table.setTableNumber(rs.getString("table_number"));
                    table.setQrCodeToken(rs.getString("qr_code_token"));
                    table.setSeatingCapacity(rs.getInt("seating_capacity"));
                    table.setStatus(rs.getString("tbl_status"));

                    Order order = mapOrderBasic(rs, tenant, table);
                    orders.add(order);
                }
            }
            if (!orders.isEmpty()) {
                Map<Long, List<OrderItem>> itemsMap = findItemsForOrders(conn, tenant.getId());
                for (Order o : orders) {
                    o.setItems(itemsMap.getOrDefault(o.getId(), new ArrayList<>()));
                }
            }
        }
        return orders;
    }

    public Order createOrderWithItems(Connection conn, Order order) throws SQLException {
        String orderSql = "INSERT INTO orders (tenant_id, table_id, order_number, subtotal, tax_amount, total_amount, status, payment_status, payment_method, customer_notes, created_at) " +
                          "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(orderSql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, order.getTenant().getId());
            ps.setLong(2, order.getTable().getId());
            ps.setString(3, order.getOrderNumber());
            ps.setDouble(4, order.getSubtotal());
            ps.setDouble(5, order.getTaxAmount());
            ps.setDouble(6, order.getTotalAmount());
            ps.setString(7, order.getStatus());
            ps.setString(8, order.getPaymentStatus());
            ps.setString(9, order.getPaymentMethod());
            ps.setString(10, order.getCustomerNotes());
            ps.setTimestamp(11, Timestamp.valueOf(order.getCreatedAt()));
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    order.setId(keys.getLong(1));
                }
            }
        }

        String itemSql = "INSERT INTO order_items (order_id, menu_item_id, item_name, unit_price, quantity, total_price, special_instructions) " +
                         "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(itemSql, Statement.RETURN_GENERATED_KEYS)) {
            for (OrderItem item : order.getItems()) {
                item.setOrder(order);
                ps.setLong(1, order.getId());
                ps.setLong(2, item.getMenuItem().getId());
                ps.setString(3, item.getItemName());
                ps.setDouble(4, item.getUnitPrice());
                ps.setInt(5, item.getQuantity());
                ps.setDouble(6, item.getTotalPrice());
                ps.setString(7, item.getSpecialInstructions());
                ps.addBatch();
            }
            ps.executeBatch();
        }
        return order;
    }

    public void updateOrderStatusAndPayment(Connection conn, long orderId, String status, String paymentStatus, String paymentMethod) throws SQLException {
        String sql = "UPDATE orders SET status = ?, payment_status = ?, payment_method = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setString(2, paymentStatus);
            ps.setString(3, paymentMethod);
            ps.setLong(4, orderId);
            ps.executeUpdate();
        }
    }

    public void updateOrderStatus(Connection conn, long orderId, String status) throws SQLException {
        String sql = "UPDATE orders SET status = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setLong(2, orderId);
            ps.executeUpdate();
        }
    }

    private List<OrderItem> findItemsByOrderId(Connection conn, long orderId) throws SQLException {
        List<OrderItem> items = new ArrayList<>();
        String sql = "SELECT id, order_id, menu_item_id, item_name, unit_price, quantity, total_price, special_instructions " +
                     "FROM order_items WHERE order_id = ? ORDER BY id ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(mapItemRow(rs));
                }
            }
        }
        return items;
    }

    private Map<Long, List<OrderItem>> findItemsForOrders(Connection conn, long tenantId) throws SQLException {
        Map<Long, List<OrderItem>> map = new HashMap<>();
        String sql = "SELECT oi.* FROM order_items oi INNER JOIN orders o ON oi.order_id = o.id " +
                     "WHERE o.tenant_id = ? ORDER BY oi.id ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, tenantId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    OrderItem item = mapItemRow(rs);
                    map.computeIfAbsent(item.getOrderId(), k -> new ArrayList<>()).add(item);
                }
            }
        }
        return map;
    }

    private OrderItem mapItemRow(ResultSet rs) throws SQLException {
        OrderItem item = new OrderItem();
        item.setId(rs.getLong("id"));
        item.setOrderId(rs.getLong("order_id"));
        item.setMenuItemId(rs.getLong("menu_item_id"));
        item.setItemName(rs.getString("item_name"));
        item.setUnitPrice(rs.getDouble("unit_price"));
        item.setQuantity(rs.getInt("quantity"));
        item.setTotalPrice(rs.getDouble("total_price"));
        item.setSpecialInstructions(rs.getString("special_instructions"));
        return item;
    }

    private Order mapOrderRow(ResultSet rs) throws SQLException {
        Tenant tenant = new Tenant();
        tenant.setId(rs.getLong("tenant_id"));
        tenant.setSlug(rs.getString("ten_slug"));
        tenant.setName(rs.getString("ten_name"));
        tenant.setCurrency(rs.getString("ten_currency"));
        tenant.setTaxRate(rs.getDouble("ten_tax"));

        CafeTable table = new CafeTable();
        table.setId(rs.getLong("table_id"));
        table.setTenant(tenant);
        table.setTableNumber(rs.getString("table_number"));
        table.setQrCodeToken(rs.getString("qr_code_token"));
        table.setSeatingCapacity(rs.getInt("seating_capacity"));
        table.setStatus(rs.getString("tbl_status"));

        return mapOrderBasic(rs, tenant, table);
    }

    private Order mapOrderBasic(ResultSet rs, Tenant tenant, CafeTable table) throws SQLException {
        Order order = new Order();
        order.setId(rs.getLong("id"));
        order.setTenant(tenant);
        order.setTable(table);
        order.setOrderNumber(rs.getString("order_number"));
        order.setSubtotal(rs.getDouble("subtotal"));
        order.setTaxAmount(rs.getDouble("tax_amount"));
        order.setTotalAmount(rs.getDouble("total_amount"));
        order.setStatus(rs.getString("status"));
        order.setPaymentStatus(rs.getString("payment_status"));
        order.setPaymentMethod(rs.getString("payment_method"));
        order.setCustomerNotes(rs.getString("customer_notes"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) order.setCreatedAt(ts.toLocalDateTime());
        return order;
    }
}
