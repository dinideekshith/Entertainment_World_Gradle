package com.talentplatform.brand.controller;

import com.talentplatform.brand.dto.DirectHireDtos.*;
import com.talentplatform.brand.enums.SlotApplicationStatus;
import com.talentplatform.brand.enums.WorkspaceRole;
import com.talentplatform.brand.model.*;
import com.talentplatform.brand.repository.CampaignRepository;
import com.talentplatform.brand.repository.DeliverableRepository;
import com.talentplatform.brand.service.BrandDirectHireService;
import com.talentplatform.brand.service.SubscriptionGuardService;
import com.talentplatform.brand.service.WorkspaceAccessService;
import com.talentplatform.brand.service.WorkspaceAuditService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/brand/direct-hire")
@CrossOrigin(origins = "*")
public class BrandDirectHireController {

    private final BrandDirectHireService directHireService;
    private final CampaignRepository campaignRepository;
    private final DeliverableRepository deliverableRepository;
    private final SubscriptionGuardService subscriptionGuard;
    private final WorkspaceAccessService accessService;
    private final WorkspaceAuditService auditService;

    public BrandDirectHireController(BrandDirectHireService directHireService,
                                     CampaignRepository campaignRepository,
                                     DeliverableRepository deliverableRepository,
                                     SubscriptionGuardService subscriptionGuard,
                                     WorkspaceAccessService accessService,
                                     WorkspaceAuditService auditService) {
        this.directHireService = directHireService;
        this.campaignRepository = campaignRepository;
        this.deliverableRepository = deliverableRepository;
        this.subscriptionGuard = subscriptionGuard;
        this.accessService = accessService;
        this.auditService = auditService;
    }

    // 1. Multi-Slot Campaign Creation & Listing
    @PostMapping("/brands/{brandId}/campaigns")
    public ResponseEntity<Campaign> createCampaign(
            @PathVariable("brandId") Long brandId,
            @RequestBody CreateMultiSlotCampaignRequest request,
            HttpServletRequest httpRequest) {
        var membership = accessService.requireModulePermission(httpRequest, brandId, "CAMPAIGN_POST", "edit");
        Campaign created = directHireService.createMultiSlotCampaign(brandId, request);
        auditService.record(brandId, membership.user(), membership.role(), "BRIEF_CREATED", "CAMPAIGN", created.getId(),
                "Created multi-slot campaign '" + created.getTitle() + "'.");
        return ResponseEntity.ok(created);
    }

    @GetMapping("/brands/{brandId}/campaigns")
    public ResponseEntity<List<Campaign>> listBrandCampaigns(@PathVariable("brandId") Long brandId, HttpServletRequest httpRequest) {
        var membership = accessService.requireAccess(httpRequest, brandId);
        return ResponseEntity.ok(accessService.filterCampaignsForMember(membership, campaignRepository.findByBrandId(brandId)));
    }

    @GetMapping("/campaigns/{campaignId}/overview")
    public ResponseEntity<Map<String, Object>> getCampaignOverview(@PathVariable("campaignId") Long campaignId) {
        return ResponseEntity.ok(directHireService.getCampaignOverview(campaignId));
    }

    // 2. Role Slots Management
    @PostMapping("/campaigns/{campaignId}/slots")
    public ResponseEntity<RoleSlot> addRoleSlot(
            @PathVariable("campaignId") Long campaignId,
            @RequestBody RoleSlotItemDto slotDto) {
        return ResponseEntity.ok(directHireService.addRoleSlotToCampaign(campaignId, slotDto));
    }

    @GetMapping("/campaigns/{campaignId}/slots")
    public ResponseEntity<List<RoleSlot>> getCampaignSlots(@PathVariable("campaignId") Long campaignId) {
        return ResponseEntity.ok(directHireService.getCampaignSlots(campaignId));
    }

    // 3. Application & Shortlisting Engine
    @PostMapping("/slots/{slotId}/apply")
    public ResponseEntity<SlotApplication> applyToSlot(
            @PathVariable("slotId") Long slotId,
            @RequestBody ApplicationSubmissionDto appDto) {
        return ResponseEntity.ok(directHireService.applyToRoleSlot(slotId, appDto));
    }

    @GetMapping("/slots/{slotId}/applications")
    public ResponseEntity<List<SlotApplication>> getSlotApplications(@PathVariable("slotId") Long slotId) {
        return ResponseEntity.ok(directHireService.getSlotApplications(slotId));
    }

    @PutMapping("/applications/{applicationId}/status")
    public ResponseEntity<SlotApplication> updateStatus(
            @PathVariable("applicationId") Long applicationId,
            @RequestParam("status") SlotApplicationStatus status) {
        return ResponseEntity.ok(directHireService.updateApplicationStatus(applicationId, status));
    }

    // STATE TRANSITION 1: Send Offer to Professional
    @PostMapping("/applications/{applicationId}/send-offer")
    public ResponseEntity<DirectContract> sendOffer(@PathVariable("applicationId") Long applicationId) {
        return ResponseEntity.ok(directHireService.sendOfferToProfessional(applicationId));
    }

    // Professional accepts offer
    @PostMapping("/applications/{applicationId}/accept-offer")
    public ResponseEntity<DirectContract> acceptOffer(@PathVariable("applicationId") Long applicationId) {
        return ResponseEntity.ok(directHireService.acceptOffer(applicationId));
    }

    // STATE TRANSITION 2: Consolidated Escrow Funding
    @PostMapping("/campaigns/{campaignId}/fund-escrow")
    public ResponseEntity<EscrowPayment> fundEscrow(
            @PathVariable("campaignId") Long campaignId,
            @RequestBody(required = false) PaymentDetailsDto paymentDetails,
            HttpServletRequest httpRequest) {
        Campaign campaign = campaignRepository.findById(campaignId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Campaign not found."));
        accessService.requireAccess(httpRequest, campaign.getBrandId(), WorkspaceRole.ADMIN);
        if (paymentDetails == null) {
            paymentDetails = new PaymentDetailsDto();
        }
        return ResponseEntity.ok(directHireService.fundCampaignEscrow(campaignId, paymentDetails));
    }

    // 4. Workspace Execution & Deliverable Review
    @PutMapping("/campaigns/{campaignId}/workspace")
    public ResponseEntity<Campaign> updateWorkspace(
            @PathVariable("campaignId") Long campaignId,
            @RequestBody WorkspaceCallSheetDto dto) {
        return ResponseEntity.ok(directHireService.updateWorkspaceCallSheet(campaignId, dto));
    }

    @PostMapping("/deliverables")
    public ResponseEntity<Deliverable> submitDeliverable(@RequestBody DeliverableSubmissionDto dto) {
        return ResponseEntity.ok(directHireService.submitDeliverable(dto));
    }

    @PostMapping("/deliverables/{deliverableId}/revision")
    public ResponseEntity<Deliverable> requestRevision(
            @PathVariable("deliverableId") Long deliverableId,
            @RequestBody RevisionRequestDto dto,
            HttpServletRequest httpRequest) {
        Deliverable del = deliverableRepository.findById(deliverableId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Deliverable not found."));
        Campaign campaign = campaignRepository.findById(del.getCampaignId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Campaign not found."));
        accessService.requireAccess(httpRequest, campaign.getBrandId(), WorkspaceRole.APPROVER, WorkspaceRole.EDITOR, WorkspaceRole.ADMIN);
        return ResponseEntity.ok(directHireService.requestRevision(deliverableId, dto.getRevisionNotes()));
    }

    // STATE TRANSITION 3: Deliverable Approval & Payout Release
    @PostMapping("/deliverables/{deliverableId}/approve-payout")
    public ResponseEntity<Deliverable> approveAndReleasePayout(@PathVariable("deliverableId") Long deliverableId, HttpServletRequest httpRequest) {
        Deliverable del = deliverableRepository.findById(deliverableId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Deliverable not found."));
        Campaign campaign = campaignRepository.findById(del.getCampaignId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Campaign not found."));
        var membership = accessService.requireAccess(httpRequest, campaign.getBrandId(), WorkspaceRole.ADMIN);
        Deliverable approved = directHireService.approveDeliverableAndReleasePayout(deliverableId);
        auditService.record(campaign.getBrandId(), membership.user(), membership.role(), "PAYOUT_RELEASED",
                "DELIVERABLE", approved.getId(), "Approved deliverable #" + approved.getId() + " and released Razorpay payout.");
        return ResponseEntity.ok(approved);
    }
}
