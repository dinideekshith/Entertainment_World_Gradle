package in.sp.main.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "production_daily_updates")
public class ProductionDailyUpdate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id", nullable = false)
    private CastingProject project;

    @Column(nullable = false)
    private Long companyId;

    @Column(nullable = false)
    private LocalDate updateDate = LocalDate.now();

    @Column(length = 300)
    private String scenesCompleted;

    @Column(length = 200)
    private String crewAttendance;

    @Column(length = 500)
    private String artistAvailabilityNotes;

    private int completionPercent = 0;

    @Column(columnDefinition = "TEXT")
    private String summaryNotes;

    @Column(columnDefinition = "TEXT")
    private String issuesOrBlockers;

    @Column(length = 150)
    private String createdBy;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public CastingProject getProject() { return project; }
    public void setProject(CastingProject project) { this.project = project; }

    public Long getCompanyId() { return companyId; }
    public void setCompanyId(Long companyId) { this.companyId = companyId; }

    public LocalDate getUpdateDate() { return updateDate; }
    public void setUpdateDate(LocalDate updateDate) { this.updateDate = updateDate; }

    public String getScenesCompleted() { return scenesCompleted; }
    public void setScenesCompleted(String scenesCompleted) { this.scenesCompleted = scenesCompleted; }

    public String getCrewAttendance() { return crewAttendance; }
    public void setCrewAttendance(String crewAttendance) { this.crewAttendance = crewAttendance; }

    public String getArtistAvailabilityNotes() { return artistAvailabilityNotes; }
    public void setArtistAvailabilityNotes(String artistAvailabilityNotes) { this.artistAvailabilityNotes = artistAvailabilityNotes; }

    public int getCompletionPercent() { return completionPercent; }
    public void setCompletionPercent(int completionPercent) { this.completionPercent = completionPercent; }

    public String getSummaryNotes() { return summaryNotes; }
    public void setSummaryNotes(String summaryNotes) { this.summaryNotes = summaryNotes; }

    public String getIssuesOrBlockers() { return issuesOrBlockers; }
    public void setIssuesOrBlockers(String issuesOrBlockers) { this.issuesOrBlockers = issuesOrBlockers; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
