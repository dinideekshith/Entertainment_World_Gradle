package com.example.demo.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "brand_campaign_deliverables", indexes = {
        @Index(name = "idx_bcd_camp", columnList = "campaign_id"),
        @Index(name = "idx_bcd_prof", columnList = "professional_account_id")
})
public class CampaignDeliverable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String deliverableCode;

    @ManyToOne(optional = false)
    @JoinColumn(name = "campaign_id", nullable = false)
    private BrandCampaign campaign;

    @ManyToOne(optional = false)
    @JoinColumn(name = "brand_account_id", nullable = false)
    private UserAccount brand;

    @ManyToOne(optional = false)
    @JoinColumn(name = "professional_account_id", nullable = false)
    private UserAccount professional;

    @ManyToOne(optional = false)
    @JoinColumn(name = "participant_id", nullable = false)
    private CampaignParticipant participant;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(length = 1200)
    private String description;

    @Column(length = 60)
    private String platform;

    @Column(length = 80)
    private String contentType;

    @Column(nullable = false)
    private Integer quantity = 1;

    private LocalDate dueDate;

    @Column(nullable = false, length = 30)
    private String submissionStatus = "PENDING"; // PENDING, IN_PROGRESS, SUBMITTED, UNDER_REVIEW, REVISION_REQUESTED, APPROVED, REJECTED, COMPLETED

    @Column(length = 600)
    private String submittedContentUrl;

    @Column(length = 1200)
    private String submissionNotes;

    @Column(length = 1200)
    private String reviewComments;

    private LocalDateTime approvedAt;

    @Column(length = 4000)
    private String historyLog;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public CampaignDeliverable() {}

    public Long getId() { return id; }
    public String getDeliverableCode() { return deliverableCode; }
    public void setDeliverableCode(String deliverableCode) { this.deliverableCode = deliverableCode; }
    public BrandCampaign getCampaign() { return campaign; }
    public void setCampaign(BrandCampaign campaign) { this.campaign = campaign; }
    public UserAccount getBrand() { return brand; }
    public void setBrand(UserAccount brand) { this.brand = brand; }
    public UserAccount getProfessional() { return professional; }
    public void setProfessional(UserAccount professional) { this.professional = professional; }
    public CampaignParticipant getParticipant() { return participant; }
    public void setParticipant(CampaignParticipant participant) { this.participant = participant; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getPlatform() { return platform; }
    public void setPlatform(String platform) { this.platform = platform; }
    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    public String getSubmissionStatus() { return submissionStatus; }
    public void setSubmissionStatus(String submissionStatus) { this.submissionStatus = submissionStatus; }
    public String getSubmittedContentUrl() { return submittedContentUrl; }
    public void setSubmittedContentUrl(String submittedContentUrl) { this.submittedContentUrl = submittedContentUrl; }
    public String getSubmissionNotes() { return submissionNotes; }
    public void setSubmissionNotes(String submissionNotes) { this.submissionNotes = submissionNotes; }
    public String getReviewComments() { return reviewComments; }
    public void setReviewComments(String reviewComments) { this.reviewComments = reviewComments; }
    public LocalDateTime getApprovedAt() { return approvedAt; }
    public void setApprovedAt(LocalDateTime approvedAt) { this.approvedAt = approvedAt; }
    public String getHistoryLog() { return historyLog; }
    public void setHistoryLog(String historyLog) { this.historyLog = historyLog; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
