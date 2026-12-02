package com.cafe.management.model;

import com.fasterxml.jackson.annotation.JsonIgnore;

public class OrderItem {
    private Long id;
    private Long orderId;
    private Long menuItemId;
    @JsonIgnore
    private Order order;
    @JsonIgnore
    private MenuItem menuItem;
    private String itemName;
    private Double unitPrice;
    private Integer quantity;
    private Double totalPrice;
    private String specialInstructions;

    public OrderItem() {}

    public OrderItem(Order order, MenuItem menuItem, String itemName, Double unitPrice, Integer quantity, Double totalPrice, String specialInstructions) {
        this.order = order;
        this.orderId = order != null ? order.getId() : null;
        this.menuItem = menuItem;
        this.menuItemId = menuItem != null ? menuItem.getId() : null;
        this.itemName = itemName;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
        this.totalPrice = totalPrice;
        this.specialInstructions = specialInstructions;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }

    public Long getMenuItemId() { return menuItemId; }
    public void setMenuItemId(Long menuItemId) { this.menuItemId = menuItemId; }

    public Order getOrder() { return order; }
    public void setOrder(Order order) {
        this.order = order;
        if (order != null) this.orderId = order.getId();
    }

    public MenuItem getMenuItem() { return menuItem; }
    public void setMenuItem(MenuItem menuItem) {
        this.menuItem = menuItem;
        if (menuItem != null) this.menuItemId = menuItem.getId();
    }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public Double getUnitPrice() { return unitPrice; }
    public void setUnitPrice(Double unitPrice) { this.unitPrice = unitPrice; }

    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }

    public Double getTotalPrice() { return totalPrice; }
    public void setTotalPrice(Double totalPrice) { this.totalPrice = totalPrice; }

    public String getSpecialInstructions() { return specialInstructions; }
    public void setSpecialInstructions(String specialInstructions) { this.specialInstructions = specialInstructions; }
}
