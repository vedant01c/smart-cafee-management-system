package com.cafe.management.model;

import com.fasterxml.jackson.annotation.JsonIgnore;

public class MenuItem {
    private Long id;
    private Long tenantId;
    private Long categoryId;
    private String categoryName;
    @JsonIgnore
    private Tenant tenant;
    private MenuCategory category;
    private String name;
    private String description;
    private Double price;
    private String imageUrl;
    private Boolean isAvailable = true;
    private String dietaryType = "REGULAR";

    public MenuItem() {}

    public MenuItem(Tenant tenant, MenuCategory category, String name, String description, Double price, String dietaryType, String imageUrl) {
        this.tenant = tenant;
        this.tenantId = tenant != null ? tenant.getId() : null;
        this.category = category;
        this.categoryId = category != null ? category.getId() : null;
        this.categoryName = category != null ? category.getName() : null;
        this.name = name;
        this.description = description;
        this.price = price;
        this.dietaryType = dietaryType;
        this.imageUrl = imageUrl;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }

    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }

    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }

    public Tenant getTenant() { return tenant; }
    public void setTenant(Tenant tenant) {
        this.tenant = tenant;
        if (tenant != null) this.tenantId = tenant.getId();
    }

    public MenuCategory getCategory() { return category; }
    public void setCategory(MenuCategory category) {
        this.category = category;
        if (category != null) {
            this.categoryId = category.getId();
            this.categoryName = category.getName();
        }
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Double getPrice() { return price; }
    public void setPrice(Double price) { this.price = price; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public Boolean getIsAvailable() { return isAvailable; }
    public void setIsAvailable(Boolean isAvailable) { this.isAvailable = isAvailable; }

    public String getDietaryType() { return dietaryType; }
    public void setDietaryType(String dietaryType) { this.dietaryType = dietaryType; }
}
