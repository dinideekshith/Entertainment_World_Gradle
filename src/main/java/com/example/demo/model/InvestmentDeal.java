package com.example.demo.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "investment_deals", indexes = {
        @Index(name = "idx_id_investor", columnList = "investor_user_id"),
        @Index(name = "idx_id_company", columnList = "casting_company_id"),
        @Index(name = "idx_id_project", columnList = "project_id")
})
public class InvestmentDeal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String dealCode;

    @Column(name = "project_id", nullable = false)
    private Long projectId;

    @Column(name = "casting_company_id", nullable = false)
    private Long castingCompanyId;

    @Column(name = "investor_user_id", nullable = false)
    private Long investorUserId;

    @Column(name = "investment_request_id")
    private Long investmentRequestId;

    @Column(nullable = false, length = 32)
    private String dealStage = "INTEREST_EXPRESSED"; // INTEREST_EXPRESSED, DUE_DILIGENCE, TERM_SHEET, COMMITTED

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal committedAmount = BigDecimal.ZERO;

    @Column(length = 1500)
    private String agreedTerms;

    @Column(length = 2000)
    private String notes;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public InvestmentDeal() {}

    public Long getId() { return id; }
    public String getDealCode() { return dealCode; }
    public void setDealCode(String dealCode) { this.dealCode = dealCode; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public Long getCastingCompanyId() { return castingCompanyId; }
    public void setCastingCompanyId(Long castingCompanyId) { this.castingCompanyId = castingCompanyId; }
    public Long getInvestorUserId() { return investorUserId; }
    public void setInvestorUserId(Long investorUserId) { this.investorUserId = investorUserId; }
    public Long getInvestmentRequestId() { return investmentRequestId; }
    public void setInvestmentRequestId(Long investmentRequestId) { this.investmentRequestId = investmentRequestId; }
    public String getDealStage() { return dealStage; }
    public void setDealStage(String dealStage) { this.dealStage = dealStage; }
    public BigDecimal getCommittedAmount() { return committedAmount; }
    public void setCommittedAmount(BigDecimal committedAmount) { this.committedAmount = committedAmount; }
    public String getAgreedTerms() { return agreedTerms; }
    public void setAgreedTerms(String agreedTerms) { this.agreedTerms = agreedTerms; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
