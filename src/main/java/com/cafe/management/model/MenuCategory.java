package com.cafe.management.model;

import com.fasterxml.jackson.annotation.JsonIgnore;

public class MenuCategory {
    private Long id;
    private Long tenantId;
    @JsonIgnore
    private Tenant tenant;
    private String name;
    private Integer displayOrder = 0;

    public MenuCategory() {}

    public MenuCategory(Tenant tenant, String name, Integer displayOrder) {
        this.tenant = tenant;
        this.tenantId = tenant != null ? tenant.getId() : null;
        this.name = name;
        this.displayOrder = displayOrder;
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

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Integer getDisplayOrder() { return displayOrder; }
    public void setDisplayOrder(Integer displayOrder) { this.displayOrder = displayOrder; }
}
