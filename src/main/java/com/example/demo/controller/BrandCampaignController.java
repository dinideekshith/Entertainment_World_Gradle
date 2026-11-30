package com.example.demo.controller;

import com.example.demo.model.UserAccount;
import com.example.demo.model.UserRole;
import com.example.demo.service.BrandCampaignService;
import com.example.demo.service.SessionAuthService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
public class BrandCampaignController {

    private final SessionAuthService sessionAuthService;
    private final BrandCampaignService brandCampaignService;

    public BrandCampaignController(
            SessionAuthService sessionAuthService,
            BrandCampaignService brandCampaignService) {
        this.sessionAuthService = sessionAuthService;
        this.brandCampaignService = brandCampaignService;
    }

    // ==================== BRAND PROFILE & CAMPAIGNS ====================

    @GetMapping("/api/v1/brand/profile")
    public Map<String, Object> getProfile(HttpServletRequest request) {
        UserAccount brand = sessionAuthService.requireUser(request, UserRole.BRAND);
        return brandCampaignService.getBrandProfile(brand);
    }

    @PutMapping("/api/v1/brand/profile")
    public Map<String, Object> updateProfile(HttpServletRequest request, @RequestBody Map<String, Object> body) {
        UserAccount brand = sessionAuthService.requireUser(request, UserRole.BRAND);
        return brandCampaignService.updateBrandProfile(brand, body);
    }

    @GetMapping("/api/v1/brand/campaigns")
    public List<Map<String, Object>> listCampaigns(
            HttpServletRequest request,
            @RequestParam(required = false) String status) {
        UserAccount brand = sessionAuthService.requireUser(request, UserRole.BRAND);
        return brandCampaignService.listBrandCampaigns(brand, status);
    }

    @GetMapping("/api/v1/brand/campaigns/{id}")
    public Map<String, Object> getCampaign(HttpServletRequest request, @PathVariable Long id) {
        UserAccount brand = sessionAuthService.requireUser(request, UserRole.BRAND);
        return brandCampaignService.getBrandCampaign(brand, id);
    }

    @PostMapping("/api/v1/brand/campaigns")
    public Map<String, Object> createCampaign(HttpServletRequest request, @RequestBody Map<String, Object> body) {
        UserAccount brand = sessionAuthService.requireUser(request, UserRole.BRAND);
        return brandCampaignService.createCampaign(brand, body);
    }

    @PutMapping("/api/v1/brand/campaigns/{id}")
    public Map<String, Object> updateCampaign(
            HttpServletRequest request,
            @PathVariable Long id,
            @RequestBody Map<String, Object> body) {
        UserAccount brand = sessionAuthService.requireUser(request, UserRole.BRAND);
        return brandCampaignService.updateCampaign(brand, id, body);
    }

    @PatchMapping("/api/v1/brand/campaigns/{id}/status")
    public Map<String, Object> updateCampaignStatus(
            HttpServletRequest request,
            @PathVariable Long id,
            @RequestBody Map<String, Object> body) {
        UserAccount brand = sessionAuthService.requireUser(request, UserRole.BRAND);
        return brandCampaignService.updateCampaignStatus(brand, id, String.valueOf(body.getOrDefault("status", "")));
    }

    // ==================== BRAND DISCOVERY ====================

    @GetMapping("/api/v1/brand/professionals/discover")
    public List<Map<String, Object>> discoverProfessionals(
            HttpServletRequest request,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String experience,
            @RequestParam(required = false) Boolean verifiedOnly) {
        sessionAuthService.requireUser(request, UserRole.BRAND);
        return brandCampaignService.discoverProfessionals(category, city, q, experience, verifiedOnly);
    }

    @GetMapping("/api/v1/brand/vendors/discover")
    public List<Map<String, Object>> discoverVendors(
            HttpServletRequest request,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) BigDecimal maxBudget,
            @RequestParam(required = false) String q) {
        sessionAuthService.requireUser(request, UserRole.BRAND);
        return brandCampaignService.discoverVendors(category, city, maxBudget, q);
    }

    // ==================== BRAND INVITATIONS, APPLICATIONS & PARTICIPANTS ====================

    @GetMapping("/api/v1/brand/invitations")
    public List<Map<String, Object>> listInvitations(
            HttpServletRequest request,
            @RequestParam(required = false) Long campaignId) {
        UserAccount brand = sessionAuthService.requireUser(request, UserRole.BRAND);
        return brandCampaignService.listBrandInvitations(brand, campaignId);
    }

    @PostMapping("/api/v1/brand/campaigns/{id}/invitations")
    public Map<String, Object> sendInvitation(
            HttpServletRequest request,
            @PathVariable Long id,
            @RequestBody Map<String, Object> body) {
        UserAccount brand = sessionAuthService.requireUser(request, UserRole.BRAND);
        return brandCampaignService.sendInvitation(brand, id, body);
    }

    @PostMapping("/api/v1/brand/invitations/{id}/cancel")
    public Map<String, Object> cancelInvitation(HttpServletRequest request, @PathVariable Long id) {
        UserAccount brand = sessionAuthService.requireUser(request, UserRole.BRAND);
        return brandCampaignService.cancelInvitation(brand, id);
    }

    @GetMapping("/api/v1/brand/applications")
    public List<Map<String, Object>> listApplications(
            HttpServletRequest request,
            @RequestParam(required = false) Long campaignId) {
        UserAccount brand = sessionAuthService.requireUser(request, UserRole.BRAND);
        return brandCampaignService.listBrandApplications(brand, campaignId);
    }

    @PatchMapping("/api/v1/brand/applications/{id}/status")
    public Map<String, Object> updateApplicationStatus(
            HttpServletRequest request,
            @PathVariable Long id,
            @RequestBody Map<String, Object> body) {
        UserAccount brand = sessionAuthService.requireUser(request, UserRole.BRAND);
        return brandCampaignService.updateApplicationStatus(brand, id, body);
    }

    @GetMapping("/api/v1/brand/participants")
    public List<Map<String, Object>> listParticipants(
            HttpServletRequest request,
            @RequestParam(required = false) Long campaignId) {
        UserAccount brand = sessionAuthService.requireUser(request, UserRole.BRAND);
        return brandCampaignService.listCampaignParticipants(brand, campaignId);
    }

    // ==================== BRAND DELIVERABLES ====================

    @GetMapping("/api/v1/brand/deliverables")
    public List<Map<String, Object>> listDeliverables(
            HttpServletRequest request,
            @RequestParam(required = false) Long campaignId) {
        UserAccount brand = sessionAuthService.requireUser(request, UserRole.BRAND);
        return brandCampaignService.listBrandDeliverables(brand, campaignId);
    }

    @PostMapping("/api/v1/brand/campaigns/{id}/deliverables")
    public Map<String, Object> assignDeliverable(
            HttpServletRequest request,
            @PathVariable Long id,
            @RequestBody Map<String, Object> body) {
        UserAccount brand = sessionAuthService.requireUser(request, UserRole.BRAND);
        return brandCampaignService.assignDeliverable(brand, id, body);
    }

    @PatchMapping("/api/v1/brand/deliverables/{id}/review")
    public Map<String, Object> reviewDeliverable(
            HttpServletRequest request,
            @PathVariable Long id,
            @RequestBody Map<String, Object> body) {
        UserAccount brand = sessionAuthService.requireUser(request, UserRole.BRAND);
        return brandCampaignService.reviewDeliverable(brand, id, body);
    }

    @GetMapping("/api/v1/brand/deliverables/{id}/history")
    public List<Map<String, Object>> brandDeliverableHistory(HttpServletRequest request, @PathVariable Long id) {
        UserAccount brand = sessionAuthService.requireUser(request, UserRole.BRAND);
        return brandCampaignService.listDeliverableHistory(brand, id);
    }

    // ==================== BRAND VENDOR ENQUIRIES, QUOTATIONS & BOOKINGS ====================

    @PostMapping("/api/v1/brand/vendors/{vendorId}/enquiries")
    public Map<String, Object> sendVendorEnquiry(
            HttpServletRequest request,
            @PathVariable Long vendorId,
            @RequestBody Map<String, Object> body) {
        UserAccount brand = sessionAuthService.requireUser(request, UserRole.BRAND);
        return brandCampaignService.sendVendorEnquiry(brand, vendorId, body);
    }

    @GetMapping("/api/v1/brand/vendors/bookings")
    public List<Map<String, Object>> listVendorBookings(HttpServletRequest request) {
        UserAccount brand = sessionAuthService.requireUser(request, UserRole.BRAND);
        return brandCampaignService.listBrandVendorBookings(brand);
    }

    @GetMapping("/api/v1/brand/vendors/quotations")
    public List<Map<String, Object>> listVendorQuotations(HttpServletRequest request) {
        UserAccount brand = sessionAuthService.requireUser(request, UserRole.BRAND);
        return brandCampaignService.listBrandVendorQuotations(brand);
    }

    @PostMapping("/api/v1/brand/vendors/quotations/{id}/respond")
    public Map<String, Object> respondToVendorQuotation(
            HttpServletRequest request,
            @PathVariable Long id,
            @RequestBody Map<String, Object> body) {
        UserAccount brand = sessionAuthService.requireUser(request, UserRole.BRAND);
        return brandCampaignService.respondToVendorQuotation(
                brand, id, String.valueOf(body.getOrDefault("action", "")), String.valueOf(body.getOrDefault("note", "")));
    }

    // ==================== BRAND CONTRACTS, PAYMENTS, REPORTS & NOTIFICATIONS ====================

    @GetMapping("/api/v1/brand/contracts")
    public List<Map<String, Object>> listContracts(HttpServletRequest request) {
        UserAccount brand = sessionAuthService.requireUser(request, UserRole.BRAND);
        return brandCampaignService.listBrandContracts(brand);
    }

    @PostMapping("/api/v1/brand/campaigns/{id}/contracts")
    public Map<String, Object> createContract(
            HttpServletRequest request,
            @PathVariable Long id,
            @RequestBody Map<String, Object> body) {
        UserAccount brand = sessionAuthService.requireUser(request, UserRole.BRAND);
        return brandCampaignService.createCampaignContract(brand, id, body);
    }

    @GetMapping("/api/v1/brand/payments")
    public List<Map<String, Object>> listPayments(HttpServletRequest request) {
        UserAccount brand = sessionAuthService.requireUser(request, UserRole.BRAND);
        return brandCampaignService.listBrandPayments(brand);
    }

    @PostMapping("/api/v1/brand/campaigns/{id}/payments")
    public Map<String, Object> createPayment(
            HttpServletRequest request,
            @PathVariable Long id,
            @RequestBody Map<String, Object> body) {
        UserAccount brand = sessionAuthService.requireUser(request, UserRole.BRAND);
        return brandCampaignService.createCampaignPayment(brand, id, body);
    }

    @PatchMapping("/api/v1/brand/payments/{id}/status")
    public Map<String, Object> updatePaymentStatus(
            HttpServletRequest request,
            @PathVariable Long id,
            @RequestBody Map<String, Object> body) {
        UserAccount brand = sessionAuthService.requireUser(request, UserRole.BRAND);
        return brandCampaignService.updateCampaignPaymentStatus(brand, id, body);
    }

    @GetMapping("/api/v1/brand/reports/summary")
    public Map<String, Object> getReportsSummary(HttpServletRequest request) {
        UserAccount brand = sessionAuthService.requireUser(request, UserRole.BRAND);
        return brandCampaignService.getBrandReportsSummary(brand);
    }

    @GetMapping("/api/v1/brand/notifications")
    public List<Map<String, Object>> listNotifications(HttpServletRequest request) {
        UserAccount brand = sessionAuthService.requireUser(request, UserRole.BRAND);
        return brandCampaignService.listBrandNotifications(brand);
    }

    // ==================== PROFESSIONAL / INFLUENCER CAMPAIGN PORTAL ====================

    @GetMapping("/api/professional/campaigns/summary")
    public Map<String, Object> getProfessionalSummary(HttpServletRequest request) {
        UserAccount prof = sessionAuthService.requireUser(request, UserRole.ACTOR);
        return brandCampaignService.getProfessionalCampaignSummary(prof);
    }

    @GetMapping("/api/professional/campaigns/discover")
    public List<Map<String, Object>> discoverPublishedCampaigns(
            HttpServletRequest request,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String q) {
        UserAccount prof = sessionAuthService.requireUser(request, UserRole.ACTOR);
        return brandCampaignService.discoverPublishedCampaigns(prof, category, location, q);
    }

    @PostMapping("/api/professional/campaigns/{id}/apply")
    public Map<String, Object> applyToCampaign(
            HttpServletRequest request,
            @PathVariable Long id,
            @RequestBody Map<String, Object> body) {
        UserAccount prof = sessionAuthService.requireUser(request, UserRole.ACTOR);
        return brandCampaignService.applyToCampaign(prof, id, body);
    }

    @GetMapping("/api/professional/campaigns/applications")
    public List<Map<String, Object>> listProfessionalApplications(HttpServletRequest request) {
        UserAccount prof = sessionAuthService.requireUser(request, UserRole.ACTOR);
        return brandCampaignService.listProfessionalApplications(prof);
    }

    @PostMapping("/api/professional/campaigns/applications/{id}/withdraw")
    public Map<String, Object> withdrawApplication(HttpServletRequest request, @PathVariable Long id) {
        UserAccount prof = sessionAuthService.requireUser(request, UserRole.ACTOR);
        return brandCampaignService.withdrawApplication(prof, id);
    }

    @GetMapping("/api/professional/campaigns/invitations")
    public List<Map<String, Object>> listProfessionalInvitations(HttpServletRequest request) {
        UserAccount prof = sessionAuthService.requireUser(request, UserRole.ACTOR);
        return brandCampaignService.listProfessionalInvitations(prof);
    }

    @PostMapping("/api/professional/campaigns/invitations/{id}/respond")
    public Map<String, Object> respondToInvitation(
            HttpServletRequest request,
            @PathVariable Long id,
            @RequestBody Map<String, Object> body) {
        UserAccount prof = sessionAuthService.requireUser(request, UserRole.ACTOR);
        return brandCampaignService.respondToInvitation(prof, id, body);
    }

    @GetMapping("/api/professional/campaigns/deliverables")
    public List<Map<String, Object>> listProfessionalDeliverables(HttpServletRequest request) {
        UserAccount prof = sessionAuthService.requireUser(request, UserRole.ACTOR);
        return brandCampaignService.listProfessionalDeliverables(prof);
    }

    @PostMapping("/api/professional/campaigns/deliverables/{id}/submit")
    public Map<String, Object> submitDeliverable(
            HttpServletRequest request,
            @PathVariable Long id,
            @RequestBody Map<String, Object> body) {
        UserAccount prof = sessionAuthService.requireUser(request, UserRole.ACTOR);
        return brandCampaignService.submitDeliverable(prof, id, body);
    }

    @GetMapping("/api/professional/campaigns/deliverables/{id}/history")
    public List<Map<String, Object>> professionalDeliverableHistory(HttpServletRequest request, @PathVariable Long id) {
        UserAccount prof = sessionAuthService.requireUser(request, UserRole.ACTOR);
        return brandCampaignService.listDeliverableHistory(prof, id);
    }

    @GetMapping("/api/professional/campaigns/contracts")
    public List<Map<String, Object>> listProfessionalContracts(HttpServletRequest request) {
        UserAccount prof = sessionAuthService.requireUser(request, UserRole.ACTOR);
        return brandCampaignService.listProfessionalCampaignContracts(prof);
    }

    @GetMapping("/api/professional/campaigns/payments")
    public List<Map<String, Object>> listProfessionalPayments(HttpServletRequest request) {
        UserAccount prof = sessionAuthService.requireUser(request, UserRole.ACTOR);
        return brandCampaignService.listProfessionalCampaignPayments(prof);
    }

    @GetMapping("/api/professional/campaigns/notifications")
    public List<Map<String, Object>> listProfessionalNotifications(HttpServletRequest request) {
        UserAccount prof = sessionAuthService.requireUser(request, UserRole.ACTOR);
        return brandCampaignService.listProfessionalCampaignNotifications(prof);
    }
}
