package com.cafe.management.service;

import com.cafe.management.dao.BillSplitDAO;
import com.cafe.management.dao.CafeTableDAO;
import com.cafe.management.dao.MenuItemDAO;
import com.cafe.management.dao.OrderDAO;
import com.cafe.management.db.DBConnection;
import com.cafe.management.model.*;
import com.cafe.management.websocket.ManagerWebSocketEndpoint;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.*;

public class OrderService {

    private final OrderDAO orderDAO = new OrderDAO();
    private final CafeTableDAO tableDAO = new CafeTableDAO();
    private final MenuItemDAO menuItemDAO = new MenuItemDAO();
    private final BillSplitDAO billSplitDAO = new BillSplitDAO();

    public Order createOrder(Tenant tenant, CafeTable table, List<Map<String, Object>> itemRequests, String notes) throws SQLException {
        Order order = new Order();
        order.setTenant(tenant);
        order.setTable(table);
        order.setOrderNumber("ORD-" + (1000 + new Random().nextInt(9000)));
        order.setCustomerNotes(notes);

        double subtotal = 0.0;
        List<OrderItem> orderItems = new ArrayList<>();

        for (Map<String, Object> req : itemRequests) {
            long menuItemId = Long.parseLong(req.get("menuItemId").toString());
            int quantity = Integer.parseInt(req.get("quantity").toString());
            String instructions = req.get("instructions") != null ? req.get("instructions").toString() : "";

            Optional<MenuItem> miOpt = menuItemDAO.findById(menuItemId);
            if (miOpt.isPresent() && Boolean.TRUE.equals(miOpt.get().getIsAvailable()) && quantity > 0) {
                MenuItem mi = miOpt.get();
                double total = BigDecimal.valueOf(mi.getPrice() * quantity)
                        .setScale(2, RoundingMode.HALF_UP).doubleValue();
                subtotal += total;

                OrderItem orderItem = new OrderItem(order, mi, mi.getName(), mi.getPrice(), quantity, total, instructions);
                orderItems.add(orderItem);
            }
        }

        if (orderItems.isEmpty()) {
            throw new IllegalArgumentException("No valid available items selected.");
        }

        double taxRate = (tenant.getTaxRate() != null) ? tenant.getTaxRate() : 5.0;
        double taxAmount = BigDecimal.valueOf(subtotal * (taxRate / 100.0))
                .setScale(2, RoundingMode.HALF_UP).doubleValue();
        double totalAmount = BigDecimal.valueOf(subtotal + taxAmount)
                .setScale(2, RoundingMode.HALF_UP).doubleValue();

        order.setSubtotal(BigDecimal.valueOf(subtotal).setScale(2, RoundingMode.HALF_UP).doubleValue());
        order.setTaxAmount(taxAmount);
        order.setTotalAmount(totalAmount);
        order.setItems(orderItems);

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Order savedOrder = orderDAO.createOrderWithItems(conn, order);
                tableDAO.updateStatus(conn, table.getId(), "OCCUPIED");
                table.setStatus("OCCUPIED");
                conn.commit();
                notifyManagerWebSocket(tenant.getSlug(), "ORDER_UPDATED", savedOrder);
                return savedOrder;
            } catch (Exception e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public void markPaymentSettled(long orderId, String paymentMethod) throws SQLException {
        Optional<Order> orderOpt = orderDAO.findById(orderId);
        if (!orderOpt.isPresent()) {
            throw new IllegalArgumentException("Order not found");
        }
        Order order = orderOpt.get();
        String method = (paymentMethod != null && !paymentMethod.trim().isEmpty()) ? paymentMethod : "CASH";

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                orderDAO.updateOrderStatusAndPayment(conn, orderId, "COMPLETED", "PAID", method);
                billSplitDAO.markSplitsPaidByOrder(conn, orderId, method);
                tableDAO.updateStatus(conn, order.getTable().getId(), "VACANT");
                conn.commit();

                order.setPaymentStatus("PAID");
                order.setPaymentMethod(method);
                order.setStatus("COMPLETED");
                notifyManagerWebSocket(order.getTenant().getSlug(), "PAYMENT_SETTLED", order);
            } catch (Exception e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public void updateOrderStatus(long orderId, String newStatus) throws SQLException {
        Optional<Order> orderOpt = orderDAO.findById(orderId);
        if (!orderOpt.isPresent()) {
            throw new IllegalArgumentException("Order not found");
        }
        Order order = orderOpt.get();

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                orderDAO.updateOrderStatus(conn, orderId, newStatus);
                if ("BILL_REQUESTED".equals(newStatus)) {
                    tableDAO.updateStatus(conn, order.getTable().getId(), "BILL_REQUESTED");
                } else if ("COMPLETED".equals(newStatus)) {
                    tableDAO.updateStatus(conn, order.getTable().getId(), "VACANT");
                }
                conn.commit();

                order.setStatus(newStatus);
                notifyManagerWebSocket(order.getTenant().getSlug(), "ORDER_STATUS_CHANGED", order);
            } catch (Exception e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public static void notifyManagerWebSocket(String tenantSlug, String eventType, Order order) {
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("type", eventType);
            payload.put("orderId", order.getId());
            payload.put("tableNumber", order.getTableNumber());
            payload.put("totalAmount", order.getTotalAmount());
            payload.put("status", order.getStatus());
            payload.put("paymentStatus", order.getPaymentStatus());
            ManagerWebSocketEndpoint.broadcast(tenantSlug, JsonUtil.toJson(payload));
        } catch (Exception ignored) {}
    }
}
