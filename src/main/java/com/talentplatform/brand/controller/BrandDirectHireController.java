package com.talentplatform.brand.controller;

import com.talentplatform.brand.dto.DirectHireDtos.*;
import com.talentplatform.brand.enums.SlotApplicationStatus;
import com.talentplatform.brand.model.*;
import com.talentplatform.brand.repository.CampaignRepository;
import com.talentplatform.brand.service.BrandDirectHireService;
import com.talentplatform.brand.service.SubscriptionGuardService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/brand/direct-hire")
@CrossOrigin(origins = "*")
public class BrandDirectHireController {

    private final BrandDirectHireService directHireService;
    private final CampaignRepository campaignRepository;
    private final SubscriptionGuardService subscriptionGuard;

    public BrandDirectHireController(BrandDirectHireService directHireService, CampaignRepository campaignRepository, SubscriptionGuardService subscriptionGuard) {
        this.directHireService = directHireService;
        this.campaignRepository = campaignRepository;
        this.subscriptionGuard = subscriptionGuard;
    }

    // 1. Multi-Slot Campaign Creation & Listing
    @PostMapping("/brands/{brandId}/campaigns")
    public ResponseEntity<Campaign> createCampaign(
            @PathVariable Long brandId,
            @RequestBody CreateMultiSlotCampaignRequest request) {
        subscriptionGuard.requireCampaignSlot(brandId);
        return ResponseEntity.ok(directHireService.createMultiSlotCampaign(brandId, request));
    }

    @GetMapping("/brands/{brandId}/campaigns")
    public ResponseEntity<List<Campaign>> listBrandCampaigns(@PathVariable Long brandId) {
        return ResponseEntity.ok(campaignRepository.findByBrandId(brandId));
    }

    @GetMapping("/campaigns/{campaignId}/overview")
    public ResponseEntity<Map<String, Object>> getCampaignOverview(@PathVariable Long campaignId) {
        return ResponseEntity.ok(directHireService.getCampaignOverview(campaignId));
    }

    // 2. Role Slots Management
    @PostMapping("/campaigns/{campaignId}/slots")
    public ResponseEntity<RoleSlot> addRoleSlot(
            @PathVariable Long campaignId,
            @RequestBody RoleSlotItemDto slotDto) {
        return ResponseEntity.ok(directHireService.addRoleSlotToCampaign(campaignId, slotDto));
    }

    @GetMapping("/campaigns/{campaignId}/slots")
    public ResponseEntity<List<RoleSlot>> getCampaignSlots(@PathVariable Long campaignId) {
        return ResponseEntity.ok(directHireService.getCampaignSlots(campaignId));
    }

    // 3. Application & Shortlisting Engine
    @PostMapping("/slots/{slotId}/apply")
    public ResponseEntity<SlotApplication> applyToSlot(
            @PathVariable Long slotId,
            @RequestBody ApplicationSubmissionDto appDto) {
        return ResponseEntity.ok(directHireService.applyToRoleSlot(slotId, appDto));
    }

    @GetMapping("/slots/{slotId}/applications")
    public ResponseEntity<List<SlotApplication>> getSlotApplications(@PathVariable Long slotId) {
        return ResponseEntity.ok(directHireService.getSlotApplications(slotId));
    }

    @PutMapping("/applications/{applicationId}/status")
    public ResponseEntity<SlotApplication> updateStatus(
            @PathVariable Long applicationId,
            @RequestParam SlotApplicationStatus status) {
        return ResponseEntity.ok(directHireService.updateApplicationStatus(applicationId, status));
    }

    // STATE TRANSITION 1: Send Offer to Professional
    @PostMapping("/applications/{applicationId}/send-offer")
    public ResponseEntity<DirectContract> sendOffer(@PathVariable Long applicationId) {
        return ResponseEntity.ok(directHireService.sendOfferToProfessional(applicationId));
    }

    // Professional accepts offer
    @PostMapping("/applications/{applicationId}/accept-offer")
    public ResponseEntity<DirectContract> acceptOffer(@PathVariable Long applicationId) {
        return ResponseEntity.ok(directHireService.acceptOffer(applicationId));
    }

    // STATE TRANSITION 2: Consolidated Escrow Funding
    @PostMapping("/campaigns/{campaignId}/fund-escrow")
    public ResponseEntity<EscrowPayment> fundEscrow(
            @PathVariable Long campaignId,
            @RequestBody(required = false) PaymentDetailsDto paymentDetails) {
        if (paymentDetails == null) {
            paymentDetails = new PaymentDetailsDto();
        }
        return ResponseEntity.ok(directHireService.fundCampaignEscrow(campaignId, paymentDetails));
    }

    // 4. Workspace Execution & Deliverable Review
    @PutMapping("/campaigns/{campaignId}/workspace")
    public ResponseEntity<Campaign> updateWorkspace(
            @PathVariable Long campaignId,
            @RequestBody WorkspaceCallSheetDto dto) {
        return ResponseEntity.ok(directHireService.updateWorkspaceCallSheet(campaignId, dto));
    }

    @PostMapping("/deliverables")
    public ResponseEntity<Deliverable> submitDeliverable(@RequestBody DeliverableSubmissionDto dto) {
        return ResponseEntity.ok(directHireService.submitDeliverable(dto));
    }

    @PostMapping("/deliverables/{deliverableId}/revision")
    public ResponseEntity<Deliverable> requestRevision(
            @PathVariable Long deliverableId,
            @RequestBody RevisionRequestDto dto) {
        return ResponseEntity.ok(directHireService.requestRevision(deliverableId, dto.getRevisionNotes()));
    }

    // STATE TRANSITION 3: Deliverable Approval & Payout Release
    @PostMapping("/deliverables/{deliverableId}/approve-payout")
    public ResponseEntity<Deliverable> approveAndReleasePayout(@PathVariable Long deliverableId) {
        return ResponseEntity.ok(directHireService.approveDeliverableAndReleasePayout(deliverableId));
    }
}
