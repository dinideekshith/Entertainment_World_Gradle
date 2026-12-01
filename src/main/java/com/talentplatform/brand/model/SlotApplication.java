package com.talentplatform.brand.model;

import com.talentplatform.brand.enums.SlotApplicationStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "slot_applications")
public class SlotApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long roleSlotId;

    @Column(nullable = false)
    private Long campaignId;

    @Column(nullable = false)
    private Long professionalId;

    @Column(nullable = false)
    private String professionalName;

    private String professionalCategory;

    private String portfolioUrl;

    @Column(nullable = false)
    private BigDecimal proposedQuoteInr = BigDecimal.ZERO;

    @Column(length = 3000)
    private String auditionSubmission;

    private String auditionMediaUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SlotApplicationStatus status = SlotApplicationStatus.APPLIED;

    private LocalDateTime appliedAt = LocalDateTime.now();
    private LocalDateTime updatedAt = LocalDateTime.now();

    public SlotApplication() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getRoleSlotId() { return roleSlotId; }
    public void setRoleSlotId(Long roleSlotId) { this.roleSlotId = roleSlotId; }
    public Long getCampaignId() { return campaignId; }
    public void setCampaignId(Long campaignId) { this.campaignId = campaignId; }
    public Long getProfessionalId() { return professionalId; }
    public void setProfessionalId(Long professionalId) { this.professionalId = professionalId; }
    public String getProfessionalName() { return professionalName; }
    public void setProfessionalName(String professionalName) { this.professionalName = professionalName; }
    public String getProfessionalCategory() { return professionalCategory; }
    public void setProfessionalCategory(String professionalCategory) { this.professionalCategory = professionalCategory; }
    public String getPortfolioUrl() { return portfolioUrl; }
    public void setPortfolioUrl(String portfolioUrl) { this.portfolioUrl = portfolioUrl; }
    public BigDecimal getProposedQuoteInr() { return proposedQuoteInr; }
    public void setProposedQuoteInr(BigDecimal proposedQuoteInr) { this.proposedQuoteInr = proposedQuoteInr; }
    public String getAuditionSubmission() { return auditionSubmission; }
    public void setAuditionSubmission(String auditionSubmission) { this.auditionSubmission = auditionSubmission; }
    public String getAuditionMediaUrl() { return auditionMediaUrl; }
    public void setAuditionMediaUrl(String auditionMediaUrl) { this.auditionMediaUrl = auditionMediaUrl; }
    public SlotApplicationStatus getStatus() { return status; }
    public void setStatus(SlotApplicationStatus status) { this.status = status; }
    public LocalDateTime getAppliedAt() { return appliedAt; }
    public void setAppliedAt(LocalDateTime appliedAt) { this.appliedAt = appliedAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
