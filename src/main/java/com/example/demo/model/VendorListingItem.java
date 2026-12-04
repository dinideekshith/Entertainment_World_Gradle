package com.example.demo.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "vendor_listing_items", indexes = {
        @Index(name = "idx_vli_user", columnList = "user_account_id"),
        @Index(name = "idx_vli_cat", columnList = "vendor_category_id"),
        @Index(name = "idx_vli_key", columnList = "category_key")
})
public class VendorListingItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "vendor_category_id", nullable = false)
    private VendorCategory vendorCategory;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_account_id", nullable = false)
    private UserAccount userAccount;

    @Column(name = "category_key", nullable = false, length = 50)
    private String categoryKey;

    @Column(length = 50)
    private String vendorCategoryCode;

    @Column(nullable = false, length = 180)
    private String title;

    @Column(length = 100)
    private String subType;

    @Column(length = 2000)
    private String description;

    @Column(length = 100)
    private String city;

    @Column(precision = 12, scale = 2)
    private BigDecimal price = BigDecimal.ZERO;

    @Column(length = 40)
    private String pricingUnit = "per event";

    private Integer capacityOrQty = 1;
    private Integer minQty = 1;
    private Integer maxQty = 1000;

    @Column(columnDefinition = "TEXT")
    private String specsJson;

    @Column(columnDefinition = "TEXT")
    private String mediaUrlsJson;

    @Column(nullable = false)
    private boolean available = true;

    @Column(nullable = false)
    private boolean active = true;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public VendorCategory getVendorCategory() { return vendorCategory; }
    public void setVendorCategory(VendorCategory vendorCategory) { this.vendorCategory = vendorCategory; }
    public UserAccount getUserAccount() { return userAccount; }
    public void setUserAccount(UserAccount userAccount) { this.userAccount = userAccount; }
    public String getCategoryKey() { return categoryKey; }
    public void setCategoryKey(String categoryKey) { this.categoryKey = categoryKey; }
    public String getVendorCategoryCode() { return vendorCategoryCode; }
    public void setVendorCategoryCode(String vendorCategoryCode) { this.vendorCategoryCode = vendorCategoryCode; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSubType() { return subType; }
    public void setSubType(String subType) { this.subType = subType; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public String getPricingUnit() { return pricingUnit; }
    public void setPricingUnit(String pricingUnit) { this.pricingUnit = pricingUnit; }
    public Integer getCapacityOrQty() { return capacityOrQty; }
    public void setCapacityOrQty(Integer capacityOrQty) { this.capacityOrQty = capacityOrQty; }
    public Integer getMinQty() { return minQty; }
    public void setMinQty(Integer minQty) { this.minQty = minQty; }
    public Integer getMaxQty() { return maxQty; }
    public void setMaxQty(Integer maxQty) { this.maxQty = maxQty; }
    public String getSpecsJson() { return specsJson; }
    public void setSpecsJson(String specsJson) { this.specsJson = specsJson; }
    public String getMediaUrlsJson() { return mediaUrlsJson; }
    public void setMediaUrlsJson(String mediaUrlsJson) { this.mediaUrlsJson = mediaUrlsJson; }
    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
