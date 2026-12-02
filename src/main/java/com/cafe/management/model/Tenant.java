package com.cafe.management.model;

import java.time.LocalDateTime;

public class Tenant {
    private Long id;
    private String slug;
    private String name;
    private String logoUrl;
    private String currency = "$";
    private Double taxRate = 5.0;
    private LocalDateTime createdAt = LocalDateTime.now();

    public Tenant() {}

    public Tenant(String slug, String name, String currency, Double taxRate) {
        this.slug = slug;
        this.name = name;
        this.currency = currency;
        this.taxRate = taxRate;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getLogoUrl() { return logoUrl; }
    public void setLogoUrl(String logoUrl) { this.logoUrl = logoUrl; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public Double getTaxRate() { return taxRate; }
    public void setTaxRate(Double taxRate) { this.taxRate = taxRate; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
