package com.talentplatform.brand.model;

import com.talentplatform.brand.enums.EscrowStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "escrow_payments")
public class EscrowPayment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long campaignId;

    @Column(nullable = false)
    private Long brandId;

    @Column(nullable = false, unique = true)
    private String escrowTransactionRef;

    @Column(nullable = false)
    private BigDecimal totalTalentFees = BigDecimal.ZERO;

    @Column(nullable = false)
    private BigDecimal platformFeePercentage = new BigDecimal("10.00");

    @Column(nullable = false)
    private BigDecimal platformFee = BigDecimal.ZERO;

    @Column(nullable = false)
    private BigDecimal gstPercentage = new BigDecimal("18.00");

    @Column(nullable = false)
    private BigDecimal gstAmount = BigDecimal.ZERO;

    @Column(nullable = false)
    private BigDecimal totalCheckoutAmount = BigDecimal.ZERO;

    private String paymentMethod; // e.g. "CARD", "NET_BANKING", "UPI", "DEMO_ESCROW"

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EscrowStatus escrowStatus = EscrowStatus.PENDING;

    private LocalDateTime fundedAt;
    private LocalDateTime releasedAt;

    public EscrowPayment() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getCampaignId() { return campaignId; }
    public void setCampaignId(Long campaignId) { this.campaignId = campaignId; }
    public Long getBrandId() { return brandId; }
    public void setBrandId(Long brandId) { this.brandId = brandId; }
    public String getEscrowTransactionRef() { return escrowTransactionRef; }
    public void setEscrowTransactionRef(String escrowTransactionRef) { this.escrowTransactionRef = escrowTransactionRef; }
    public BigDecimal getTotalTalentFees() { return totalTalentFees; }
    public void setTotalTalentFees(BigDecimal totalTalentFees) { this.totalTalentFees = totalTalentFees; }
    public BigDecimal getPlatformFeePercentage() { return platformFeePercentage; }
    public void setPlatformFeePercentage(BigDecimal platformFeePercentage) { this.platformFeePercentage = platformFeePercentage; }
    public BigDecimal getPlatformFee() { return platformFee; }
    public void setPlatformFee(BigDecimal platformFee) { this.platformFee = platformFee; }
    public BigDecimal getGstPercentage() { return gstPercentage; }
    public void setGstPercentage(BigDecimal gstPercentage) { this.gstPercentage = gstPercentage; }
    public BigDecimal getGstAmount() { return gstAmount; }
    public void setGstAmount(BigDecimal gstAmount) { this.gstAmount = gstAmount; }
    public BigDecimal getTotalCheckoutAmount() { return totalCheckoutAmount; }
    public void setTotalCheckoutAmount(BigDecimal totalCheckoutAmount) { this.totalCheckoutAmount = totalCheckoutAmount; }
    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
    public EscrowStatus getEscrowStatus() { return escrowStatus; }
    public void setEscrowStatus(EscrowStatus escrowStatus) { this.escrowStatus = escrowStatus; }
    public LocalDateTime getFundedAt() { return fundedAt; }
    public void setFundedAt(LocalDateTime fundedAt) { this.fundedAt = fundedAt; }
    public LocalDateTime getReleasedAt() { return releasedAt; }
    public void setReleasedAt(LocalDateTime releasedAt) { this.releasedAt = releasedAt; }
}
