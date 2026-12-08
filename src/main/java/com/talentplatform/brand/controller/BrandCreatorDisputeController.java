package com.talentplatform.brand.controller;

import com.example.demo.model.UserAccount;
import com.example.demo.model.UserRole;
import com.example.demo.service.SessionAuthService;
import com.talentplatform.brand.service.BrandCreatorDisputeService;
import com.talentplatform.brand.service.WorkspaceAccessService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
public class BrandCreatorDisputeController {

    private final BrandCreatorDisputeService disputeService;
    private final WorkspaceAccessService accessService;
    private final SessionAuthService sessionAuthService;

    public BrandCreatorDisputeController(
            BrandCreatorDisputeService disputeService,
            WorkspaceAccessService accessService,
            SessionAuthService sessionAuthService
    ) {
        this.disputeService = disputeService;
        this.accessService = accessService;
        this.sessionAuthService = sessionAuthService;
    }

    // ==================== BRAND ENDPOINTS ====================

    @GetMapping("/api/v1/brand/{brandId}/disputes")
    public List<Map<String, Object>> listForBrand(@PathVariable("brandId") Long brandId, HttpServletRequest request) {
        accessService.requireAccess(request, brandId);
        return disputeService.listForBrand(brandId);
    }

    @PostMapping(value = "/api/v1/brand/{brandId}/disputes", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> submitForBrandMultipart(
            @PathVariable("brandId") Long brandId,
            @RequestParam(required = false) Long contractId,
            @RequestParam(required = false) Long campaignId,
            @RequestParam(required = false) Long directContractId,
            @RequestParam("reason") String reason,
            @RequestParam("description") String description,
            @RequestParam(value = "files", required = false) MultipartFile[] files,
            HttpServletRequest request
    ) {
        var member = accessService.requireAccess(request, brandId);
        return disputeService.submitByBrand(brandId, member.user(), contractId, campaignId, directContractId, reason, description, files);
    }

    @PostMapping(value = "/api/v1/brand/{brandId}/disputes", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> submitForBrandJson(
            @PathVariable("brandId") Long brandId,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        var member = accessService.requireAccess(request, brandId);
        return disputeService.submitByBrand(
                brandId,
                member.user(),
                parseLong(body.get("contractId")),
                parseLong(body.get("campaignId")),
                parseLong(body.get("directContractId")),
                str(body.get("reason")),
                str(body.get("description")),
                null
        );
    }

    // ==================== PROFESSIONAL ENDPOINTS ====================

    @GetMapping("/api/professional/disputes")
    public List<Map<String, Object>> listForProfessional(HttpServletRequest request) {
        UserAccount user = sessionAuthService.requireUser(request, UserRole.ACTOR, UserRole.INFLUENCER);
        return disputeService.listForProfessional(user);
    }

    @PostMapping(value = "/api/professional/disputes", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> submitForProfessionalMultipart(
            @RequestParam(required = false) Long contractId,
            @RequestParam(required = false) Long campaignId,
            @RequestParam(required = false) Long directContractId,
            @RequestParam("reason") String reason,
            @RequestParam("description") String description,
            @RequestParam(value = "files", required = false) MultipartFile[] files,
            HttpServletRequest request
    ) {
        UserAccount user = sessionAuthService.requireUser(request, UserRole.ACTOR, UserRole.INFLUENCER);
        return disputeService.submitByProfessional(user, contractId, campaignId, directContractId, reason, description, files);
    }

    @PostMapping(value = "/api/professional/disputes", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> submitForProfessionalJson(
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        UserAccount user = sessionAuthService.requireUser(request, UserRole.ACTOR, UserRole.INFLUENCER);
        return disputeService.submitByProfessional(
                user,
                parseLong(body.get("contractId")),
                parseLong(body.get("campaignId")),
                parseLong(body.get("directContractId")),
                str(body.get("reason")),
                str(body.get("description")),
                null
        );
    }

    // ==================== PLATFORM HUB & ADMIN MEDIATION ENDPOINTS ====================

    @GetMapping("/api/platform/disputes")
    public List<Map<String, Object>> listForPlatformHub(
            @RequestParam(required = false) String status,
            HttpServletRequest request
    ) {
        UserAccount user = sessionAuthService.requireUser(request);
        return disputeService.listForPlatformHub(user, status);
    }

    @GetMapping("/api/platform/disputes/{disputeId}")
    public Map<String, Object> getDisputeDetail(@PathVariable("disputeId") Long disputeId, HttpServletRequest request) {
        UserAccount user = sessionAuthService.requireUser(request);
        return disputeService.getForViewer(disputeId, user);
    }

    @PostMapping("/api/platform/disputes/{disputeId}/messages")
    public Map<String, Object> postPlatformMediationMessage(
            @PathVariable("disputeId") Long disputeId,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        UserAccount user = sessionAuthService.requireUser(request);
        return disputeService.postMediationMessage(
                user, disputeId, str(body.get("message")), str(body.get("targetAudience")));
    }

    @GetMapping("/api/admin/disputes")
    public List<Map<String, Object>> listForAdmin(
            @RequestParam(required = false) String status,
            HttpServletRequest request
    ) {
        sessionAuthService.requireUser(request, UserRole.ADMIN);
        return disputeService.listForAdmin(status);
    }

    @PostMapping("/api/admin/disputes/{disputeId}/under-review")
    public Map<String, Object> markUnderReview(
            @PathVariable("disputeId") Long disputeId,
            @RequestBody(required = false) Map<String, Object> body,
            HttpServletRequest request
    ) {
        UserAccount admin = sessionAuthService.requireUser(request, UserRole.ADMIN);
        return disputeService.markUnderReview(admin, disputeId, body != null ? str(body.get("note")) : "");
    }

    @PostMapping("/api/admin/disputes/{disputeId}/resolve")
    public Map<String, Object> resolveDispute(
            @PathVariable("disputeId") Long disputeId,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        UserAccount admin = sessionAuthService.requireUser(request, UserRole.ADMIN);
        return disputeService.resolveDispute(
                admin,
                disputeId,
                str(body.get("resolutionOutcome")),
                str(body.get("resolutionNotes")),
                parseInt(body.get("brandPct")),
                parseInt(body.get("creatorPct")),
                str(body.get("extendedEndDate"))
        );
    }

    private static Long parseLong(Object o) {
        if (o == null || String.valueOf(o).isBlank()) return null;
        return Long.valueOf(String.valueOf(o).trim());
    }

    private static Integer parseInt(Object o) {
        if (o == null || String.valueOf(o).isBlank()) return null;
        return Integer.valueOf(String.valueOf(o).trim());
    }

    private static String str(Object o) {
        return o == null ? "" : String.valueOf(o);
    }
}
