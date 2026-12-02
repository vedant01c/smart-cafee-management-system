package com.cafe.management.model;

import com.fasterxml.jackson.annotation.JsonIgnore;

public class BillSplit {
    private Long id;
    private Long orderId;
    @JsonIgnore
    private Order order;
    private String splitType;
    private Integer shareNumber;
    private Integer totalShares;
    private Double amountDue;
    private Double amountPaid = 0.0;
    private String paymentStatus = "PENDING";
    private String paymentMethod = "NONE";

    public BillSplit() {}

    public BillSplit(Order order, String splitType, Integer shareNumber, Integer totalShares, Double amountDue) {
        this.order = order;
        this.orderId = order != null ? order.getId() : null;
        this.splitType = splitType;
        this.shareNumber = shareNumber;
        this.totalShares = totalShares;
        this.amountDue = amountDue;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }

    public Order getOrder() { return order; }
    public void setOrder(Order order) {
        this.order = order;
        if (order != null) this.orderId = order.getId();
    }

    public String getSplitType() { return splitType; }
    public void setSplitType(String splitType) { this.splitType = splitType; }

    public Integer getShareNumber() { return shareNumber; }
    public void setShareNumber(Integer shareNumber) { this.shareNumber = shareNumber; }

    public Integer getTotalShares() { return totalShares; }
    public void setTotalShares(Integer totalShares) { this.totalShares = totalShares; }

    public Double getAmountDue() { return amountDue; }
    public void setAmountDue(Double amountDue) { this.amountDue = amountDue; }

    public Double getAmountPaid() { return amountPaid; }
    public void setAmountPaid(Double amountPaid) { this.amountPaid = amountPaid; }

    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
}
