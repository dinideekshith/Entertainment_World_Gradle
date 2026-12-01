package com.talentplatform.brand.model;

import com.talentplatform.brand.enums.RoleSlotStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "role_slots")
public class RoleSlot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long campaignId;

    @Column(nullable = false)
    private String roleTitle; // e.g. "Lead Fashion Model", "Commercial Photographer"

    @Column(nullable = false)
    private String skillCategory; // e.g. "Model", "Photographer", "Actor", "Stylist"

    @Column(nullable = false)
    private int headcountNeeded = 1;

    @Column(nullable = false)
    private int acceptedCount = 0;

    @Column(nullable = false)
    private BigDecimal rateInr = BigDecimal.ZERO;

    @Column(nullable = false)
    private String rateType = "FIXED"; // FIXED or NEGOTIABLE

    private String usageRights; // e.g. "Digital + Social Media Ads (1 Year Worldwide)"

    @Column(length = 2000)
    private String auditionPrompt; // Custom audition prompt / guidelines

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RoleSlotStatus status = RoleSlotStatus.OPEN;

    private LocalDateTime createdAt = LocalDateTime.now();

    public RoleSlot() {}

    public RoleSlot(Long campaignId, String roleTitle, String skillCategory, int headcountNeeded, BigDecimal rateInr, String rateType, String usageRights, String auditionPrompt) {
        this.campaignId = campaignId;
        this.roleTitle = roleTitle;
        this.skillCategory = skillCategory;
        this.headcountNeeded = headcountNeeded;
        this.rateInr = rateInr;
        this.rateType = rateType;
        this.usageRights = usageRights;
        this.auditionPrompt = auditionPrompt;
        this.status = RoleSlotStatus.OPEN;
        this.acceptedCount = 0;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getCampaignId() { return campaignId; }
    public void setCampaignId(Long campaignId) { this.campaignId = campaignId; }
    public String getRoleTitle() { return roleTitle; }
    public void setRoleTitle(String roleTitle) { this.roleTitle = roleTitle; }
    public String getSkillCategory() { return skillCategory; }
    public void setSkillCategory(String skillCategory) { this.skillCategory = skillCategory; }
    public int getHeadcountNeeded() { return headcountNeeded; }
    public void setHeadcountNeeded(int headcountNeeded) { this.headcountNeeded = headcountNeeded; }
    public int getAcceptedCount() { return acceptedCount; }
    public void setAcceptedCount(int acceptedCount) { this.acceptedCount = acceptedCount; }
    public BigDecimal getRateInr() { return rateInr; }
    public void setRateInr(BigDecimal rateInr) { this.rateInr = rateInr; }
    public String getRateType() { return rateType; }
    public void setRateType(String rateType) { this.rateType = rateType; }
    public String getUsageRights() { return usageRights; }
    public void setUsageRights(String usageRights) { this.usageRights = usageRights; }
    public String getAuditionPrompt() { return auditionPrompt; }
    public void setAuditionPrompt(String auditionPrompt) { this.auditionPrompt = auditionPrompt; }
    public RoleSlotStatus getStatus() { return status; }
    public void setStatus(RoleSlotStatus status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
