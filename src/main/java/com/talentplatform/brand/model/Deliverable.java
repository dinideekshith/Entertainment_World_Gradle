package com.talentplatform.brand.model;

import com.talentplatform.brand.enums.DeliverableStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "deliverables")
public class Deliverable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long directContractId;

    @Column(nullable = false)
    private Long campaignId;

    @Column(nullable = false)
    private Long professionalId;

    private String professionalName;

    @Column(nullable = false)
    private String milestoneTitle;

    @Column(length = 2000)
    private String fileUrl;

    @Column(length = 2000)
    private String submissionNotes;

    @Column(length = 2000)
    private String revisionNotes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DeliverableStatus status = DeliverableStatus.PENDING_REVIEW;

    private LocalDateTime submittedAt = LocalDateTime.now();
    private LocalDateTime reviewedAt;

    // Escrow Payout Release details
    private boolean payoutReleased = false;
    private BigDecimal grossTalentFee = BigDecimal.ZERO;
    private BigDecimal platformCommission = BigDecimal.ZERO; // e.g. 10%
    private BigDecimal tdsDeduction = BigDecimal.ZERO; // e.g. 2% TDS under section 194J/C
    private BigDecimal netPayoutAmount = BigDecimal.ZERO;
    private String gstInvoiceNumber;

    public Deliverable() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getDirectContractId() { return directContractId; }
    public void setDirectContractId(Long directContractId) { this.directContractId = directContractId; }
    public Long getCampaignId() { return campaignId; }
    public void setCampaignId(Long campaignId) { this.campaignId = campaignId; }
    public Long getProfessionalId() { return professionalId; }
    public void setProfessionalId(Long professionalId) { this.professionalId = professionalId; }
    public String getProfessionalName() { return professionalName; }
    public void setProfessionalName(String professionalName) { this.professionalName = professionalName; }
    public String getMilestoneTitle() { return milestoneTitle; }
    public void setMilestoneTitle(String milestoneTitle) { this.milestoneTitle = milestoneTitle; }
    public String getFileUrl() { return fileUrl; }
    public void setFileUrl(String fileUrl) { this.fileUrl = fileUrl; }
    public String getSubmissionNotes() { return submissionNotes; }
    public void setSubmissionNotes(String submissionNotes) { this.submissionNotes = submissionNotes; }
    public String getRevisionNotes() { return revisionNotes; }
    public void setRevisionNotes(String revisionNotes) { this.revisionNotes = revisionNotes; }
    public DeliverableStatus getStatus() { return status; }
    public void setStatus(DeliverableStatus status) { this.status = status; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime submittedAt) { this.submittedAt = submittedAt; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(LocalDateTime reviewedAt) { this.reviewedAt = reviewedAt; }
    public boolean isPayoutReleased() { return payoutReleased; }
    public void setPayoutReleased(boolean payoutReleased) { this.payoutReleased = payoutReleased; }
    public BigDecimal getGrossTalentFee() { return grossTalentFee; }
    public void setGrossTalentFee(BigDecimal grossTalentFee) { this.grossTalentFee = grossTalentFee; }
    public BigDecimal getPlatformCommission() { return platformCommission; }
    public void setPlatformCommission(BigDecimal platformCommission) { this.platformCommission = platformCommission; }
    public BigDecimal getTdsDeduction() { return tdsDeduction; }
    public void setTdsDeduction(BigDecimal tdsDeduction) { this.tdsDeduction = tdsDeduction; }
    public BigDecimal getNetPayoutAmount() { return netPayoutAmount; }
    public void setNetPayoutAmount(BigDecimal netPayoutAmount) { this.netPayoutAmount = netPayoutAmount; }
    public String getGstInvoiceNumber() { return gstInvoiceNumber; }
    public void setGstInvoiceNumber(String gstInvoiceNumber) { this.gstInvoiceNumber = gstInvoiceNumber; }
}
