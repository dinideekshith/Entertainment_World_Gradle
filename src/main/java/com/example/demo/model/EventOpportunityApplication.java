package com.example.demo.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "event_opportunity_applications", indexes = {
        @Index(name = "idx_eoa_opp", columnList = "opportunity_id"),
        @Index(name = "idx_eoa_org", columnList = "organizer_account_id"),
        @Index(name = "idx_eoa_prof", columnList = "professional_account_id")
})
public class EventOpportunityApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String applicationCode;

    @ManyToOne(optional = false)
    @JoinColumn(name = "opportunity_id", nullable = false)
    private EventOpportunity opportunity;

    @ManyToOne(optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @ManyToOne(optional = false)
    @JoinColumn(name = "organizer_account_id", nullable = false)
    private UserAccount organizer;

    @ManyToOne(optional = false)
    @JoinColumn(name = "professional_account_id", nullable = false)
    private UserAccount professional;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal proposedFee = BigDecimal.ZERO;

    @Column(length = 1200)
    private String pitchMessage;

    @Column(length = 500)
    private String portfolioNote;

    @Column(nullable = false, length = 24)
    private String status = "APPLIED"; // APPLIED, SHORTLISTED, SELECTED, REJECTED, WITHDRAWN

    @Column(length = 800)
    private String organizerNotes;

    private Long linkedBookingId;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public EventOpportunityApplication() {}

    public Long getId() { return id; }
    public String getApplicationCode() { return applicationCode; }
    public void setApplicationCode(String applicationCode) { this.applicationCode = applicationCode; }
    public EventOpportunity getOpportunity() { return opportunity; }
    public void setOpportunity(EventOpportunity opportunity) { this.opportunity = opportunity; }
    public Event getEvent() { return event; }
    public void setEvent(Event event) { this.event = event; }
    public UserAccount getOrganizer() { return organizer; }
    public void setOrganizer(UserAccount organizer) { this.organizer = organizer; }
    public UserAccount getProfessional() { return professional; }
    public void setProfessional(UserAccount professional) { this.professional = professional; }
    public BigDecimal getProposedFee() { return proposedFee; }
    public void setProposedFee(BigDecimal proposedFee) { this.proposedFee = proposedFee; }
    public String getPitchMessage() { return pitchMessage; }
    public void setPitchMessage(String pitchMessage) { this.pitchMessage = pitchMessage; }
    public String getPortfolioNote() { return portfolioNote; }
    public void setPortfolioNote(String portfolioNote) { this.portfolioNote = portfolioNote; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getOrganizerNotes() { return organizerNotes; }
    public void setOrganizerNotes(String organizerNotes) { this.organizerNotes = organizerNotes; }
    public Long getLinkedBookingId() { return linkedBookingId; }
    public void setLinkedBookingId(Long linkedBookingId) { this.linkedBookingId = linkedBookingId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
