package in.sp.main.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Formal Role Offer sent by a Casting Company to an Actor for a specific ProjectApplication.
 * Once the Actor accepts the offer and signs the associated ArtistContract, the Actor becomes CONFIRMED.
 */
@Entity
@Table(name = "actor_offers", indexes = {
        @Index(name = "idx_ao_company", columnList = "companyId"),
        @Index(name = "idx_ao_artist", columnList = "artistId"),
        @Index(name = "idx_ao_application", columnList = "applicationId")
})
public class ActorOffer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long companyId;

    @Column(nullable = false)
    private Long projectId;

    private Long actingRequirementId;

    @Column(nullable = false, unique = true)
    private Long applicationId;

    @Column(nullable = false)
    private Long artistId;

    @Column(nullable = false, length = 140)
    private String roleName;

    @Column(columnDefinition = "TEXT")
    private String roleDetails;

    @Column(precision = 12, scale = 2)
    private BigDecimal remuneration = BigDecimal.ZERO;

    @Column(length = 40)
    private String remunerationBasis = "Per Project";

    @Column(length = 220)
    private String shootingDates;

    private LocalDate shootingStartDate;

    private LocalDate shootingEndDate;

    @Column(columnDefinition = "TEXT")
    private String selectedShootingDates;

    @Column(columnDefinition = "TEXT")
    private String workingConditions;

    @Column(columnDefinition = "TEXT")
    private String offerMessage;

    @Column(nullable = false, length = 30)
    private String status = "OFFER_SENT"; // OFFER_SENT, OFFER_ACCEPTED, OFFER_DECLINED, CONTRACT_SIGNED, CONFIRMED

    @Column(length = 500)
    private String actorNote;

    private LocalDateTime respondedAt;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime updatedAt = LocalDateTime.now();

    public Long getId() { return id; }
    public Long getCompanyId() { return companyId; }
    public void setCompanyId(Long companyId) { this.companyId = companyId; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public Long getActingRequirementId() { return actingRequirementId; }
    public void setActingRequirementId(Long actingRequirementId) { this.actingRequirementId = actingRequirementId; }
    public Long getApplicationId() { return applicationId; }
    public void setApplicationId(Long applicationId) { this.applicationId = applicationId; }
    public Long getArtistId() { return artistId; }
    public void setArtistId(Long artistId) { this.artistId = artistId; }
    public String getRoleName() { return roleName; }
    public void setRoleName(String roleName) { this.roleName = roleName; }
    public String getRoleDetails() { return roleDetails; }
    public void setRoleDetails(String roleDetails) { this.roleDetails = roleDetails; }
    public BigDecimal getRemuneration() { return remuneration; }
    public void setRemuneration(BigDecimal remuneration) { this.remuneration = remuneration; }
    public String getRemunerationBasis() { return remunerationBasis; }
    public void setRemunerationBasis(String remunerationBasis) { this.remunerationBasis = remunerationBasis; }
    public String getShootingDates() { return shootingDates; }
    public void setShootingDates(String shootingDates) { this.shootingDates = shootingDates; }
    public LocalDate getShootingStartDate() { return shootingStartDate; }
    public void setShootingStartDate(LocalDate shootingStartDate) { this.shootingStartDate = shootingStartDate; }
    public LocalDate getShootingEndDate() { return shootingEndDate; }
    public void setShootingEndDate(LocalDate shootingEndDate) { this.shootingEndDate = shootingEndDate; }
    public String getSelectedShootingDates() { return selectedShootingDates; }
    public void setSelectedShootingDates(String selectedShootingDates) { this.selectedShootingDates = selectedShootingDates; }
    public String getWorkingConditions() { return workingConditions; }
    public void setWorkingConditions(String workingConditions) { this.workingConditions = workingConditions; }
    public String getOfferMessage() { return offerMessage; }
    public void setOfferMessage(String offerMessage) { this.offerMessage = offerMessage; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getActorNote() { return actorNote; }
    public void setActorNote(String actorNote) { this.actorNote = actorNote; }
    public LocalDateTime getRespondedAt() { return respondedAt; }
    public void setRespondedAt(LocalDateTime respondedAt) { this.respondedAt = respondedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
