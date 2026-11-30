package com.example.demo.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "brand_deliverable_submissions", indexes = {
        @Index(name = "idx_bds_deliv", columnList = "deliverable_id")
})
public class CampaignDeliverableSubmission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "deliverable_id", nullable = false)
    private CampaignDeliverable deliverable;

    @ManyToOne(optional = false)
    @JoinColumn(name = "submitted_by_id", nullable = false)
    private UserAccount submittedBy;

    @Column(nullable = false)
    private Integer versionNumber = 1;

    @Column(nullable = false, length = 600)
    private String contentUrl;

    @Column(length = 1200)
    private String submissionNotes;

    @Column(nullable = false, length = 30)
    private String reviewStatus = "SUBMITTED"; // SUBMITTED, REVISION_REQUESTED, APPROVED, REJECTED

    @Column(length = 1200)
    private String reviewComments;

    @ManyToOne
    @JoinColumn(name = "reviewed_by_id")
    private UserAccount reviewedBy;

    private LocalDateTime submittedAt;
    private LocalDateTime reviewedAt;

    public CampaignDeliverableSubmission() {}

    public Long getId() { return id; }
    public CampaignDeliverable getDeliverable() { return deliverable; }
    public void setDeliverable(CampaignDeliverable deliverable) { this.deliverable = deliverable; }
    public UserAccount getSubmittedBy() { return submittedBy; }
    public void setSubmittedBy(UserAccount submittedBy) { this.submittedBy = submittedBy; }
    public Integer getVersionNumber() { return versionNumber; }
    public void setVersionNumber(Integer versionNumber) { this.versionNumber = versionNumber; }
    public String getContentUrl() { return contentUrl; }
    public void setContentUrl(String contentUrl) { this.contentUrl = contentUrl; }
    public String getSubmissionNotes() { return submissionNotes; }
    public void setSubmissionNotes(String submissionNotes) { this.submissionNotes = submissionNotes; }
    public String getReviewStatus() { return reviewStatus; }
    public void setReviewStatus(String reviewStatus) { this.reviewStatus = reviewStatus; }
    public String getReviewComments() { return reviewComments; }
    public void setReviewComments(String reviewComments) { this.reviewComments = reviewComments; }
    public UserAccount getReviewedBy() { return reviewedBy; }
    public void setReviewedBy(UserAccount reviewedBy) { this.reviewedBy = reviewedBy; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime submittedAt) { this.submittedAt = submittedAt; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(LocalDateTime reviewedAt) { this.reviewedAt = reviewedAt; }
}
