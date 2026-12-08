package com.example.demo.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "deal_room_audit_logs", indexes = {
        @Index(name = "idx_dral_request", columnList = "request_id"),
        @Index(name = "idx_dral_deal", columnList = "deal_id"),
        @Index(name = "idx_dral_investor", columnList = "investor_id")
})
public class DealRoomAuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "request_id")
    private Long requestId;

    @Column(name = "deal_id")
    private Long dealId;

    @Column(name = "investor_id", nullable = false)
    private Long investorId;

    @Column(name = "document_id", length = 120)
    private String documentId;

    @Column(name = "document_name", length = 200)
    private String documentName;

    @Column(name = "action_type", nullable = false, length = 48)
    private String actionType; // VIEWED_DECK, DOWNLOADED_FINANCIALS, ACCEPTED_TERM_SHEET, SUBMITTED_UTR

    @Column(name = "ip_address", length = 64)
    private String ipAddress;

    @Column(name = "user_agent", length = 500)
    private String userAgent;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    public DealRoomAuditLog() {}

    public Long getId() { return id; }
    public Long getRequestId() { return requestId; }
    public void setRequestId(Long requestId) { this.requestId = requestId; }
    public Long getDealId() { return dealId; }
    public void setDealId(Long dealId) { this.dealId = dealId; }
    public Long getInvestorId() { return investorId; }
    public void setInvestorId(Long investorId) { this.investorId = investorId; }
    public String getDocumentId() { return documentId; }
    public void setDocumentId(String documentId) { this.documentId = documentId; }
    public String getDocumentName() { return documentName; }
    public void setDocumentName(String documentName) { this.documentName = documentName; }
    public String getActionType() { return actionType; }
    public void setActionType(String actionType) { this.actionType = actionType; }
    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }
    public String getUserAgent() { return userAgent; }
    public void setUserAgent(String userAgent) { this.userAgent = userAgent; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
