package com.example.demo.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "brand_campaign_applications", indexes = {
        @Index(name = "idx_bca_camp", columnList = "campaign_id"),
        @Index(name = "idx_bca_prof", columnList = "professional_account_id")
})
public class CampaignApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String applicationCode;

    @ManyToOne(optional = false)
    @JoinColumn(name = "campaign_id", nullable = false)
    private BrandCampaign campaign;

    @ManyToOne(optional = false)
    @JoinColumn(name = "brand_account_id", nullable = false)
    private UserAccount brand;

    @ManyToOne(optional = false)
    @JoinColumn(name = "professional_account_id", nullable = false)
    private UserAccount professional;

    @Column(length = 1500)
    private String coverMessage;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal expectedCompensation = BigDecimal.ZERO;

    @Column(length = 500)
    private String portfolioReference;

    @Column(nullable = false, length = 24)
    private String status = "APPLIED"; // APPLIED, SHORTLISTED, SELECTED, REJECTED, WITHDRAWN

    @Column(length = 600)
    private String reviewNotes;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public CampaignApplication() {}

    public Long getId() { return id; }
    public String getApplicationCode() { return applicationCode; }
    public void setApplicationCode(String applicationCode) { this.applicationCode = applicationCode; }
    public BrandCampaign getCampaign() { return campaign; }
    public void setCampaign(BrandCampaign campaign) { this.campaign = campaign; }
    public UserAccount getBrand() { return brand; }
    public void setBrand(UserAccount brand) { this.brand = brand; }
    public UserAccount getProfessional() { return professional; }
    public void setProfessional(UserAccount professional) { this.professional = professional; }
    public String getCoverMessage() { return coverMessage; }
    public void setCoverMessage(String coverMessage) { this.coverMessage = coverMessage; }
    public BigDecimal getExpectedCompensation() { return expectedCompensation; }
    public void setExpectedCompensation(BigDecimal expectedCompensation) { this.expectedCompensation = expectedCompensation; }
    public String getPortfolioReference() { return portfolioReference; }
    public void setPortfolioReference(String portfolioReference) { this.portfolioReference = portfolioReference; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getReviewNotes() { return reviewNotes; }
    public void setReviewNotes(String reviewNotes) { this.reviewNotes = reviewNotes; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
