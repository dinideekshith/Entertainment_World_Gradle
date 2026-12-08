package com.talentplatform.brand.controller;

import com.example.demo.model.UserAccount;
import com.example.demo.model.UserRole;
import com.example.demo.service.SessionAuthService;
import com.talentplatform.brand.enums.WorkspaceRole;
import com.talentplatform.brand.model.BrandProfessionalContract;
import com.talentplatform.brand.repository.BrandProfessionalContractRepository;
import com.talentplatform.brand.service.ContractDeliverableService;
import com.talentplatform.brand.service.WorkspaceAccessService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
public class ContractDeliverableController {

    private final ContractDeliverableService deliverableService;
    private final BrandProfessionalContractRepository contractRepo;
    private final WorkspaceAccessService accessService;
    private final SessionAuthService sessionAuthService;

    public ContractDeliverableController(
            ContractDeliverableService deliverableService,
            BrandProfessionalContractRepository contractRepo,
            WorkspaceAccessService accessService,
            SessionAuthService sessionAuthService
    ) {
        this.deliverableService = deliverableService;
        this.contractRepo = contractRepo;
        this.accessService = accessService;
        this.sessionAuthService = sessionAuthService;
    }

    // ==================== BRAND ENDPOINTS ====================

    @GetMapping("/api/v1/brand/{brandId}/contracts/{contractId}/deliverables")
    public Map<String, Object> listForBrand(
            @PathVariable("brandId") Long brandId,
            @PathVariable("contractId") Long contractId,
            HttpServletRequest request
    ) {
        accessService.requireAccess(request, brandId);
        BrandProfessionalContract c = contractRepo.findByIdAndBrandId(contractId, brandId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Contract not found."));
        return deliverableService.listForContract(c);
    }

    @PostMapping("/api/v1/brand/{brandId}/contracts/{contractId}/deliverables")
    public Map<String, Object> addDeliverable(
            @PathVariable("brandId") Long brandId,
            @PathVariable("contractId") Long contractId,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        accessService.requireAccess(request, brandId, WorkspaceRole.ADMIN, WorkspaceRole.EDITOR, WorkspaceRole.CAMPAIGN_MANAGER);
        return deliverableService.addDeliverable(brandId, contractId, body);
    }

    @PostMapping("/api/v1/brand/{brandId}/contracts/{contractId}/deliverables/{delivId}/review")
    public Map<String, Object> reviewDeliverable(
            @PathVariable("brandId") Long brandId,
            @PathVariable("contractId") Long contractId,
            @PathVariable("delivId") Long delivId,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        var member = accessService.requireAccess(request, brandId,
                WorkspaceRole.ADMIN, WorkspaceRole.APPROVER, WorkspaceRole.CONTENT_REVIEWER, WorkspaceRole.CAMPAIGN_MANAGER);
        String reviewer = member.user() != null ? member.user().getFullName() : "Brand Reviewer";
        return deliverableService.reviewDeliverableWithRole(brandId, contractId, delivId, reviewer, member.role().name(), body);
    }

    // ==================== PROFESSIONAL ENDPOINTS ====================

    @GetMapping("/api/professional/brand-contracts/{contractId}/deliverables")
    public Map<String, Object> listForProfessional(
            @PathVariable("contractId") Long contractId,
            HttpServletRequest request
    ) {
        UserAccount user = sessionAuthService.requireUser(request, UserRole.ACTOR);
        BrandProfessionalContract c = contractRepo.findById(contractId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Contract not found."));
        boolean matchesId = user.getId() != null && user.getId().equals(c.getProfessionalUserId());
        boolean matchesEmail = user.getEmail() != null && c.getProfessionalEmail() != null
                && user.getEmail().trim().equalsIgnoreCase(c.getProfessionalEmail().trim());
        if (!matchesId && !matchesEmail) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied.");
        }
        return deliverableService.listForContract(c);
    }

    @PostMapping("/api/professional/brand-contracts/{contractId}/deliverables/{delivId}/submit")
    public Map<String, Object> submitDraftJson(
            @PathVariable("contractId") Long contractId,
            @PathVariable("delivId") Long delivId,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        UserAccount user = sessionAuthService.requireUser(request, UserRole.ACTOR);
        String url = body.get("draftMediaUrl") == null ? "" : String.valueOf(body.get("draftMediaUrl"));
        String caption = body.get("captionText") == null ? "" : String.valueOf(body.get("captionText"));
        String notes = body.get("creatorNotes") == null ? "" : String.valueOf(body.get("creatorNotes"));
        return deliverableService.submitDraft(user, contractId, delivId, url, caption, notes, null);
    }

    @PostMapping(value = "/api/professional/brand-contracts/{contractId}/deliverables/{delivId}/submit-upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> submitDraftUpload(
            @PathVariable("contractId") Long contractId,
            @PathVariable("delivId") Long delivId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "captionText", required = false) String caption,
            @RequestParam(value = "creatorNotes", required = false) String notes,
            HttpServletRequest request
    ) {
        UserAccount user = sessionAuthService.requireUser(request, UserRole.ACTOR);
        return deliverableService.submitDraft(user, contractId, delivId, null, caption, notes, file);
    }
}
