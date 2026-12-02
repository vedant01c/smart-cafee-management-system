package com.cafe.management.servlet;

import com.cafe.management.dao.*;
import com.cafe.management.db.DatabaseInitializer;
import com.cafe.management.model.*;
import com.cafe.management.service.*;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@WebServlet(name = "ApiServlet", urlPatterns = {"/api/*"})
public class ApiServlet extends HttpServlet {

    private final TenantDAO tenantDAO = new TenantDAO();
    private final CafeTableDAO tableDAO = new CafeTableDAO();
    private final MenuCategoryDAO categoryDAO = new MenuCategoryDAO();
    private final MenuItemDAO menuItemDAO = new MenuItemDAO();
    private final OrderDAO orderDAO = new OrderDAO();
    private final BillSplitDAO billSplitDAO = new BillSplitDAO();

    private final OrderService orderService = new OrderService();
    private final BillSplitService billSplitService = new BillSplitService();
    private final QRCodeService qrCodeService = new QRCodeService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json; charset=UTF-8");
        resp.setCharacterEncoding("UTF-8");

        String path = req.getPathInfo();
        if (path == null) path = "/";

        try {
            DatabaseInitializer.ensureInitialized();

            switch (path) {
                case "/hub":
                    handleHub(req, resp);
                    break;
                case "/menu":
                    handleMenu(req, resp);
                    break;
                case "/bill":
                    handleBill(req, resp);
                    break;
                case "/dashboard":
                    handleDashboard(req, resp);
                    break;
                case "/admin":
                    handleAdmin(req, resp);
                    break;
                default:
                    sendError(resp, HttpServletResponse.SC_NOT_FOUND, "Unknown API endpoint: " + path);
            }
        } catch (Exception e) {
            e.printStackTrace();
            sendError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, e.getMessage());
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json; charset=UTF-8");
        resp.setCharacterEncoding("UTF-8");

        String path = req.getPathInfo();
        if (path == null) path = "/";

        try {
            DatabaseInitializer.ensureInitialized();
            @SuppressWarnings("unchecked")
            Map<String, Object> payload = JsonUtil.mapper().readValue(req.getInputStream(), Map.class);

            switch (path) {
                case "/order/create":
                    handleCreateOrder(payload, resp);
                    break;
                case "/order/split/equal":
                    handleSplitEqual(payload, resp);
                    break;
                case "/order/settle":
                    handleSettleOrder(payload, resp);
                    break;
                case "/order/status":
                    handleUpdateStatus(payload, resp);
                    break;
                case "/menu/add":
                    handleAddMenuItem(payload, resp);
                    break;
                case "/menu/toggle":
                    handleToggleMenuItem(payload, resp);
                    break;
                case "/table/add":
                    handleAddTable(payload, resp);
                    break;
                case "/tenant/create":
                    handleCreateTenant(payload, resp);
                    break;
                default:
                    sendError(resp, HttpServletResponse.SC_NOT_FOUND, "Unknown API endpoint: " + path);
            }
        } catch (IllegalArgumentException e) {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        }
    }

    private void handleHub(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String slug = Optional.ofNullable(req.getParameter("slug")).filter(s -> !s.isEmpty()).orElse("cafe-central");
        Optional<Tenant> tenantOpt = tenantDAO.findBySlug(slug);
        if (!tenantOpt.isPresent()) {
            sendError(resp, HttpServletResponse.SC_NOT_FOUND, "Tenant not found: " + slug);
            return;
        }

        Tenant tenant = tenantOpt.get();
        List<CafeTable> tables = tableDAO.findByTenantOrderByTableNumberAsc(tenant);
        String baseUrl = NetworkUtils.resolveBaseUrl(req.getScheme(), req.getHeader("Host"), req.getServerPort(), req.getContextPath());

        Map<Long, String> tableQrMap = new LinkedHashMap<>();
        Map<Long, String> tableScanUrlMap = new LinkedHashMap<>();
        for (CafeTable tbl : tables) {
            String qrUrl = baseUrl + "/r/" + tenant.getSlug() + "/table?token=" + tbl.getQrCodeToken();
            tableScanUrlMap.put(tbl.getId(), qrUrl);
            tableQrMap.put(tbl.getId(), qrCodeService.generateQRCodeDataUrl(qrUrl, 200, 200));
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("tenant", tenant);
        result.put("tables", tables);
        result.put("tableQrMap", tableQrMap);
        result.put("tableScanUrlMap", tableScanUrlMap);
        result.put("baseUrl", baseUrl);
        result.put("contextPath", req.getContextPath());
        sendJson(resp, result);
    }

    private void handleMenu(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String token = req.getParameter("token");
        if (token == null || token.trim().isEmpty()) {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Missing table QR token.");
            return;
        }

        Optional<CafeTable> tableOpt = tableDAO.findByQrCodeToken(token);
        if (!tableOpt.isPresent()) {
            sendError(resp, HttpServletResponse.SC_NOT_FOUND, "Invalid or expired Table QR Code.");
            return;
        }

        CafeTable table = tableOpt.get();
        Tenant tenant = table.getTenant();
        List<MenuCategory> categories = categoryDAO.findByTenantOrderByDisplayOrderAsc(tenant);
        List<MenuItem> allItems = menuItemDAO.findByTenantOrderByIdAsc(tenant);

        Map<Long, List<MenuItem>> categorizedItems = new LinkedHashMap<>();
        for (MenuCategory cat : categories) {
            categorizedItems.put(cat.getId(), new ArrayList<>());
        }
        for (MenuItem item : allItems) {
            if (item.getCategoryId() != null && categorizedItems.containsKey(item.getCategoryId())) {
                categorizedItems.get(item.getCategoryId()).add(item);
            }
        }

        Optional<Order> activeOrderOpt = orderDAO.findFirstByTableAndStatusNotOrderByIdDesc(table, "COMPLETED");

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("tenant", tenant);
        result.put("table", table);
        result.put("categories", categories);
        result.put("categorizedItems", categorizedItems);
        result.put("activeOrder", activeOrderOpt.orElse(null));
        sendJson(resp, result);
    }

    private void handleBill(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String token = req.getParameter("token");
        if (token == null || token.trim().isEmpty()) {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Missing table QR token.");
            return;
        }

        Optional<CafeTable> tableOpt = tableDAO.findByQrCodeToken(token);
        if (!tableOpt.isPresent()) {
            sendError(resp, HttpServletResponse.SC_NOT_FOUND, "Invalid or expired Table QR Code.");
            return;
        }

        CafeTable table = tableOpt.get();
        Optional<Order> activeOrderOpt = orderDAO.findFirstByTableAndStatusNotOrderByIdDesc(table, "COMPLETED");

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("tenant", table.getTenant());
        result.put("table", table);
        if (!activeOrderOpt.isPresent()) {
            result.put("hasActiveOrder", false);
        } else {
            Order order = activeOrderOpt.get();
            List<BillSplit> splits = billSplitDAO.findByOrderId(order.getId());
            order.setSplits(splits);
            result.put("hasActiveOrder", true);
            result.put("order", order);
            result.put("splits", splits);
        }
        sendJson(resp, result);
    }

    private void handleDashboard(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String slug = Optional.ofNullable(req.getParameter("slug")).filter(s -> !s.isEmpty()).orElse("cafe-central");
        Optional<Tenant> tenantOpt = tenantDAO.findBySlug(slug);
        if (!tenantOpt.isPresent()) {
            sendError(resp, HttpServletResponse.SC_NOT_FOUND, "Tenant not found: " + slug);
            return;
        }

        Tenant tenant = tenantOpt.get();
        List<CafeTable> tables = tableDAO.findByTenantOrderByTableNumberAsc(tenant);
        List<Order> orders = orderDAO.findByTenantOrderByIdDesc(tenant);

        List<Map<String, Object>> tableStateList = new ArrayList<>();
        int occupiedCount = 0;
        int billRequestedCount = 0;
        double totalSalesToday = 0.0;
        double pendingSalesToday = 0.0;
        int paidOrdersCount = 0;

        for (CafeTable table : tables) {
            Map<String, Object> state = new LinkedHashMap<>();
            state.put("id", table.getId());
            state.put("tableNumber", table.getTableNumber());
            state.put("capacity", table.getSeatingCapacity());
            state.put("token", table.getQrCodeToken());
            state.put("status", table.getStatus());

            Optional<Order> activeOrd = orderDAO.findFirstByTableAndStatusNotOrderByIdDesc(table, "COMPLETED");
            if (activeOrd.isPresent()) {
                Order o = activeOrd.get();
                state.put("hasActiveOrder", true);
                state.put("orderId", o.getId());
                state.put("orderNumber", o.getOrderNumber());
                state.put("totalAmount", o.getTotalAmount());
                state.put("itemCount", o.getItems().size());
                state.put("orderStatus", o.getStatus());
                state.put("paymentStatus", o.getPaymentStatus());
                state.put("items", o.getItems());

                if ("OCCUPIED".equals(table.getStatus())) occupiedCount++;
                if ("BILL_REQUESTED".equals(table.getStatus())) billRequestedCount++;
            } else {
                state.put("hasActiveOrder", false);
            }
            tableStateList.add(state);
        }

        for (Order o : orders) {
            if ("COMPLETED".equals(o.getStatus()) || "PAID".equals(o.getPaymentStatus())) {
                totalSalesToday += o.getTotalAmount();
                paidOrdersCount++;
            } else {
                pendingSalesToday += o.getTotalAmount();
            }
        }

        double avgOrderValue = paidOrdersCount > 0
                ? BigDecimal.valueOf(totalSalesToday / paidOrdersCount).setScale(2, RoundingMode.HALF_UP).doubleValue()
                : 0.0;

        totalSalesToday = BigDecimal.valueOf(totalSalesToday).setScale(2, RoundingMode.HALF_UP).doubleValue();
        pendingSalesToday = BigDecimal.valueOf(pendingSalesToday).setScale(2, RoundingMode.HALF_UP).doubleValue();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("tenant", tenant);
        result.put("tables", tableStateList);
        result.put("orders", orders);
        result.put("totalTables", tables.size());
        result.put("occupiedCount", occupiedCount);
        result.put("billRequestedCount", billRequestedCount);
        result.put("totalSalesToday", totalSalesToday);
        result.put("pendingSalesToday", pendingSalesToday);
        result.put("paidOrdersCount", paidOrdersCount);
        result.put("avgOrderValue", avgOrderValue);
        sendJson(resp, result);
    }

    private void handleAdmin(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String slug = Optional.ofNullable(req.getParameter("slug")).filter(s -> !s.isEmpty()).orElse("cafe-central");
        Optional<Tenant> tenantOpt = tenantDAO.findBySlug(slug);
        if (!tenantOpt.isPresent()) {
            sendError(resp, HttpServletResponse.SC_NOT_FOUND, "Tenant not found: " + slug);
            return;
        }

        Tenant tenant = tenantOpt.get();
        List<CafeTable> tables = tableDAO.findByTenantOrderByTableNumberAsc(tenant);
        List<MenuCategory> categories = categoryDAO.findByTenantOrderByDisplayOrderAsc(tenant);
        List<MenuItem> items = menuItemDAO.findByTenantOrderByIdAsc(tenant);

        String baseUrl = NetworkUtils.resolveBaseUrl(req.getScheme(), req.getHeader("Host"), req.getServerPort(), req.getContextPath());
        Map<Long, String> tableQrMap = new LinkedHashMap<>();
        Map<Long, String> tableScanUrlMap = new LinkedHashMap<>();

        for (CafeTable tbl : tables) {
            String qrUrl = baseUrl + "/r/" + slug + "/table?token=" + tbl.getQrCodeToken();
            tableScanUrlMap.put(tbl.getId(), qrUrl);
            tableQrMap.put(tbl.getId(), qrCodeService.generateQRCodeDataUrl(qrUrl, 250, 250));
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("tenant", tenant);
        result.put("tables", tables);
        result.put("categories", categories);
        result.put("items", items);
        result.put("tableQrMap", tableQrMap);
        result.put("tableScanUrlMap", tableScanUrlMap);
        result.put("baseUrl", baseUrl);
        sendJson(resp, result);
    }

    @SuppressWarnings("unchecked")
    private void handleCreateOrder(Map<String, Object> payload, HttpServletResponse resp) throws Exception {
        String token = (String) payload.get("token");
        List<Map<String, Object>> items = (List<Map<String, Object>>) payload.get("items");
        String notes = payload.get("notes") != null ? payload.get("notes").toString() : "";

        Optional<CafeTable> tableOpt = tableDAO.findByQrCodeToken(token);
        if (!tableOpt.isPresent()) {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Invalid table token");
            return;
        }

        CafeTable table = tableOpt.get();
        Tenant tenant = table.getTenant();
        Order order = orderService.createOrder(tenant, table, items, notes);

        Map<String, Object> respMap = new LinkedHashMap<>();
        respMap.put("success", true);
        respMap.put("orderId", order.getId());
        respMap.put("orderNumber", order.getOrderNumber());
        respMap.put("totalAmount", order.getTotalAmount());
        sendJson(resp, respMap);
    }

    private void handleSplitEqual(Map<String, Object> payload, HttpServletResponse resp) throws Exception {
        long orderId = Long.parseLong(payload.get("orderId").toString());
        int numShares = Integer.parseInt(payload.get("numShares").toString());

        Optional<Order> orderOpt = orderDAO.findById(orderId);
        if (!orderOpt.isPresent()) {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Order not found");
            return;
        }

        List<BillSplit> splits = billSplitService.createEqualSplit(orderOpt.get(), numShares);
        sendJson(resp, splits);
    }

    private void handleSettleOrder(Map<String, Object> payload, HttpServletResponse resp) throws Exception {
        long orderId = Long.parseLong(payload.get("orderId").toString());
        String method = payload.get("paymentMethod") != null ? payload.get("paymentMethod").toString() : "CASH";
        orderService.markPaymentSettled(orderId, method);
        sendJson(resp, Collections.singletonMap("success", true));
    }

    private void handleUpdateStatus(Map<String, Object> payload, HttpServletResponse resp) throws Exception {
        long orderId = Long.parseLong(payload.get("orderId").toString());
        String status = payload.get("status").toString();
        orderService.updateOrderStatus(orderId, status);
        sendJson(resp, Collections.singletonMap("success", true));
    }

    private void handleAddMenuItem(Map<String, Object> payload, HttpServletResponse resp) throws Exception {
        String tenantSlug = payload.get("tenantSlug").toString();
        long categoryId = Long.parseLong(payload.get("categoryId").toString());
        String name = payload.get("name").toString();
        String description = payload.get("description") != null ? payload.get("description").toString() : "";
        double price = Double.parseDouble(payload.get("price").toString());
        String dietaryType = payload.get("dietaryType") != null ? payload.get("dietaryType").toString() : "REGULAR";
        String imageUrl = (payload.get("imageUrl") != null && !payload.get("imageUrl").toString().trim().isEmpty())
                ? payload.get("imageUrl").toString()
                : "https://images.unsplash.com/photo-1546069901-ba9599a7e63c?w=500";

        Optional<Tenant> tenantOpt = tenantDAO.findBySlug(tenantSlug);
        if (!tenantOpt.isPresent()) {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Tenant not found");
            return;
        }

        MenuCategory category = categoryDAO.findById(categoryId).orElse(null);
        MenuItem item = new MenuItem(tenantOpt.get(), category, name, description, price, dietaryType, imageUrl);
        MenuItem saved = menuItemDAO.save(item);
        sendJson(resp, saved);
    }

    private void handleToggleMenuItem(Map<String, Object> payload, HttpServletResponse resp) throws Exception {
        long itemId = Long.parseLong(payload.get("itemId").toString());
        boolean available = Boolean.parseBoolean(payload.get("available").toString());

        if (menuItemDAO.updateAvailability(itemId, available)) {
            sendJson(resp, Collections.singletonMap("success", true));
        } else {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Item not found");
        }
    }

    private void handleAddTable(Map<String, Object> payload, HttpServletResponse resp) throws Exception {
        String tenantSlug = payload.get("tenantSlug").toString();
        String tableNumber = payload.get("tableNumber").toString();
        int seatingCapacity = payload.get("capacity") != null ? Integer.parseInt(payload.get("capacity").toString()) : 4;

        Optional<Tenant> tenantOpt = tenantDAO.findBySlug(tenantSlug);
        if (!tenantOpt.isPresent()) {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Tenant not found");
            return;
        }

        Tenant tenant = tenantOpt.get();
        String token = tenantSlug + "-" + tableNumber.replace(" ", "").toLowerCase();
        CafeTable table = new CafeTable(tenant, tableNumber, seatingCapacity, token);
        CafeTable saved = tableDAO.save(table);
        sendJson(resp, saved);
    }

    private void handleCreateTenant(Map<String, Object> payload, HttpServletResponse resp) throws Exception {
        String name = payload.get("name").toString();
        String slug = payload.get("slug").toString();
        String currency = payload.get("currency") != null ? payload.get("currency").toString() : "$";
        double taxRate = payload.get("taxRate") != null ? Double.parseDouble(payload.get("taxRate").toString()) : 5.0;

        if (tenantDAO.findBySlug(slug).isPresent()) {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Slug already exists");
            return;
        }

        Tenant tenant = new Tenant(slug, name, currency, taxRate);
        Tenant saved = tenantDAO.save(tenant);
        sendJson(resp, saved);
    }

    private void sendJson(HttpServletResponse resp, Object data) throws IOException {
        resp.setStatus(HttpServletResponse.SC_OK);
        resp.getWriter().write(JsonUtil.toJson(data));
    }

    private void sendError(HttpServletResponse resp, int status, String message) throws IOException {
        resp.setStatus(status);
        resp.getWriter().write(JsonUtil.toJson(Collections.singletonMap("error", message != null ? message : "Unknown error")));
    }
}
