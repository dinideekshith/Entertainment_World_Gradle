package com.example.demo.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "event_opportunities", indexes = {
        @Index(name = "idx_eo_org", columnList = "organizer_account_id"),
        @Index(name = "idx_eo_event", columnList = "event_id"),
        @Index(name = "idx_eo_status", columnList = "status")
})
public class EventOpportunity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String opportunityCode;

    @ManyToOne(optional = false)
    @JoinColumn(name = "organizer_account_id", nullable = false)
    private UserAccount organizer;

    @ManyToOne(optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, length = 80)
    private String requiredCategory;

    @Column(length = 400)
    private String requiredSkills;

    @Column(nullable = false, length = 80)
    private String city;

    @Column(length = 300)
    private String locationDetails;

    @Column(nullable = false)
    private LocalDate eventDate;

    @Column(length = 20)
    private String startTime;

    @Column(length = 20)
    private String endTime;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal budgetMin = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal budgetMax = BigDecimal.ZERO;

    @Column(nullable = false)
    private Integer slotsAvailable = 1;

    private LocalDate applicationDeadline;

    @Column(length = 2000)
    private String description;

    @Column(nullable = false, length = 24)
    private String status = "PUBLISHED"; // DRAFT, PUBLISHED, CLOSED, FILLED, CANCELLED

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public EventOpportunity() {}

    public Long getId() { return id; }
    public String getOpportunityCode() { return opportunityCode; }
    public void setOpportunityCode(String opportunityCode) { this.opportunityCode = opportunityCode; }
    public UserAccount getOrganizer() { return organizer; }
    public void setOrganizer(UserAccount organizer) { this.organizer = organizer; }
    public Event getEvent() { return event; }
    public void setEvent(Event event) { this.event = event; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getRequiredCategory() { return requiredCategory; }
    public void setRequiredCategory(String requiredCategory) { this.requiredCategory = requiredCategory; }
    public String getRequiredSkills() { return requiredSkills; }
    public void setRequiredSkills(String requiredSkills) { this.requiredSkills = requiredSkills; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getLocationDetails() { return locationDetails; }
    public void setLocationDetails(String locationDetails) { this.locationDetails = locationDetails; }
    public LocalDate getEventDate() { return eventDate; }
    public void setEventDate(LocalDate eventDate) { this.eventDate = eventDate; }
    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }
    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }
    public BigDecimal getBudgetMin() { return budgetMin; }
    public void setBudgetMin(BigDecimal budgetMin) { this.budgetMin = budgetMin; }
    public BigDecimal getBudgetMax() { return budgetMax; }
    public void setBudgetMax(BigDecimal budgetMax) { this.budgetMax = budgetMax; }
    public Integer getSlotsAvailable() { return slotsAvailable; }
    public void setSlotsAvailable(Integer slotsAvailable) { this.slotsAvailable = slotsAvailable; }
    public LocalDate getApplicationDeadline() { return applicationDeadline; }
    public void setApplicationDeadline(LocalDate applicationDeadline) { this.applicationDeadline = applicationDeadline; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
