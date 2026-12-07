package com.talentplatform.brand.service;

import com.talentplatform.brand.dto.DirectHireDtos.*;
import com.talentplatform.brand.enums.*;
import com.talentplatform.brand.model.*;
import com.talentplatform.brand.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

@Service
@Transactional
public class BrandDirectHireService {

    private final CampaignRepository campaignRepository;
    private final RoleSlotRepository roleSlotRepository;
    private final SlotApplicationRepository applicationRepository;
    private final DirectContractRepository contractRepository;
    private final EscrowPaymentRepository escrowPaymentRepository;
    private final DeliverableRepository deliverableRepository;
    private final PaymentInvoiceRepository invoiceRepository;

    public BrandDirectHireService(
            CampaignRepository campaignRepository,
            RoleSlotRepository roleSlotRepository,
            SlotApplicationRepository applicationRepository,
            DirectContractRepository contractRepository,
            EscrowPaymentRepository escrowPaymentRepository,
            DeliverableRepository deliverableRepository,
            PaymentInvoiceRepository invoiceRepository) {
        this.campaignRepository = campaignRepository;
        this.roleSlotRepository = roleSlotRepository;
        this.applicationRepository = applicationRepository;
        this.contractRepository = contractRepository;
        this.escrowPaymentRepository = escrowPaymentRepository;
        this.deliverableRepository = deliverableRepository;
        this.invoiceRepository = invoiceRepository;
    }

    // 1. Multi-Slot Campaign Creation
    public Campaign createMultiSlotCampaign(Long brandId, CreateMultiSlotCampaignRequest request) {
        Campaign campaign = new Campaign();
        campaign.setBrandId(brandId);
        campaign.setTitle(request.getTitle());
        campaign.setBrief(request.getDescription());
        campaign.setShootType(request.getShootType() != null ? request.getShootType() : "Commercial Campaign");
        campaign.setLocation(request.getLocation() != null ? request.getLocation() : "Mumbai, India");
        campaign.setShootCity(campaign.getLocation());
        campaign.setStartDate(request.getStartDate());
        campaign.setEndDate(request.getEndDate());
        campaign.setMoodBoardUrl(request.getMoodBoardUrl());
        campaign.setProfessionalTypes(request.getProfessionalTypes());
        campaign.setContractDuration(request.getContractDuration());
        campaign.setDeliverables(request.getDeliverables());
        campaign.setApplicationInstructions(request.getApplicationInstructions());
        campaign.setStatus("ACCEPTING_APPLICATIONS");
        campaign.setCreatedAt(LocalDateTime.now());
        Campaign saved = campaignRepository.save(campaign);

        if (request.getSlots() != null && !request.getSlots().isEmpty()) {
            for (RoleSlotItemDto slotDto : request.getSlots()) {
                RoleSlot slot = new RoleSlot(
                        saved.getId(),
                        slotDto.getRoleTitle(),
                        slotDto.getSkillCategory(),
                        slotDto.getHeadcountNeeded() > 0 ? slotDto.getHeadcountNeeded() : 1,
                        slotDto.getRateInr() != null ? slotDto.getRateInr() : BigDecimal.ZERO,
                        slotDto.getRateType() != null ? slotDto.getRateType() : "FIXED",
                        slotDto.getUsageRights() != null ? slotDto.getUsageRights() : "Digital + Social Media Ads (1 Year)",
                        slotDto.getAuditionPrompt()
                );
                roleSlotRepository.save(slot);
            }
        }
        return saved;
    }

    public RoleSlot addRoleSlotToCampaign(Long campaignId, RoleSlotItemDto slotDto) {
        Campaign campaign = campaignRepository.findById(campaignId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Campaign not found: " + campaignId));

        RoleSlot slot = new RoleSlot(
                campaign.getId(),
                slotDto.getRoleTitle(),
                slotDto.getSkillCategory(),
                slotDto.getHeadcountNeeded() > 0 ? slotDto.getHeadcountNeeded() : 1,
                slotDto.getRateInr() != null ? slotDto.getRateInr() : BigDecimal.ZERO,
                slotDto.getRateType() != null ? slotDto.getRateType() : "FIXED",
                slotDto.getUsageRights() != null ? slotDto.getUsageRights() : "Digital Media Rights",
                slotDto.getAuditionPrompt()
        );
        return roleSlotRepository.save(slot);
    }

    // 2. Application & Shortlisting Engine
    public SlotApplication applyToRoleSlot(Long roleSlotId, ApplicationSubmissionDto appDto) {
        RoleSlot slot = roleSlotRepository.findById(roleSlotId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "RoleSlot not found: " + roleSlotId));

        if (slot.getStatus() == RoleSlotStatus.CLOSED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "RoleSlot is closed for new applications.");
        }

        SlotApplication application = new SlotApplication();
        application.setRoleSlotId(slot.getId());
        application.setCampaignId(slot.getCampaignId());
        application.setProfessionalId(appDto.getProfessionalId() != null ? appDto.getProfessionalId() : 101L);
        application.setProfessionalName(appDto.getProfessionalName() != null ? appDto.getProfessionalName() : "Applicant Professional");
        application.setProfessionalCategory(appDto.getProfessionalCategory() != null ? appDto.getProfessionalCategory() : slot.getSkillCategory());
        application.setPortfolioUrl(appDto.getPortfolioUrl());
        application.setProposedQuoteInr(appDto.getProposedQuoteInr() != null && appDto.getProposedQuoteInr().compareTo(BigDecimal.ZERO) > 0
                ? appDto.getProposedQuoteInr() : slot.getRateInr());
        application.setAuditionSubmission(appDto.getAuditionSubmission());
        application.setAuditionMediaUrl(appDto.getAuditionMediaUrl());
        application.setStatus(SlotApplicationStatus.APPLIED);
        application.setAppliedAt(LocalDateTime.now());
        application.setUpdatedAt(LocalDateTime.now());

        return applicationRepository.save(application);
    }

    public SlotApplication updateApplicationStatus(Long applicationId, SlotApplicationStatus newStatus) {
        SlotApplication app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found: " + applicationId));
        app.setStatus(newStatus);
        app.setUpdatedAt(LocalDateTime.now());
        return applicationRepository.save(app);
    }

    // STATE TRANSITION 1: sendOfferToProfessional(applicationId)
    public DirectContract sendOfferToProfessional(Long applicationId) {
        SlotApplication application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found: " + applicationId));

        if (application.getStatus() == SlotApplicationStatus.REJECTED || application.getStatus() == SlotApplicationStatus.DECLINED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot send offer to an application with status: " + application.getStatus());
        }

        RoleSlot slot = roleSlotRepository.findById(application.getRoleSlotId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Associated RoleSlot not found"));

        Campaign campaign = campaignRepository.findById(slot.getCampaignId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Associated Campaign not found"));

        // Check if an existing contract already exists for this application
        Optional<DirectContract> existing = contractRepository.findBySlotApplicationId(application.getId());
        if (existing.isPresent()) {
            DirectContract contract = existing.get();
            application.setStatus(SlotApplicationStatus.OFFER_SENT);
            application.setUpdatedAt(LocalDateTime.now());
            applicationRepository.save(application);
            return contract;
        }

        // Generate individual contract
        DirectContract contract = new DirectContract();
        contract.setSlotApplicationId(application.getId());
        contract.setCampaignId(campaign.getId());
        contract.setRoleSlotId(slot.getId());
        contract.setBrandId(campaign.getBrandId());
        contract.setProfessionalId(application.getProfessionalId());
        contract.setProfessionalName(application.getProfessionalName());
        contract.setContractNumber("DHC-" + campaign.getId() + "-" + slot.getId() + "-" + System.currentTimeMillis() % 100000);
        
        BigDecimal agreedRate = (application.getProposedQuoteInr() != null && application.getProposedQuoteInr().compareTo(BigDecimal.ZERO) > 0)
                ? application.getProposedQuoteInr()
                : slot.getRateInr();
        contract.setAgreedRateInr(agreedRate);
        contract.setUsageRights(slot.getUsageRights());
        contract.setContractTerms("Standard Entertainment World Direct Hire Contract: Professional agrees to deliver required role commitments for campaign '"
                + campaign.getTitle() + "' covering " + slot.getRoleTitle() + ". Payment held in escrow and released upon deliverable approval.");
        contract.setContractStatus(ContractStatus.OFFER_GENERATED);
        contract.setGeneratedAt(LocalDateTime.now());

        DirectContract savedContract = contractRepository.save(contract);

        // Update application status to OFFER_SENT
        application.setStatus(SlotApplicationStatus.OFFER_SENT);
        application.setUpdatedAt(LocalDateTime.now());
        applicationRepository.save(application);

        return savedContract;
    }

    // Helper: Professional accepts the sent offer
    public DirectContract acceptOffer(Long applicationId) {
        SlotApplication application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Application not found: " + applicationId));

        if (application.getStatus() != SlotApplicationStatus.OFFER_SENT) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Offer must be in OFFER_SENT status to accept. Current: " + application.getStatus());
        }

        DirectContract contract = contractRepository.findBySlotApplicationId(application.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Contract not found for application: " + applicationId));

        contract.setContractStatus(ContractStatus.SIGNED_BY_PROFESSIONAL);
        contract.setAcceptedAt(LocalDateTime.now());
        contractRepository.save(contract);

        application.setStatus(SlotApplicationStatus.OFFER_ACCEPTED);
        application.setUpdatedAt(LocalDateTime.now());
        applicationRepository.save(application);

        // Increment RoleSlot accepted count
        RoleSlot slot = roleSlotRepository.findById(application.getRoleSlotId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "RoleSlot not found"));
        slot.setAcceptedCount(slot.getAcceptedCount() + 1);
        if (slot.getAcceptedCount() >= slot.getHeadcountNeeded()) {
            slot.setStatus(RoleSlotStatus.FILLED);
        } else {
            slot.setStatus(RoleSlotStatus.PARTIALLY_FILLED);
        }
        roleSlotRepository.save(slot);

        // Check if all slots in the campaign have reached headcount
        checkAndUpdateCampaignReadiness(slot.getCampaignId());

        return contract;
    }

    private void checkAndUpdateCampaignReadiness(Long campaignId) {
        Campaign campaign = campaignRepository.findById(campaignId).orElse(null);
        if (campaign == null) return;

        List<RoleSlot> allSlots = roleSlotRepository.findByCampaignId(campaignId);
        boolean allFilled = !allSlots.isEmpty() && allSlots.stream().allMatch(s -> s.getAcceptedCount() >= s.getHeadcountNeeded());

        if (allFilled && "ACCEPTING_APPLICATIONS".equalsIgnoreCase(campaign.getStatus())) {
            campaign.setStatus("READY_FOR_ESCROW");
            campaignRepository.save(campaign);
        }
    }

    // STATE TRANSITION 2: fundCampaignEscrow(campaignId, paymentDetails)
    public EscrowPayment fundCampaignEscrow(Long campaignId, PaymentDetailsDto paymentDetails) {
        Campaign campaign = campaignRepository.findById(campaignId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Campaign not found: " + campaignId));

        List<RoleSlot> slots = roleSlotRepository.findByCampaignId(campaignId);
        if (slots.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot fund escrow: Campaign has no configured RoleSlots.");
        }

        // VALIDATION: Validate that slot headcounts are met before locking funds!
        List<String> unmetSlots = new ArrayList<>();
        for (RoleSlot slot : slots) {
            if (slot.getAcceptedCount() < slot.getHeadcountNeeded()) {
                unmetSlots.add(String.format("Slot '%s' requires %d professional(s), but only has %d accepted.",
                        slot.getRoleTitle(), slot.getHeadcountNeeded(), slot.getAcceptedCount()));
            }
        }

        if (!unmetSlots.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cannot fund escrow. Slot headcount requirements not met: " + String.join(" | ", unmetSlots));
        }

        // Calculate consolidated checkout amount: Total Talent Fees + Platform Fee (10%) + 18% GST on Platform Fee
        List<DirectContract> acceptedContracts = contractRepository.findByCampaignId(campaignId).stream()
                .filter(c -> c.getContractStatus() == ContractStatus.SIGNED_BY_PROFESSIONAL || c.getContractStatus() == ContractStatus.OFFER_GENERATED)
                .toList();

        BigDecimal totalTalentFees = acceptedContracts.stream()
                .map(DirectContract::getAgreedRateInr)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal platformFeePercentage = new BigDecimal("10.00");
        BigDecimal platformFee = totalTalentFees.multiply(new BigDecimal("0.10")).setScale(2, RoundingMode.HALF_UP);
        BigDecimal gstPercentage = new BigDecimal("18.00");
        BigDecimal gstAmount = platformFee.multiply(new BigDecimal("0.18")).setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalCheckoutAmount = totalTalentFees.add(platformFee).add(gstAmount).setScale(2, RoundingMode.HALF_UP);

        // Record EscrowPayment
        EscrowPayment escrow = new EscrowPayment();
        escrow.setCampaignId(campaignId);
        escrow.setBrandId(campaign.getBrandId());
        escrow.setEscrowTransactionRef("ESC-TXN-" + campaignId + "-" + System.currentTimeMillis() % 1000000);
        escrow.setTotalTalentFees(totalTalentFees);
        escrow.setPlatformFeePercentage(platformFeePercentage);
        escrow.setPlatformFee(platformFee);
        escrow.setGstPercentage(gstPercentage);
        escrow.setGstAmount(gstAmount);
        escrow.setTotalCheckoutAmount(totalCheckoutAmount);
        escrow.setPaymentMethod(paymentDetails != null && paymentDetails.getPaymentMethod() != null ? paymentDetails.getPaymentMethod() : "DEMO_ESCROW");
        escrow.setEscrowStatus(EscrowStatus.FUNDED_HELD);
        escrow.setFundedAt(LocalDateTime.now());
        EscrowPayment savedEscrow = escrowPaymentRepository.save(escrow);

        // Lock all accepted contracts into escrow
        for (DirectContract contract : acceptedContracts) {
            contract.setContractStatus(ContractStatus.LOCKED_IN_ESCROW);
            contract.setLockedAt(LocalDateTime.now());
            contractRepository.save(contract);
        }

        // Update Campaign status to IN_PROGRESS and mark escrow funded
        campaign.setStatus("IN_PROGRESS");
        campaign.setEscrowFunded(true);
        campaign.setTotalTalentFees(totalTalentFees);
        campaign.setPlatformFee(platformFee);
        campaign.setGstAmount(gstAmount);
        campaign.setTotalEscrowAmount(totalCheckoutAmount);
        campaignRepository.save(campaign);

        return savedEscrow;
    }

    // 4. Execution Workspace Call Sheet & Deliverables
    public Campaign updateWorkspaceCallSheet(Long campaignId, WorkspaceCallSheetDto dto) {
        Campaign campaign = campaignRepository.findById(campaignId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Campaign not found: " + campaignId));
        if (dto.getCallSheetNotes() != null) campaign.setCallSheetNotes(dto.getCallSheetNotes());
        if (dto.getLocationPinUrl() != null) campaign.setLocationPinUrl(dto.getLocationPinUrl());
        return campaignRepository.save(campaign);
    }

    public Deliverable submitDeliverable(DeliverableSubmissionDto dto) {
        DirectContract contract = contractRepository.findById(dto.getDirectContractId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Contract not found: " + dto.getDirectContractId()));

        Deliverable deliverable = new Deliverable();
        deliverable.setDirectContractId(contract.getId());
        deliverable.setCampaignId(contract.getCampaignId());
        deliverable.setProfessionalId(contract.getProfessionalId());
        deliverable.setProfessionalName(contract.getProfessionalName());
        deliverable.setMilestoneTitle(dto.getMilestoneTitle() != null ? dto.getMilestoneTitle() : "Campaign Deliverable Submission");
        deliverable.setFileUrl(dto.getFileUrl());
        deliverable.setSubmissionNotes(dto.getSubmissionNotes());
        deliverable.setStatus(DeliverableStatus.PENDING_REVIEW);
        deliverable.setSubmittedAt(LocalDateTime.now());
        deliverable.setGrossTalentFee(contract.getAgreedRateInr());

        return deliverableRepository.save(deliverable);
    }

    public Deliverable requestRevision(Long deliverableId, String revisionNotes) {
        Deliverable deliverable = deliverableRepository.findById(deliverableId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Deliverable not found: " + deliverableId));
        deliverable.setStatus(DeliverableStatus.REVISION_REQUESTED);
        deliverable.setRevisionNotes(revisionNotes);
        deliverable.setReviewedAt(LocalDateTime.now());
        return deliverableRepository.save(deliverable);
    }

    // STATE TRANSITION 3: approveDeliverableAndReleasePayout(deliverableId)
    public Deliverable approveDeliverableAndReleasePayout(Long deliverableId) {
        Deliverable deliverable = deliverableRepository.findById(deliverableId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Deliverable not found: " + deliverableId));

        if (deliverable.getStatus() == DeliverableStatus.APPROVED && deliverable.isPayoutReleased()) {
            return deliverable; // Already processed
        }

        DirectContract contract = contractRepository.findById(deliverable.getDirectContractId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Contract not found"));

        Campaign campaign = campaignRepository.findById(deliverable.getCampaignId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Campaign not found"));

        if (campaign.isDisputeFrozen() || contract.isDisputeFrozen()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Payout release is frozen while an active dispute is under review.");
        }

        deliverable.setStatus(DeliverableStatus.APPROVED);
        deliverable.setReviewedAt(LocalDateTime.now());

        // Payout math:
        // Gross Talent Fee (Contract agreed rate)
        BigDecimal grossFee = contract.getAgreedRateInr();
        // Platform Commission deduction: 10%
        BigDecimal commission = grossFee.multiply(new BigDecimal("0.10")).setScale(2, RoundingMode.HALF_UP);
        // TDS deduction under Section 194J / 194C: 2%
        BigDecimal tds = grossFee.multiply(new BigDecimal("0.02")).setScale(2, RoundingMode.HALF_UP);
        // Net Payout Amount to Professional Payout Queue
        BigDecimal netPayout = grossFee.subtract(commission).subtract(tds).setScale(2, RoundingMode.HALF_UP);

        // Generate Consolidated GST Invoice for the Brand
        String invoiceNumber = "INV-GST-" + campaign.getId() + "-" + System.currentTimeMillis() % 100000;
        PaymentInvoice invoice = new PaymentInvoice();
        invoice.setBrandId(campaign.getBrandId());
        invoice.setInvoiceNumber(invoiceNumber);
        invoice.setSubtotal(grossFee);
        invoice.setGstAmount(commission.multiply(new BigDecimal("0.18")).setScale(2, RoundingMode.HALF_UP));
        invoice.setTdsAmount(tds);
        invoice.setTotalAmount(grossFee.add(invoice.getGstAmount()));
        invoice.setStatus("PAID");
        invoice.setCreatedAt(LocalDateTime.now());
        invoiceRepository.save(invoice);

        deliverable.setPayoutReleased(true);
        deliverable.setGrossTalentFee(grossFee);
        deliverable.setPlatformCommission(commission);
        deliverable.setTdsDeduction(tds);
        deliverable.setNetPayoutAmount(netPayout);
        deliverable.setGstInvoiceNumber(invoiceNumber);

        Deliverable savedDeliverable = deliverableRepository.save(deliverable);

        // Mark direct contract completed
        contract.setContractStatus(ContractStatus.COMPLETED);
        contractRepository.save(contract);

        // Check if all deliverables for this campaign are approved
        List<Deliverable> campaignDeliverables = deliverableRepository.findByCampaignId(campaign.getId());
        boolean allApproved = !campaignDeliverables.isEmpty() && campaignDeliverables.stream().allMatch(d -> d.getStatus() == DeliverableStatus.APPROVED);
        if (allApproved) {
            campaign.setStatus("COMPLETED");
            campaignRepository.save(campaign);
        }

        return savedDeliverable;
    }

    // Query Methods for Brand UI
    public Map<String, Object> getCampaignOverview(Long campaignId) {
        Campaign campaign = campaignRepository.findById(campaignId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Campaign not found: " + campaignId));

        List<RoleSlot> slots = roleSlotRepository.findByCampaignId(campaignId);
        List<SlotApplication> applications = applicationRepository.findByCampaignId(campaignId);
        List<DirectContract> contracts = contractRepository.findByCampaignId(campaignId);
        List<EscrowPayment> escrows = escrowPaymentRepository.findByCampaignId(campaignId);
        List<Deliverable> deliverables = deliverableRepository.findByCampaignId(campaignId);

        Map<String, Object> response = new HashMap<>();
        response.put("campaign", campaign);
        response.put("slots", slots);
        response.put("applications", applications);
        response.put("contracts", contracts);
        response.put("escrows", escrows);
        response.put("deliverables", deliverables);

        return response;
    }

    public List<RoleSlot> getCampaignSlots(Long campaignId) {
        return roleSlotRepository.findByCampaignId(campaignId);
    }

    public List<SlotApplication> getSlotApplications(Long slotId) {
        return applicationRepository.findByRoleSlotId(slotId);
    }
}
