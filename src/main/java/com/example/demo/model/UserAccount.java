package com.example.demo.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
    name = "user_accounts",
    uniqueConstraints = @UniqueConstraint(columnNames = {"email", "role"})
)
public class UserAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32, columnDefinition = "VARCHAR(32)")
    private UserRole role;

    // Professional profile fields
    @Column(length = 60)
    private String professionalCategory;

    private Integer actingStartAge;

    @Column(length = 20)
    private String dateOfBirth;

    @Column(length = 60)
    private String experienceCategory;

    @Column(length = 30)
    private String gender;

    @Column(length = 255)
    private String profilePhotoFileName;

    @Column(length = 30)
    private String phone;

    @Column(length = 80)
    private String city;

    @Column(length = 500)
    private String shippingAddress;

    @Column(length = 20)
    private String shippingPinCode;

    @Column(length = 500)
    private String portfolioOrBio;

    // Document verification fields (Vendors / Event Management, Casting Productions, Brand Promotions)
    @Column(length = 150)
    private String organizationName;

    @Column(length = 100)
    private String documentType;

    @Column(length = 100)
    private String documentNumber;

    @Column(length = 255)
    private String documentFileName;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private VerificationStatus verificationStatus;

    private Boolean suspended = false;

    private Boolean publicProfile = true;

    private Boolean emailAlerts = true;

    private Boolean auditionReminders = true;

    @Column(length = 40)
    private String availabilityLabel = "Available Now";

    private Boolean emailVerified = false;
    private java.time.LocalDateTime emailVerifiedAt;

    @Column(length = 500)
    private String rejectionReason;

    private java.time.LocalDateTime verifiedAt;

    @Column(length = 120)
    private String verifiedBy;

    private java.time.LocalDateTime createdAt;

    @Column(unique = true, length = 32)
    private String referralCode;

    @Column(length = 32)
    private String referredByCode;

    private Integer referralCount = 0;

    @jakarta.persistence.PrePersist
    public void ensureReferralCodeOnPersist() {
        if (this.referralCode == null || this.referralCode.isBlank()) {
            this.referralCode = generateReferralCode();
        }
        if (this.referralCount == null) {
            this.referralCount = 0;
        }
    }

    public static String generateReferralCode() {
        return "EW-" + java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase(java.util.Locale.ROOT);
    }

    protected UserAccount() {
    }

    public UserAccount(String fullName, String email, String password, UserRole role) {
        this.fullName = fullName;
        this.email = email;
        this.password = password;
        this.role = role;
        this.verificationStatus = VerificationStatus.APPROVED;
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public UserRole getRole() {
        return role;
    }

    public String getProfessionalCategory() {
        return professionalCategory;
    }

    public void setProfessionalCategory(String professionalCategory) {
        this.professionalCategory = professionalCategory;
    }

    public Integer getActingStartAge() {
        return actingStartAge;
    }

    public void setActingStartAge(Integer actingStartAge) {
        this.actingStartAge = actingStartAge;
    }

    public String getDateOfBirth() {
        return dateOfBirth;
    }

    public void setDateOfBirth(String dateOfBirth) {
        this.dateOfBirth = dateOfBirth;
    }

    public String getExperienceCategory() {
        return experienceCategory;
    }

    public void setExperienceCategory(String experienceCategory) {
        this.experienceCategory = experienceCategory;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public String getProfilePhotoFileName() {
        return profilePhotoFileName;
    }

    public void setProfilePhotoFileName(String profilePhotoFileName) {
        this.profilePhotoFileName = profilePhotoFileName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getShippingAddress() {
        return shippingAddress;
    }

    public void setShippingAddress(String shippingAddress) {
        this.shippingAddress = shippingAddress;
    }

    public String getShippingPinCode() {
        return shippingPinCode;
    }

    public void setShippingPinCode(String shippingPinCode) {
        this.shippingPinCode = shippingPinCode;
    }

    public String getPortfolioOrBio() {
        return portfolioOrBio;
    }

    public void setPortfolioOrBio(String portfolioOrBio) {
        this.portfolioOrBio = portfolioOrBio;
    }

    public String getOrganizationName() {
        return organizationName;
    }

    public void setOrganizationName(String organizationName) {
        this.organizationName = organizationName;
    }

    public String getDocumentType() {
        return documentType;
    }

    public void setDocumentType(String documentType) {
        this.documentType = documentType;
    }

    public String getDocumentNumber() {
        return documentNumber;
    }

    public void setDocumentNumber(String documentNumber) {
        this.documentNumber = documentNumber;
    }

    public String getDocumentFileName() {
        return documentFileName;
    }

    public void setDocumentFileName(String documentFileName) {
        this.documentFileName = documentFileName;
    }

    public VerificationStatus getVerificationStatus() {
        return verificationStatus;
    }

    public void setVerificationStatus(VerificationStatus verificationStatus) {
        this.verificationStatus = verificationStatus;
    }

    public boolean isSuspended() {
        return Boolean.TRUE.equals(suspended);
    }

    public void setSuspended(boolean suspended) {
        this.suspended = suspended;
    }

    public boolean isPublicProfile() {
        return !Boolean.FALSE.equals(publicProfile);
    }

    public void setPublicProfile(boolean publicProfile) {
        this.publicProfile = publicProfile;
    }

    public boolean isEmailAlerts() {
        return !Boolean.FALSE.equals(emailAlerts);
    }

    public void setEmailAlerts(boolean emailAlerts) {
        this.emailAlerts = emailAlerts;
    }

    public boolean isAuditionReminders() {
        return !Boolean.FALSE.equals(auditionReminders);
    }

    public void setAuditionReminders(boolean auditionReminders) {
        this.auditionReminders = auditionReminders;
    }

    public String getAvailabilityLabel() {
        return availabilityLabel == null || availabilityLabel.isBlank() ? "Available Now" : availabilityLabel;
    }

    public void setAvailabilityLabel(String availabilityLabel) {
        this.availabilityLabel = availabilityLabel;
    }

    public boolean isEmailVerified() { return Boolean.TRUE.equals(emailVerified); }
    public void setEmailVerified(boolean emailVerified) { this.emailVerified = emailVerified; }
    public java.time.LocalDateTime getEmailVerifiedAt() { return emailVerifiedAt; }
    public void setEmailVerifiedAt(java.time.LocalDateTime emailVerifiedAt) { this.emailVerifiedAt = emailVerifiedAt; }
    public String getRejectionReason() { return rejectionReason; }
    public void setRejectionReason(String rejectionReason) { this.rejectionReason = rejectionReason; }
    public java.time.LocalDateTime getVerifiedAt() { return verifiedAt; }
    public void setVerifiedAt(java.time.LocalDateTime verifiedAt) { this.verifiedAt = verifiedAt; }
    public String getVerifiedBy() { return verifiedBy; }
    public void setVerifiedBy(String verifiedBy) { this.verifiedBy = verifiedBy; }
    public java.time.LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(java.time.LocalDateTime createdAt) { this.createdAt = createdAt; }
    public String getReferralCode() { return referralCode; }
    public void setReferralCode(String referralCode) { this.referralCode = referralCode; }
    public String getReferredByCode() { return referredByCode; }
    public void setReferredByCode(String referredByCode) { this.referredByCode = referredByCode; }
    public int getReferralCount() { return referralCount == null ? 0 : referralCount; }
    public void setReferralCount(Integer referralCount) { this.referralCount = referralCount == null ? 0 : referralCount; }
}
