package com.talentplatform.brand.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Multi-tenant contract between a Brand (Company) and a Professional.
 */
@Entity
@Table(name = "brand_professional_contracts")
public class BrandProfessionalContract {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long brandId;

    @Column(length = 40, unique = true)
    private String contractCode;

    @Column(nullable = false)
    private String brandName;

    @Column(nullable = false)
    private Long talentId;

    @Column(nullable = false)
    private String professionalName;

    private String professionalEmail;
    private Long professionalUserId;

    @Column(nullable = false, length = 60)
    private String templateType = "SERVICE_AGREEMENT";

    @Column(nullable = false, length = 220)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String scopeOfWork;

    @Column(columnDefinition = "TEXT")
    private String deliverables;

    @Column(columnDefinition = "TEXT")
    private String legalTerms;

    @Column(columnDefinition = "TEXT")
    private String terminationTerms;

    private LocalDate startDate;
    private LocalDate endDate;

    @Column(length = 40)
    private String renewalOption = "OPTIONAL";

    private LocalDate renewalUpToDate;

    @Column(precision = 14, scale = 2)
    private BigDecimal paymentAmount = BigDecimal.ZERO;

    @Column(columnDefinition = "TEXT")
    private String paymentMilestones;

    @Column(nullable = false, length = 40)
    private String status = "DRAFT";

    @Column(length = 20)
    private String professionalSignatureType;

    @Column(columnDefinition = "TEXT")
    private String professionalSignatureData;

    private LocalDateTime professionalSignedAt;

    private String brandSignatureName;
    @Column(length = 20)
    private String brandSignatureType;
    @Column(columnDefinition = "TEXT")
    private String brandSignatureData;
    private LocalDateTime brandCountersignedAt;

    @Column(columnDefinition = "TEXT")
    private String revisionCommentsJson = "[]";

    @Column(columnDefinition = "TEXT")
    private String activityHistoryJson = "[]";

    private boolean notified7Days;
    private boolean notified1Day;
    private boolean notifiedExpired;
    private boolean disputeFrozen;
    private boolean requiresPhysicalShipment;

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
    public String getContractCode() { return contractCode; }
    public void setContractCode(String contractCode) { this.contractCode = contractCode; }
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
    public String getTemplateType() { return templateType; }
    public void setTemplateType(String templateType) { this.templateType = templateType; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getScopeOfWork() { return scopeOfWork; }
    public void setScopeOfWork(String scopeOfWork) { this.scopeOfWork = scopeOfWork; }
    public String getDeliverables() { return deliverables; }
    public void setDeliverables(String deliverables) { this.deliverables = deliverables; }
    public String getLegalTerms() { return legalTerms; }
    public void setLegalTerms(String legalTerms) { this.legalTerms = legalTerms; }
    public String getTerminationTerms() { return terminationTerms; }
    public void setTerminationTerms(String terminationTerms) { this.terminationTerms = terminationTerms; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public String getRenewalOption() { return renewalOption; }
    public void setRenewalOption(String renewalOption) { this.renewalOption = renewalOption; }
    public LocalDate getRenewalUpToDate() { return renewalUpToDate; }
    public void setRenewalUpToDate(LocalDate renewalUpToDate) { this.renewalUpToDate = renewalUpToDate; }
    public BigDecimal getPaymentAmount() { return paymentAmount; }
    public void setPaymentAmount(BigDecimal paymentAmount) { this.paymentAmount = paymentAmount; }
    public String getPaymentMilestones() { return paymentMilestones; }
    public void setPaymentMilestones(String paymentMilestones) { this.paymentMilestones = paymentMilestones; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getProfessionalSignatureType() { return professionalSignatureType; }
    public void setProfessionalSignatureType(String professionalSignatureType) { this.professionalSignatureType = professionalSignatureType; }
    public String getProfessionalSignatureData() { return professionalSignatureData; }
    public void setProfessionalSignatureData(String professionalSignatureData) { this.professionalSignatureData = professionalSignatureData; }
    public LocalDateTime getProfessionalSignedAt() { return professionalSignedAt; }
    public void setProfessionalSignedAt(LocalDateTime professionalSignedAt) { this.professionalSignedAt = professionalSignedAt; }
    public String getBrandSignatureName() { return brandSignatureName; }
    public void setBrandSignatureName(String brandSignatureName) { this.brandSignatureName = brandSignatureName; }
    public String getBrandSignatureType() { return brandSignatureType; }
    public void setBrandSignatureType(String brandSignatureType) { this.brandSignatureType = brandSignatureType; }
    public String getBrandSignatureData() { return brandSignatureData; }
    public void setBrandSignatureData(String brandSignatureData) { this.brandSignatureData = brandSignatureData; }
    public LocalDateTime getBrandCountersignedAt() { return brandCountersignedAt; }
    public void setBrandCountersignedAt(LocalDateTime brandCountersignedAt) { this.brandCountersignedAt = brandCountersignedAt; }
    public String getRevisionCommentsJson() { return revisionCommentsJson; }
    public void setRevisionCommentsJson(String revisionCommentsJson) { this.revisionCommentsJson = revisionCommentsJson; }
    public String getActivityHistoryJson() { return activityHistoryJson; }
    public void setActivityHistoryJson(String activityHistoryJson) { this.activityHistoryJson = activityHistoryJson; }
    public boolean isNotified7Days() { return notified7Days; }
    public void setNotified7Days(boolean notified7Days) { this.notified7Days = notified7Days; }
    public boolean isNotified1Day() { return notified1Day; }
    public void setNotified1Day(boolean notified1Day) { this.notified1Day = notified1Day; }
    public boolean isNotifiedExpired() { return notifiedExpired; }
    public void setNotifiedExpired(boolean notifiedExpired) { this.notifiedExpired = notifiedExpired; }
    public boolean isDisputeFrozen() { return disputeFrozen; }
    public void setDisputeFrozen(boolean disputeFrozen) { this.disputeFrozen = disputeFrozen; }
    public boolean isRequiresPhysicalShipment() { return requiresPhysicalShipment; }
    public void setRequiresPhysicalShipment(boolean requiresPhysicalShipment) { this.requiresPhysicalShipment = requiresPhysicalShipment; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
