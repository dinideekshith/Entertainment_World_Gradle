package com.example.demo.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "platform_contracts", indexes = {
        @Index(name = "idx_contract_parties", columnList = "first_party_id,second_party_id"),
        @Index(name = "idx_contract_module", columnList = "related_module,related_record_id")
})
public class PlatformContract {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "contract_number", nullable = false, unique = true, length = 40)
    private String contractNumber;

    @Column(name = "contract_type", nullable = false, length = 50)
    private String contractType; // EVENT_PROFESSIONAL, VENUE_BOOKING, CATEGORY_VENDOR, CASTING_ARTIST, BRAND_COLLABORATION

    @Column(name = "related_module", nullable = false, length = 50)
    private String relatedModule;

    @Column(name = "related_record_id", nullable = false)
    private Long relatedRecordId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "first_party_id", nullable = false)
    private UserAccount firstParty;

    @ManyToOne(optional = false)
    @JoinColumn(name = "second_party_id", nullable = false)
    private UserAccount secondParty;

    @Column(name = "service_details", nullable = false, length = 1000)
    private String serviceDetails;

    @Column(name = "agreed_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal agreedAmount = BigDecimal.ZERO;

    private LocalDate startDate;
    private LocalDate endDate;

    @Column(name = "terms_and_conditions", length = 2000)
    private String termsAndConditions;

    @Column(name = "contract_status", nullable = false, length = 24)
    private String contractStatus = "DRAFT"; // DRAFT, SENT, ACCEPTED, ACTIVE, COMPLETED, CANCELLED

    private boolean acceptedByFirstParty = false;
    private boolean acceptedBySecondParty = false;
    private LocalDateTime acceptedAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public PlatformContract() {
    }

    public Long getId() { return id; }
    public String getContractNumber() { return contractNumber; }
    public void setContractNumber(String contractNumber) { this.contractNumber = contractNumber; }
    public String getContractType() { return contractType; }
    public void setContractType(String contractType) { this.contractType = contractType; }
    public String getRelatedModule() { return relatedModule; }
    public void setRelatedModule(String relatedModule) { this.relatedModule = relatedModule; }
    public Long getRelatedRecordId() { return relatedRecordId; }
    public void setRelatedRecordId(Long relatedRecordId) { this.relatedRecordId = relatedRecordId; }
    public UserAccount getFirstParty() { return firstParty; }
    public void setFirstParty(UserAccount firstParty) { this.firstParty = firstParty; }
    public UserAccount getSecondParty() { return secondParty; }
    public void setSecondParty(UserAccount secondParty) { this.secondParty = secondParty; }
    public String getServiceDetails() { return serviceDetails; }
    public void setServiceDetails(String serviceDetails) { this.serviceDetails = serviceDetails; }
    public BigDecimal getAgreedAmount() { return agreedAmount; }
    public void setAgreedAmount(BigDecimal agreedAmount) { this.agreedAmount = agreedAmount; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public String getTermsAndConditions() { return termsAndConditions; }
    public void setTermsAndConditions(String termsAndConditions) { this.termsAndConditions = termsAndConditions; }
    public String getContractStatus() { return contractStatus; }
    public void setContractStatus(String contractStatus) { this.contractStatus = contractStatus; }
    public boolean isAcceptedByFirstParty() { return acceptedByFirstParty; }
    public void setAcceptedByFirstParty(boolean acceptedByFirstParty) { this.acceptedByFirstParty = acceptedByFirstParty; }
    public boolean isAcceptedBySecondParty() { return acceptedBySecondParty; }
    public void setAcceptedBySecondParty(boolean acceptedBySecondParty) { this.acceptedBySecondParty = acceptedBySecondParty; }
    public LocalDateTime getAcceptedAt() { return acceptedAt; }
    public void setAcceptedAt(LocalDateTime acceptedAt) { this.acceptedAt = acceptedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
