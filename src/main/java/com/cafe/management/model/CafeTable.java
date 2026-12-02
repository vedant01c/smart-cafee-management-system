package com.cafe.management.model;

import com.fasterxml.jackson.annotation.JsonIgnore;

public class CafeTable {
    private Long id;
    private Long tenantId;
    @JsonIgnore
    private Tenant tenant;
    private String tableNumber;
    private Integer seatingCapacity = 4;
    private String qrCodeToken;
    private String status = "VACANT";

    public CafeTable() {}

    public CafeTable(Tenant tenant, String tableNumber, Integer seatingCapacity, String qrCodeToken) {
        this.tenant = tenant;
        this.tenantId = tenant != null ? tenant.getId() : null;
        this.tableNumber = tableNumber;
        this.seatingCapacity = seatingCapacity;
        this.qrCodeToken = qrCodeToken;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }

    public Tenant getTenant() { return tenant; }
    public void setTenant(Tenant tenant) {
        this.tenant = tenant;
        if (tenant != null) this.tenantId = tenant.getId();
    }

    public String getTableNumber() { return tableNumber; }
    public void setTableNumber(String tableNumber) { this.tableNumber = tableNumber; }

    public Integer getSeatingCapacity() { return seatingCapacity; }
    public void setSeatingCapacity(Integer seatingCapacity) { this.seatingCapacity = seatingCapacity; }

    public String getQrCodeToken() { return qrCodeToken; }
    public void setQrCodeToken(String qrCodeToken) { this.qrCodeToken = qrCodeToken; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
