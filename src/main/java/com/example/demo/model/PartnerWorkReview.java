package com.example.demo.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "partner_work_reviews", indexes = {
        @Index(name = "idx_pwr_partner", columnList = "partnerUserId,partnerType"),
        @Index(name = "idx_pwr_company", columnList = "reviewerCompanyId")
})
public class PartnerWorkReview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long partnerUserId;

    @Column(nullable = false, length = 30)
    private String partnerType; // EVENT_MANAGER, VENUE_VENDOR, SERVICE_VENDOR

    @Column(nullable = false, length = 30)
    private String workType = "OVERALL"; // OVERALL, EVENT, POST, VENUE, SERVICE, PROJECT

    private Long workId;

    @Column(length = 200)
    private String workTitle;

    @Column(nullable = false)
    private Long reviewerCompanyId;

    @Column(nullable = false, length = 160)
    private String reviewerCompanyName;

    private Integer rating; // 1 to 5

    @Column(length = 2000)
    private String commentText;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public Long getPartnerUserId() { return partnerUserId; }
    public void setPartnerUserId(Long partnerUserId) { this.partnerUserId = partnerUserId; }
    public String getPartnerType() { return partnerType; }
    public void setPartnerType(String partnerType) { this.partnerType = partnerType; }
    public String getWorkType() { return workType; }
    public void setWorkType(String workType) { this.workType = workType; }
    public Long getWorkId() { return workId; }
    public void setWorkId(Long workId) { this.workId = workId; }
    public String getWorkTitle() { return workTitle; }
    public void setWorkTitle(String workTitle) { this.workTitle = workTitle; }
    public Long getReviewerCompanyId() { return reviewerCompanyId; }
    public void setReviewerCompanyId(Long reviewerCompanyId) { this.reviewerCompanyId = reviewerCompanyId; }
    public String getReviewerCompanyName() { return reviewerCompanyName; }
    public void setReviewerCompanyName(String reviewerCompanyName) { this.reviewerCompanyName = reviewerCompanyName; }
    public Integer getRating() { return rating; }
    public void setRating(Integer rating) { this.rating = rating; }
    public String getCommentText() { return commentText; }
    public void setCommentText(String commentText) { this.commentText = commentText; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
