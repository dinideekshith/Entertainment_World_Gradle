package com.talentplatform.brand.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "brand_workspace_sop_rules")
public class BrandWorkspaceSopRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "brand_id", nullable = false, unique = true)
    private Long brandId;

    private boolean requireFinancialApproval = false;

    @Column(precision = 14, scale = 2)
    private BigDecimal financialApprovalThresholdInr = new BigDecimal("50000");

    private boolean requireTwoStepContentSignOff = false;

    @Column(columnDefinition = "TEXT")
    private String pinnedSopChecklist;

    @Column(length = 180)
    private String updatedByEmail;

    private LocalDateTime updatedAt = LocalDateTime.now();

    public Long getId() { return id; }
    public Long getBrandId() { return brandId; }
    public void setBrandId(Long brandId) { this.brandId = brandId; }
    public boolean isRequireFinancialApproval() { return requireFinancialApproval; }
    public void setRequireFinancialApproval(boolean requireFinancialApproval) { this.requireFinancialApproval = requireFinancialApproval; }
    public BigDecimal getFinancialApprovalThresholdInr() { return financialApprovalThresholdInr; }
    public void setFinancialApprovalThresholdInr(BigDecimal financialApprovalThresholdInr) { this.financialApprovalThresholdInr = financialApprovalThresholdInr; }
    public boolean isRequireTwoStepContentSignOff() { return requireTwoStepContentSignOff; }
    public void setRequireTwoStepContentSignOff(boolean requireTwoStepContentSignOff) { this.requireTwoStepContentSignOff = requireTwoStepContentSignOff; }
    public String getPinnedSopChecklist() { return pinnedSopChecklist; }
    public void setPinnedSopChecklist(String pinnedSopChecklist) { this.pinnedSopChecklist = pinnedSopChecklist; }
    public String getUpdatedByEmail() { return updatedByEmail; }
    public void setUpdatedByEmail(String updatedByEmail) { this.updatedByEmail = updatedByEmail; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
