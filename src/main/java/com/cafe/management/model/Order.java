package com.cafe.management.model;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class Order {
    private Long id;
    private Long tenantId;
    private Long tableId;
    private String tableNumber;
    @JsonIgnore
    private Tenant tenant;
    private CafeTable table;
    private String orderNumber;
    private Double subtotal = 0.0;
    private Double taxAmount = 0.0;
    private Double totalAmount = 0.0;
    private String status = "PENDING";
    private String paymentStatus = "UNPAID";
    private String paymentMethod = "NONE";
    private String customerNotes;
    private LocalDateTime createdAt = LocalDateTime.now();
    private List<OrderItem> items = new ArrayList<>();
    private List<BillSplit> splits = new ArrayList<>();

    public Order() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }

    public Long getTableId() { return tableId; }
    public void setTableId(Long tableId) { this.tableId = tableId; }

    public String getTableNumber() {
        if (tableNumber != null) return tableNumber;
        return table != null ? table.getTableNumber() : null;
    }
    public void setTableNumber(String tableNumber) { this.tableNumber = tableNumber; }

    public Tenant getTenant() { return tenant; }
    public void setTenant(Tenant tenant) {
        this.tenant = tenant;
        if (tenant != null) this.tenantId = tenant.getId();
    }

    public CafeTable getTable() { return table; }
    public void setTable(CafeTable table) {
        this.table = table;
        if (table != null) {
            this.tableId = table.getId();
            this.tableNumber = table.getTableNumber();
        }
    }

    public String getOrderNumber() { return orderNumber; }
    public void setOrderNumber(String orderNumber) { this.orderNumber = orderNumber; }

    public Double getSubtotal() { return subtotal; }
    public void setSubtotal(Double subtotal) { this.subtotal = subtotal; }

    public Double getTaxAmount() { return taxAmount; }
    public void setTaxAmount(Double taxAmount) { this.taxAmount = taxAmount; }

    public Double getTotalAmount() { return totalAmount; }
    public void setTotalAmount(Double totalAmount) { this.totalAmount = totalAmount; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }

    public String getCustomerNotes() { return customerNotes; }
    public void setCustomerNotes(String customerNotes) { this.customerNotes = customerNotes; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public String getFormattedCreatedAt() {
        if (createdAt == null) return "";
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("hh:mm a, MMM dd");
        return createdAt.format(formatter);
    }

    public List<OrderItem> getItems() { return items; }
    public void setItems(List<OrderItem> items) { this.items = items; }

    public List<BillSplit> getSplits() { return splits; }
    public void setSplits(List<BillSplit> splits) { this.splits = splits; }
}
