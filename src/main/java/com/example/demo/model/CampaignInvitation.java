package com.example.demo.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "brand_campaign_invitations", indexes = {
        @Index(name = "idx_bci_camp", columnList = "campaign_id"),
        @Index(name = "idx_bci_prof", columnList = "professional_account_id")
})
public class CampaignInvitation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String invitationCode;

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
    private String brief;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal proposedCompensation = BigDecimal.ZERO;

    @Column(nullable = false, length = 24)
    private String status = "PENDING"; // PENDING, ACCEPTED, DECLINED, CANCELLED

    @Column(length = 600)
    private String declineReason;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public CampaignInvitation() {}

    public Long getId() { return id; }
    public String getInvitationCode() { return invitationCode; }
    public void setInvitationCode(String invitationCode) { this.invitationCode = invitationCode; }
    public BrandCampaign getCampaign() { return campaign; }
    public void setCampaign(BrandCampaign campaign) { this.campaign = campaign; }
    public UserAccount getBrand() { return brand; }
    public void setBrand(UserAccount brand) { this.brand = brand; }
    public UserAccount getProfessional() { return professional; }
    public void setProfessional(UserAccount professional) { this.professional = professional; }
    public String getBrief() { return brief; }
    public void setBrief(String brief) { this.brief = brief; }
    public BigDecimal getProposedCompensation() { return proposedCompensation; }
    public void setProposedCompensation(BigDecimal proposedCompensation) { this.proposedCompensation = proposedCompensation; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getDeclineReason() { return declineReason; }
    public void setDeclineReason(String declineReason) { this.declineReason = declineReason; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
