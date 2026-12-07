package com.talentplatform.brand.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "brand_creator_disputes")
public class BrandCreatorDispute {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 40, unique = true)
    private String caseCode;

    private Long contractId;
    private Long campaignId;
    private Long directContractId;

    @Column(length = 240)
    private String contextTitle;

    @Column(nullable = false)
    private Long brandId;

    private String brandName;
    private Long talentId;
    private String professionalName;
    private String professionalEmail;
    private Long professionalUserId;

    @Column(nullable = false, length = 30)
    private String raisedByRole;

    private String raisedByName;

    @Column(nullable = false, length = 60)
    private String reason;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(columnDefinition = "TEXT")
    private String evidenceUrlsJson = "[]";

    @Column(nullable = false, length = 30)
    private String status = "OPEN";

    @Column(length = 50)
    private String resolutionOutcome;

    @Column(columnDefinition = "TEXT")
    private String resolutionNotes;

    private String resolvedBy;
    private LocalDateTime resolvedAt;
    private LocalDateTime underReviewAt;
    private Integer settlementBrandPct;
    private Integer settlementCreatorPct;
    private java.math.BigDecimal settlementBrandAmount;
    private java.math.BigDecimal settlementCreatorAmount;
    private java.time.LocalDate extendedEndDate;

    @Column(columnDefinition = "TEXT")
    private String immutableCaseFileJson = "{}";

    @Column(columnDefinition = "TEXT")
    private String mediationMessagesJson = "[]";

    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime updatedAt = LocalDateTime.now();

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getCaseCode() { return caseCode; }
    public void setCaseCode(String caseCode) { this.caseCode = caseCode; }
    public Long getContractId() { return contractId; }
    public void setContractId(Long contractId) { this.contractId = contractId; }
    public Long getCampaignId() { return campaignId; }
    public void setCampaignId(Long campaignId) { this.campaignId = campaignId; }
    public Long getDirectContractId() { return directContractId; }
    public void setDirectContractId(Long directContractId) { this.directContractId = directContractId; }
    public String getContextTitle() { return contextTitle; }
    public void setContextTitle(String contextTitle) { this.contextTitle = contextTitle; }
    public Long getBrandId() { return brandId; }
    public void setBrandId(Long brandId) { this.brandId = brandId; }
    public String getBrandName() { return brandName; }
    public void setBrandName(String brandName) { this.brandName = brandName; }
    public Long getTalentId() { return talentId; }
    public void setTalentId(Long talentId) { this.talentId = talentId; }
    public String getProfessionalName() { return professionalName; }
    public void setProfessionalName(String professionalName) { this.professionalName = professionalName; }
    public String getProfessionalEmail() { return professionalEmail; }
    public void setProfessionalEmail(String professionalEmail) { this.professionalEmail = professionalEmail; }
    public Long getProfessionalUserId() { return professionalUserId; }
    public void setProfessionalUserId(Long professionalUserId) { this.professionalUserId = professionalUserId; }
    public String getRaisedByRole() { return raisedByRole; }
    public void setRaisedByRole(String raisedByRole) { this.raisedByRole = raisedByRole; }
    public String getRaisedByName() { return raisedByName; }
    public void setRaisedByName(String raisedByName) { this.raisedByName = raisedByName; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getEvidenceUrlsJson() { return evidenceUrlsJson; }
    public void setEvidenceUrlsJson(String evidenceUrlsJson) { this.evidenceUrlsJson = evidenceUrlsJson; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getResolutionOutcome() { return resolutionOutcome; }
    public void setResolutionOutcome(String resolutionOutcome) { this.resolutionOutcome = resolutionOutcome; }
    public String getResolutionNotes() { return resolutionNotes; }
    public void setResolutionNotes(String resolutionNotes) { this.resolutionNotes = resolutionNotes; }
    public String getResolvedBy() { return resolvedBy; }
    public void setResolvedBy(String resolvedBy) { this.resolvedBy = resolvedBy; }
    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(LocalDateTime resolvedAt) { this.resolvedAt = resolvedAt; }
    public LocalDateTime getUnderReviewAt() { return underReviewAt; }
    public void setUnderReviewAt(LocalDateTime underReviewAt) { this.underReviewAt = underReviewAt; }
    public Integer getSettlementBrandPct() { return settlementBrandPct; }
    public void setSettlementBrandPct(Integer settlementBrandPct) { this.settlementBrandPct = settlementBrandPct; }
    public Integer getSettlementCreatorPct() { return settlementCreatorPct; }
    public void setSettlementCreatorPct(Integer settlementCreatorPct) { this.settlementCreatorPct = settlementCreatorPct; }
    public java.math.BigDecimal getSettlementBrandAmount() { return settlementBrandAmount; }
    public void setSettlementBrandAmount(java.math.BigDecimal settlementBrandAmount) { this.settlementBrandAmount = settlementBrandAmount; }
    public java.math.BigDecimal getSettlementCreatorAmount() { return settlementCreatorAmount; }
    public void setSettlementCreatorAmount(java.math.BigDecimal settlementCreatorAmount) { this.settlementCreatorAmount = settlementCreatorAmount; }
    public java.time.LocalDate getExtendedEndDate() { return extendedEndDate; }
    public void setExtendedEndDate(java.time.LocalDate extendedEndDate) { this.extendedEndDate = extendedEndDate; }
    public String getImmutableCaseFileJson() { return immutableCaseFileJson; }
    public void setImmutableCaseFileJson(String immutableCaseFileJson) { this.immutableCaseFileJson = immutableCaseFileJson; }
    public String getMediationMessagesJson() { return mediationMessagesJson; }
    public void setMediationMessagesJson(String mediationMessagesJson) { this.mediationMessagesJson = mediationMessagesJson; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
