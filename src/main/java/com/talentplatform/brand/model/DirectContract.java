package com.talentplatform.brand.model;

import com.talentplatform.brand.enums.ContractStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "direct_contracts")
public class DirectContract {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long slotApplicationId;

    @Column(nullable = false)
    private Long campaignId;

    @Column(nullable = false)
    private Long roleSlotId;

    @Column(nullable = false)
    private Long brandId;

    @Column(nullable = false)
    private Long professionalId;

    @Column(nullable = false)
    private String professionalName;

    @Column(nullable = false, unique = true)
    private String contractNumber; // e.g. "DHC-2026-0001"

    @Column(nullable = false)
    private BigDecimal agreedRateInr = BigDecimal.ZERO;

    private String usageRights;

    @Column(length = 4000)
    private String contractTerms;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ContractStatus contractStatus = ContractStatus.OFFER_GENERATED;

    private LocalDateTime generatedAt = LocalDateTime.now();
    private LocalDateTime acceptedAt;
    private LocalDateTime lockedAt;
    private boolean disputeFrozen = false;

    public DirectContract() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getSlotApplicationId() { return slotApplicationId; }
    public void setSlotApplicationId(Long slotApplicationId) { this.slotApplicationId = slotApplicationId; }
    public Long getCampaignId() { return campaignId; }
    public void setCampaignId(Long campaignId) { this.campaignId = campaignId; }
    public Long getRoleSlotId() { return roleSlotId; }
    public void setRoleSlotId(Long roleSlotId) { this.roleSlotId = roleSlotId; }
    public Long getBrandId() { return brandId; }
    public void setBrandId(Long brandId) { this.brandId = brandId; }
    public Long getProfessionalId() { return professionalId; }
    public void setProfessionalId(Long professionalId) { this.professionalId = professionalId; }
    public String getProfessionalName() { return professionalName; }
    public void setProfessionalName(String professionalName) { this.professionalName = professionalName; }
    public String getContractNumber() { return contractNumber; }
    public void setContractNumber(String contractNumber) { this.contractNumber = contractNumber; }
    public BigDecimal getAgreedRateInr() { return agreedRateInr; }
    public void setAgreedRateInr(BigDecimal agreedRateInr) { this.agreedRateInr = agreedRateInr; }
    public String getUsageRights() { return usageRights; }
    public void setUsageRights(String usageRights) { this.usageRights = usageRights; }
    public String getContractTerms() { return contractTerms; }
    public void setContractTerms(String contractTerms) { this.contractTerms = contractTerms; }
    public ContractStatus getContractStatus() { return contractStatus; }
    public void setContractStatus(ContractStatus contractStatus) { this.contractStatus = contractStatus; }
    public LocalDateTime getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(LocalDateTime generatedAt) { this.generatedAt = generatedAt; }
    public LocalDateTime getAcceptedAt() { return acceptedAt; }
    public void setAcceptedAt(LocalDateTime acceptedAt) { this.acceptedAt = acceptedAt; }
    public LocalDateTime getLockedAt() { return lockedAt; }
    public void setLockedAt(LocalDateTime lockedAt) { this.lockedAt = lockedAt; }
    public boolean isDisputeFrozen() { return disputeFrozen; }
    public void setDisputeFrozen(boolean disputeFrozen) { this.disputeFrozen = disputeFrozen; }
}
