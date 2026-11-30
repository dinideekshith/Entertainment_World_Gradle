package com.example.demo.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "investment_deal_messages", indexes = {
        @Index(name = "idx_idm_deal", columnList = "deal_id")
})
public class InvestmentDealMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "deal_id", nullable = false)
    private Long dealId;

    @Column(name = "project_id", nullable = false)
    private Long projectId;

    @Column(name = "sender_user_id")
    private Long senderUserId;

    @Column(nullable = false, length = 150)
    private String senderName;

    @Column(nullable = false, length = 60)
    private String senderRoleLabel;

    @Column(nullable = false, length = 2500)
    private String messageText;

    private LocalDateTime createdAt;

    public InvestmentDealMessage() {}

    public Long getId() { return id; }
    public Long getDealId() { return dealId; }
    public void setDealId(Long dealId) { this.dealId = dealId; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public Long getSenderUserId() { return senderUserId; }
    public void setSenderUserId(Long senderUserId) { this.senderUserId = senderUserId; }
    public String getSenderName() { return senderName; }
    public void setSenderName(String senderName) { this.senderName = senderName; }
    public String getSenderRoleLabel() { return senderRoleLabel; }
    public void setSenderRoleLabel(String senderRoleLabel) { this.senderRoleLabel = senderRoleLabel; }
    public String getMessageText() { return messageText; }
    public void setMessageText(String messageText) { this.messageText = messageText; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
