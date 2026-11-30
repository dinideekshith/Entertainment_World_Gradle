package com.example.demo.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "brand_campaign_participants", uniqueConstraints = {
        @UniqueConstraint(name = "uk_bcp_camp_prof", columnNames = {"campaign_id", "professional_account_id"})
})
public class CampaignParticipant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String participantCode;

    @ManyToOne(optional = false)
    @JoinColumn(name = "campaign_id", nullable = false)
    private BrandCampaign campaign;

    @ManyToOne(optional = false)
    @JoinColumn(name = "brand_account_id", nullable = false)
    private UserAccount brand;

    @ManyToOne(optional = false)
    @JoinColumn(name = "professional_account_id", nullable = false)
    private UserAccount professional;

    @Column(nullable = false, length = 24)
    private String sourceType; // INVITATION, APPLICATION

    private Long sourceId;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal agreedCompensation = BigDecimal.ZERO;

    @Column(nullable = false, length = 24)
    private String status = "ACTIVE"; // ACTIVE, COMPLETED, CANCELLED

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public CampaignParticipant() {}

    public Long getId() { return id; }
    public String getParticipantCode() { return participantCode; }
    public void setParticipantCode(String participantCode) { this.participantCode = participantCode; }
    public BrandCampaign getCampaign() { return campaign; }
    public void setCampaign(BrandCampaign campaign) { this.campaign = campaign; }
    public UserAccount getBrand() { return brand; }
    public void setBrand(UserAccount brand) { this.brand = brand; }
    public UserAccount getProfessional() { return professional; }
    public void setProfessional(UserAccount professional) { this.professional = professional; }
    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }
    public Long getSourceId() { return sourceId; }
    public void setSourceId(Long sourceId) { this.sourceId = sourceId; }
    public BigDecimal getAgreedCompensation() { return agreedCompensation; }
    public void setAgreedCompensation(BigDecimal agreedCompensation) { this.agreedCompensation = agreedCompensation; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
