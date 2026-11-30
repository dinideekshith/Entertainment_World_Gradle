package com.example.demo.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "brand_campaigns", indexes = {
        @Index(name = "idx_bc_brand", columnList = "brand_account_id"),
        @Index(name = "idx_bc_status", columnList = "status")
})
public class BrandCampaign {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String campaignCode;

    @ManyToOne(optional = false)
    @JoinColumn(name = "brand_account_id", nullable = false)
    private UserAccount brand;

    @Column(nullable = false, length = 180)
    private String title;

    @Column(length = 2500)
    private String description;

    @Column(length = 300)
    private String brandObjective;

    @Column(length = 80)
    private String campaignType;

    @Column(length = 300)
    private String targetAudience;

    @Column(length = 300)
    private String targetLocations;

    @Column(length = 400)
    private String targetCategories;

    @Column(length = 300)
    private String targetPlatforms;

    private LocalDate startDate;
    private LocalDate endDate;
    private LocalDate applicationDeadline;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal budgetMin = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal budgetMax = BigDecimal.ZERO;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal totalBudget = BigDecimal.ZERO;

    @Column(length = 1000)
    private String deliverableRequirements;

    @Column(length = 2500)
    private String briefNotes;

    private boolean productShippingRequired = false;

    @Column(nullable = false, length = 24)
    private String status = "DRAFT"; // DRAFT, PUBLISHED, PAUSED, IN_PROGRESS, COMPLETED, CANCELLED

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public BrandCampaign() {}

    public Long getId() { return id; }
    public String getCampaignCode() { return campaignCode; }
    public void setCampaignCode(String campaignCode) { this.campaignCode = campaignCode; }
    public UserAccount getBrand() { return brand; }
    public void setBrand(UserAccount brand) { this.brand = brand; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getBrandObjective() { return brandObjective; }
    public void setBrandObjective(String brandObjective) { this.brandObjective = brandObjective; }
    public String getCampaignType() { return campaignType; }
    public void setCampaignType(String campaignType) { this.campaignType = campaignType; }
    public String getTargetAudience() { return targetAudience; }
    public void setTargetAudience(String targetAudience) { this.targetAudience = targetAudience; }
    public String getTargetLocations() { return targetLocations; }
    public void setTargetLocations(String targetLocations) { this.targetLocations = targetLocations; }
    public String getTargetCategories() { return targetCategories; }
    public void setTargetCategories(String targetCategories) { this.targetCategories = targetCategories; }
    public String getTargetPlatforms() { return targetPlatforms; }
    public void setTargetPlatforms(String targetPlatforms) { this.targetPlatforms = targetPlatforms; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public LocalDate getApplicationDeadline() { return applicationDeadline; }
    public void setApplicationDeadline(LocalDate applicationDeadline) { this.applicationDeadline = applicationDeadline; }
    public BigDecimal getBudgetMin() { return budgetMin; }
    public void setBudgetMin(BigDecimal budgetMin) { this.budgetMin = budgetMin; }
    public BigDecimal getBudgetMax() { return budgetMax; }
    public void setBudgetMax(BigDecimal budgetMax) { this.budgetMax = budgetMax; }
    public BigDecimal getTotalBudget() { return totalBudget; }
    public void setTotalBudget(BigDecimal totalBudget) { this.totalBudget = totalBudget; }
    public String getDeliverableRequirements() { return deliverableRequirements; }
    public void setDeliverableRequirements(String deliverableRequirements) { this.deliverableRequirements = deliverableRequirements; }
    public String getBriefNotes() { return briefNotes; }
    public void setBriefNotes(String briefNotes) { this.briefNotes = briefNotes; }
    public boolean isProductShippingRequired() { return productShippingRequired; }
    public void setProductShippingRequired(boolean productShippingRequired) { this.productShippingRequired = productShippingRequired; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
