package com.talentplatform.brand.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "campaigns")
public class Campaign {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long brandId;
    private String title;
    private String shootType;
    private String shootCity;
    private String location;
    private String startDate;
    private String endDate;
    private String moodBoardUrl;
    private String deliverables;
    private String professionalTypes;
    private String contractDuration;
    @Column(length = 2000)
    private String applicationInstructions;
    private String usageRightsDuration;
    private boolean productShippingRequired;
    private String courierTrackingId;
    private BigDecimal budgetPerTalent = BigDecimal.ZERO;
    @Column(length = 4000)
    private String brief;
    
    // Status can be: DRAFT, ACCEPTING_APPLICATIONS, READY_FOR_ESCROW, IN_PROGRESS, COMPLETED, CANCELLED
    private String status = "ACCEPTING_APPLICATIONS";
    
    // Call sheet and location pin for workspace execution
    @Column(length = 4000)
    private String callSheetNotes;
    private String locationPinUrl;
    
    // Consolidated Escrow fields
    private boolean isEscrowFunded = false;
    private BigDecimal totalTalentFees = BigDecimal.ZERO;
    private BigDecimal platformFee = BigDecimal.ZERO;
    private BigDecimal gstAmount = BigDecimal.ZERO;
    private BigDecimal totalEscrowAmount = BigDecimal.ZERO;
    
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getBrandId() { return brandId; }
    public void setBrandId(Long brandId) { this.brandId = brandId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getShootType() { return shootType; }
    public void setShootType(String shootType) { this.shootType = shootType; }
    public String getShootCity() { return shootCity; }
    public void setShootCity(String shootCity) { this.shootCity = shootCity; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getStartDate() { return startDate; }
    public void setStartDate(String startDate) { this.startDate = startDate; }
    public String getEndDate() { return endDate; }
    public void setEndDate(String endDate) { this.endDate = endDate; }
    public String getMoodBoardUrl() { return moodBoardUrl; }
    public void setMoodBoardUrl(String moodBoardUrl) { this.moodBoardUrl = moodBoardUrl; }
    public String getDeliverables() { return deliverables; }
    public void setDeliverables(String deliverables) { this.deliverables = deliverables; }
    public String getProfessionalTypes() { return professionalTypes; }
    public void setProfessionalTypes(String professionalTypes) { this.professionalTypes = professionalTypes; }
    public String getContractDuration() { return contractDuration; }
    public void setContractDuration(String contractDuration) { this.contractDuration = contractDuration; }
    public String getApplicationInstructions() { return applicationInstructions; }
    public void setApplicationInstructions(String applicationInstructions) { this.applicationInstructions = applicationInstructions; }
    public String getUsageRightsDuration() { return usageRightsDuration; }
    public void setUsageRightsDuration(String usageRightsDuration) { this.usageRightsDuration = usageRightsDuration; }
    public boolean isProductShippingRequired() { return productShippingRequired; }
    public void setProductShippingRequired(boolean productShippingRequired) { this.productShippingRequired = productShippingRequired; }
    public String getCourierTrackingId() { return courierTrackingId; }
    public void setCourierTrackingId(String courierTrackingId) { this.courierTrackingId = courierTrackingId; }
    public BigDecimal getBudgetPerTalent() { return budgetPerTalent; }
    public void setBudgetPerTalent(BigDecimal budgetPerTalent) { this.budgetPerTalent = budgetPerTalent; }
    public String getBrief() { return brief; }
    public void setBrief(String brief) { this.brief = brief; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getCallSheetNotes() { return callSheetNotes; }
    public void setCallSheetNotes(String callSheetNotes) { this.callSheetNotes = callSheetNotes; }
    public String getLocationPinUrl() { return locationPinUrl; }
    public void setLocationPinUrl(String locationPinUrl) { this.locationPinUrl = locationPinUrl; }
    public boolean isEscrowFunded() { return isEscrowFunded; }
    public void setEscrowFunded(boolean escrowFunded) { isEscrowFunded = escrowFunded; }
    public BigDecimal getTotalTalentFees() { return totalTalentFees; }
    public void setTotalTalentFees(BigDecimal totalTalentFees) { this.totalTalentFees = totalTalentFees; }
    public BigDecimal getPlatformFee() { return platformFee; }
    public void setPlatformFee(BigDecimal platformFee) { this.platformFee = platformFee; }
    public BigDecimal getGstAmount() { return gstAmount; }
    public void setGstAmount(BigDecimal gstAmount) { this.gstAmount = gstAmount; }
    public BigDecimal getTotalEscrowAmount() { return totalEscrowAmount; }
    public void setTotalEscrowAmount(BigDecimal totalEscrowAmount) { this.totalEscrowAmount = totalEscrowAmount; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
