package com.example.demo.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

@Entity
@Table(name = "investor_profiles", indexes = {
        @Index(name = "idx_inv_user", columnList = "user_account_id", unique = true)
})
public class InvestorProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "user_account_id", nullable = false, unique = true)
    private UserAccount userAccount;

    @Column(nullable = false, length = 150)
    private String investorName;

    @Column(length = 150)
    private String firmName;

    @Column(precision = 15, scale = 2)
    private BigDecimal minTicketSize = BigDecimal.ZERO;

    @Column(precision = 15, scale = 2)
    private BigDecimal maxTicketSize = BigDecimal.ZERO;

    @Column(length = 600)
    private String preferredGenres = "";

    @Column(length = 60)
    private String investmentModel = "Equity"; // Equity, Revenue Share, Co-Production, Debt

    @Column(length = 2000)
    private String bio;

    @Column(length = 80)
    private String city;

    @Column(length = 255)
    private String websiteUrl;

    @Column(nullable = false)
    private boolean verified = false;

    private LocalDateTime updatedAt;

    public InvestorProfile() {}

    public List<String> getPreferredGenresList() {
        if (preferredGenres == null || preferredGenres.isBlank()) {
            return List.of();
        }
        return Arrays.stream(preferredGenres.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .toList();
    }

    public Long getId() { return id; }
    public UserAccount getUserAccount() { return userAccount; }
    public void setUserAccount(UserAccount userAccount) { this.userAccount = userAccount; }
    public String getInvestorName() { return investorName; }
    public void setInvestorName(String investorName) { this.investorName = investorName; }
    public String getFirmName() { return firmName; }
    public void setFirmName(String firmName) { this.firmName = firmName; }
    public BigDecimal getMinTicketSize() { return minTicketSize; }
    public void setMinTicketSize(BigDecimal minTicketSize) { this.minTicketSize = minTicketSize; }
    public BigDecimal getMaxTicketSize() { return maxTicketSize; }
    public void setMaxTicketSize(BigDecimal maxTicketSize) { this.maxTicketSize = maxTicketSize; }
    public String getPreferredGenres() { return preferredGenres; }
    public void setPreferredGenres(String preferredGenres) { this.preferredGenres = preferredGenres; }
    public String getInvestmentModel() { return investmentModel; }
    public void setInvestmentModel(String investmentModel) { this.investmentModel = investmentModel; }
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getWebsiteUrl() { return websiteUrl; }
    public void setWebsiteUrl(String websiteUrl) { this.websiteUrl = websiteUrl; }
    public boolean isVerified() { return verified; }
    public void setVerified(boolean verified) { this.verified = verified; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
