package com.talentplatform.brand.controller;

import com.example.demo.service.BrandPromotionService;
import com.talentplatform.brand.enums.WorkspaceRole;
import com.talentplatform.brand.service.WorkspaceAccessService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/brand/{brandId}/promotions")
public class BrandPromotionController {

    private final WorkspaceAccessService accessService;
    private final BrandPromotionService brandPromotionService;

    public BrandPromotionController(
            WorkspaceAccessService accessService,
            BrandPromotionService brandPromotionService
    ) {
        this.accessService = accessService;
        this.brandPromotionService = brandPromotionService;
    }

    @GetMapping("/creators")
    public List<Map<String, Object>> listCreators(
            @PathVariable("brandId") Long brandId,
            @RequestParam(required = false, defaultValue = "") String q,
            @RequestParam(required = false, defaultValue = "") String niche,
            @RequestParam(required = false, defaultValue = "ALL") String followerTier,
            @RequestParam(required = false, defaultValue = "") String language,
            @RequestParam(required = false, defaultValue = "ALL") String professionalType,
            HttpServletRequest httpRequest
    ) {
        accessService.requireAccess(httpRequest, brandId);
        return brandPromotionService.listCreators(q, niche, followerTier, language, professionalType);
    }

    @GetMapping("/requests")
    public List<Map<String, Object>> listRequests(
            @PathVariable("brandId") Long brandId,
            HttpServletRequest httpRequest
    ) {
        accessService.requireAccess(httpRequest, brandId);
        return brandPromotionService.listBrandRequests(brandId);
    }

    @PostMapping("/requests")
    public ResponseEntity<Map<String, Object>> sendRequest(
            @PathVariable("brandId") Long brandId,
            @RequestBody Map<String, Object> body,
            HttpServletRequest httpRequest
    ) {
        accessService.requireAccess(httpRequest, brandId, WorkspaceRole.EDITOR, WorkspaceRole.CAMPAIGN_MANAGER, WorkspaceRole.ADMIN);
        return ResponseEntity.status(HttpStatus.CREATED).body(brandPromotionService.sendPromotionRequest(brandId, body));
    }

    @PostMapping("/requests/{id}/request-revision")
    public Map<String, Object> requestRevision(
            @PathVariable("brandId") Long brandId,
            @PathVariable("id") Long id,
            @RequestBody(required = false) Map<String, String> body,
            HttpServletRequest httpRequest
    ) {
        accessService.requireAccess(httpRequest, brandId, WorkspaceRole.EDITOR, WorkspaceRole.CAMPAIGN_MANAGER, WorkspaceRole.ADMIN);
        String notes = body != null ? body.getOrDefault("revisionNotes", body.getOrDefault("notes", "")) : "";
        return brandPromotionService.requestRevision(brandId, id, notes);
    }

    @PostMapping("/requests/{id}/approve-release")
    public Map<String, Object> approveAndRelease(
            @PathVariable("brandId") Long brandId,
            @PathVariable("id") Long id,
            @RequestBody(required = false) Map<String, Object> body,
            HttpServletRequest httpRequest
    ) {
        accessService.requireAccess(httpRequest, brandId, WorkspaceRole.EDITOR, WorkspaceRole.CAMPAIGN_MANAGER, WorkspaceRole.ADMIN);
        return brandPromotionService.approveAndReleasePayment(brandId, id, body != null ? body : Map.of());
    }

    @PostMapping("/requests/{id}/complete")
    public Map<String, Object> complete(
            @PathVariable("brandId") Long brandId,
            @PathVariable("id") Long id,
            @RequestBody(required = false) Map<String, Object> body,
            HttpServletRequest httpRequest
    ) {
        accessService.requireAccess(httpRequest, brandId, WorkspaceRole.EDITOR, WorkspaceRole.CAMPAIGN_MANAGER, WorkspaceRole.ADMIN);
        return brandPromotionService.logReachAndComplete(brandId, id, body != null ? body : Map.of());
    }
}
