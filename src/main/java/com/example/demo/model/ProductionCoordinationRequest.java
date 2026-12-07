package com.example.demo.model;

import in.sp.main.entity.CastingCompany;
import in.sp.main.entity.CastingProject;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Production & Event coordination request sent by a Casting Company to an Event Manager.
 */
@Entity
@Table(name = "production_coordination_requests")
public class ProductionCoordinationRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String requestCode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id", nullable = false)
    private CastingProject project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id", nullable = false)
    private CastingCompany company;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_manager_user_id", nullable = false)
    private UserAccount eventManager;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hosted_event_id")
    private Event hostedEvent;

    @Column(nullable = false, length = 80)
    private String requestType = "Shooting Arrangement"; // Shooting Arrangement, Venue Arrangement, Production Meeting, Full Event Support

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String projectDetailsSnapshot;

    @Column(columnDefinition = "TEXT")
    private String requirements;

    private LocalDate shootingStartDate;
    private LocalDate shootingEndDate;

    @Column(length = 40)
    private String locationType; // EVENT_OWN_LOCATION, OUR_LAND

    @Column(length = 180)
    private String location;

    @Column(length = 500)
    private String venueRequirements;

    private LocalDateTime meetingScheduledAt;

    @Column(length = 300)
    private String meetingLinkOrPlace;

    @Column(columnDefinition = "TEXT")
    private String sharedDocumentsJson;

    @Column(nullable = false, length = 30)
    private String status = "PENDING"; // PENDING, ACCEPTED, IN_PROGRESS, REJECTED, COMPLETED

    @Column(length = 1000)
    private String managerResponseNote;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime acceptedAt;

    private LocalDateTime completedAt;

    private Boolean autoCompleted = Boolean.FALSE;

    private LocalDateTime updatedAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getRequestCode() { return requestCode; }
    public void setRequestCode(String requestCode) { this.requestCode = requestCode; }

    public CastingProject getProject() { return project; }
    public void setProject(CastingProject project) { this.project = project; }

    public CastingCompany getCompany() { return company; }
    public void setCompany(CastingCompany company) { this.company = company; }

    public UserAccount getEventManager() { return eventManager; }
    public void setEventManager(UserAccount eventManager) { this.eventManager = eventManager; }

    public Event getHostedEvent() { return hostedEvent; }
    public void setHostedEvent(Event hostedEvent) { this.hostedEvent = hostedEvent; }

    public String getRequestType() { return requestType; }
    public void setRequestType(String requestType) { this.requestType = requestType; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getProjectDetailsSnapshot() { return projectDetailsSnapshot; }
    public void setProjectDetailsSnapshot(String projectDetailsSnapshot) { this.projectDetailsSnapshot = projectDetailsSnapshot; }

    public String getRequirements() { return requirements; }
    public void setRequirements(String requirements) { this.requirements = requirements; }

    public LocalDate getShootingStartDate() { return shootingStartDate; }
    public void setShootingStartDate(LocalDate shootingStartDate) { this.shootingStartDate = shootingStartDate; }

    public LocalDate getShootingEndDate() { return shootingEndDate; }
    public void setShootingEndDate(LocalDate shootingEndDate) { this.shootingEndDate = shootingEndDate; }

    public String getLocationType() { return locationType; }
    public void setLocationType(String locationType) { this.locationType = locationType; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getVenueRequirements() { return venueRequirements; }
    public void setVenueRequirements(String venueRequirements) { this.venueRequirements = venueRequirements; }

    public LocalDateTime getMeetingScheduledAt() { return meetingScheduledAt; }
    public void setMeetingScheduledAt(LocalDateTime meetingScheduledAt) { this.meetingScheduledAt = meetingScheduledAt; }

    public String getMeetingLinkOrPlace() { return meetingLinkOrPlace; }
    public void setMeetingLinkOrPlace(String meetingLinkOrPlace) { this.meetingLinkOrPlace = meetingLinkOrPlace; }

    public String getSharedDocumentsJson() { return sharedDocumentsJson; }
    public void setSharedDocumentsJson(String sharedDocumentsJson) { this.sharedDocumentsJson = sharedDocumentsJson; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getManagerResponseNote() { return managerResponseNote; }
    public void setManagerResponseNote(String managerResponseNote) { this.managerResponseNote = managerResponseNote; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getAcceptedAt() { return acceptedAt; }
    public void setAcceptedAt(LocalDateTime acceptedAt) { this.acceptedAt = acceptedAt; }

    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }

    public Boolean getAutoCompleted() { return autoCompleted; }
    public void setAutoCompleted(Boolean autoCompleted) { this.autoCompleted = autoCompleted; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
