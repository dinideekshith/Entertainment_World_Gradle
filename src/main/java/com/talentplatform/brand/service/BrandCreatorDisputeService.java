package com.talentplatform.brand.service;

import com.example.demo.model.UserAccount;
import com.example.demo.model.UserRole;
import com.example.demo.model.VendorNotification;
import com.example.demo.repository.UserAccountRepository;
import com.example.demo.repository.VendorNotificationRepository;
import com.talentplatform.brand.enums.ContractStatus;
import com.talentplatform.brand.enums.DeliverableStatus;
import com.talentplatform.brand.enums.EscrowStatus;
import com.talentplatform.brand.model.*;
import com.talentplatform.brand.repository.*;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class BrandCreatorDisputeService {

    public static final String STATUS_OPEN = "OPEN";
    public static final String STATUS_UNDER_REVIEW = "UNDER_REVIEW";
    public static final String STATUS_RESOLVED = "RESOLVED";

    public static final Set<String> ACTIVE_STATUSES = Set.of(STATUS_OPEN, STATUS_UNDER_REVIEW);

    private static final TypeReference<List<Map<String, Object>>> LIST_MAP_TYPE = new TypeReference<>() {};
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};

    private final BrandCreatorDisputeRepository disputeRepo;
    private final BrandProfessionalContractRepository contractRepo;
    private final CampaignRepository campaignRepo;
    private final DirectContractRepository directContractRepo;
    private final EscrowPaymentRepository escrowRepo;
    private final ContractDeliverableRepository contractDeliverableRepo;
    private final DeliverableRepository directDeliverableRepo;
    private final HireRequestRepository hireRequestRepo;
    private final BrandProfileRepository brandRepo;
    private final TalentProfileRepository talentRepo;
    private final TeamMemberRepository teamMemberRepo;
    private final com.talentplatform.brand.repository.ChatMessageRepository brandChatRepo;
    private final com.example.demo.repository.ChatMessageRepository platformChatRepo;
    private final NotificationRepository brandNotifRepo;
    private final VendorNotificationRepository userNotifRepo;
    private final UserAccountRepository userRepo;
    private final PaymentInvoiceRepository invoiceRepo;
    private final ObjectMapper objectMapper;

    public BrandCreatorDisputeService(
            BrandCreatorDisputeRepository disputeRepo,
            BrandProfessionalContractRepository contractRepo,
            CampaignRepository campaignRepo,
            DirectContractRepository directContractRepo,
            EscrowPaymentRepository escrowRepo,
            ContractDeliverableRepository contractDeliverableRepo,
            DeliverableRepository directDeliverableRepo,
            HireRequestRepository hireRequestRepo,
            BrandProfileRepository brandRepo,
            TalentProfileRepository talentRepo,
            TeamMemberRepository teamMemberRepo,
            @Qualifier("brandChatMessageRepository") com.talentplatform.brand.repository.ChatMessageRepository brandChatRepo,
            com.example.demo.repository.ChatMessageRepository platformChatRepo,
            NotificationRepository brandNotifRepo,
            VendorNotificationRepository userNotifRepo,
            UserAccountRepository userRepo,
            PaymentInvoiceRepository invoiceRepo,
            ObjectMapper objectMapper
    ) {
        this.disputeRepo = disputeRepo;
        this.contractRepo = contractRepo;
        this.campaignRepo = campaignRepo;
        this.directContractRepo = directContractRepo;
        this.escrowRepo = escrowRepo;
        this.contractDeliverableRepo = contractDeliverableRepo;
        this.directDeliverableRepo = directDeliverableRepo;
        this.hireRequestRepo = hireRequestRepo;
        this.brandRepo = brandRepo;
        this.talentRepo = talentRepo;
        this.teamMemberRepo = teamMemberRepo;
        this.brandChatRepo = brandChatRepo;
        this.platformChatRepo = platformChatRepo;
        this.brandNotifRepo = brandNotifRepo;
        this.userNotifRepo = userNotifRepo;
        this.userRepo = userRepo;
        this.invoiceRepo = invoiceRepo;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public Map<String, Object> submitByBrand(
            Long brandId, UserAccount actor, Long contractId, Long campaignId, Long directContractId,
            String reason, String description, MultipartFile[] files
    ) {
        BrandProfile brand = brandRepo.findById(brandId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Brand workspace not found."));
        String actorName = actor != null && actor.getFullName() != null ? actor.getFullName() : safe(brand.getBrandName());
        return createDisputeInternal("BRAND", actorName, brand, null, contractId, campaignId, directContractId, reason, description, files);
    }

    @Transactional
    public Map<String, Object> submitByProfessional(
            UserAccount user, Long contractId, Long campaignId, Long directContractId,
            String reason, String description, MultipartFile[] files
    ) {
        String actorName = user.getFullName() != null ? user.getFullName() : user.getEmail();
        return createDisputeInternal("PROFESSIONAL", actorName, null, user, contractId, campaignId, directContractId, reason, description, files);
    }

    private Map<String, Object> createDisputeInternal(
            String raisedByRole, String raisedByName, BrandProfile explicitBrand, UserAccount professionalCaller,
            Long contractId, Long campaignId, Long directContractId,
            String reason, String description, MultipartFile[] files
    ) {
        String cleanReason = safe(reason).trim();
        String cleanDesc = safe(description).trim();
        if (cleanReason.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please select a dispute reason.");
        }
        if (cleanDesc.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please provide a detailed description of the issue.");
        }
        if (contractId == null && campaignId == null && directContractId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A contract or campaign reference is required to raise a dispute.");
        }

        BrandProfessionalContract contract = contractId != null
                ? contractRepo.findById(contractId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Contract not found."))
                : null;
        DirectContract directContract = directContractId != null
                ? directContractRepo.findById(directContractId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Direct contract not found."))
                : null;
        if (campaignId == null && directContract != null) {
            campaignId = directContract.getCampaignId();
        }
        Campaign campaign = campaignId != null
                ? campaignRepo.findById(campaignId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Campaign not found."))
                : null;

        Long brandId = explicitBrand != null ? explicitBrand.getId()
                : (contract != null ? contract.getBrandId()
                : (directContract != null ? directContract.getBrandId()
                : (campaign != null ? campaign.getBrandId() : null)));
        if (brandId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unable to determine Brand workspace for this dispute.");
        }
        BrandProfile brand = explicitBrand != null ? explicitBrand : brandRepo.findById(brandId).orElse(null);

        if ("BRAND".equals(raisedByRole)) {
            if (contract != null && !Objects.equals(contract.getBrandId(), brandId)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Contract does not belong to this brand.");
            }
            if (campaign != null && !Objects.equals(campaign.getBrandId(), brandId)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Campaign does not belong to this brand.");
            }
            if (directContract != null && !Objects.equals(directContract.getBrandId(), brandId)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Direct contract does not belong to this brand.");
            }
        } else if (professionalCaller != null) {
            if (contract != null && !isProfessionalParty(professionalCaller, contract)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have access to this contract.");
            }
        }

        if (contract != null && !disputeRepo.findByContractIdAndStatusIn(contract.getId(), List.copyOf(ACTIVE_STATUSES)).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An active dispute is already open for this contract.");
        }
        if (directContract != null && !disputeRepo.findByDirectContractIdAndStatusIn(directContract.getId(), List.copyOf(ACTIVE_STATUSES)).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An active dispute is already open for this contract.");
        }
        if (campaign != null && contract == null && directContract == null
                && !disputeRepo.findByCampaignIdAndStatusIn(campaign.getId(), List.copyOf(ACTIVE_STATUSES)).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An active dispute is already open for this campaign.");
        }

        BrandCreatorDispute dispute = new BrandCreatorDispute();
        dispute.setBrandId(brandId);
        dispute.setBrandName(brand != null && brand.getBrandName() != null ? brand.getBrandName()
                : (contract != null ? contract.getBrandName() : "Brand Partner"));
        dispute.setContractId(contract != null ? contract.getId() : null);
        dispute.setCampaignId(campaign != null ? campaign.getId() : null);
        dispute.setDirectContractId(directContract != null ? directContract.getId() : null);

        if (contract != null) {
            dispute.setTalentId(contract.getTalentId());
            dispute.setProfessionalName(contract.getProfessionalName());
            dispute.setProfessionalEmail(contract.getProfessionalEmail());
            dispute.setProfessionalUserId(contract.getProfessionalUserId());
            dispute.setContextTitle((contract.getContractCode() != null ? contract.getContractCode() + " · " : "") + contract.getTitle());
        } else if (directContract != null) {
            dispute.setTalentId(directContract.getProfessionalId());
            dispute.setProfessionalName(directContract.getProfessionalName());
            dispute.setContextTitle(directContract.getContractNumber() + (campaign != null ? " · " + campaign.getTitle() : ""));
            if (professionalCaller != null) {
                dispute.setProfessionalUserId(professionalCaller.getId());
                dispute.setProfessionalEmail(professionalCaller.getEmail());
            } else {
                talentRepo.findById(directContract.getProfessionalId()).ifPresent(t -> {
                    dispute.setProfessionalEmail(t.getAccountEmail());
                    resolveUserByEmail(t.getAccountEmail()).ifPresent(u -> dispute.setProfessionalUserId(u.getId()));
                });
            }
        } else if (campaign != null) {
            dispute.setContextTitle(campaign.getTitle());
            if (professionalCaller != null) {
                dispute.setProfessionalUserId(professionalCaller.getId());
                dispute.setProfessionalEmail(professionalCaller.getEmail());
                dispute.setProfessionalName(professionalCaller.getFullName());
                if (professionalCaller.getEmail() != null) {
                    talentRepo.findByAccountEmailIgnoreCase(professionalCaller.getEmail().trim())
                            .ifPresent(t -> dispute.setTalentId(t.getId()));
                }
            }
        }

        dispute.setRaisedByRole(raisedByRole);
        dispute.setRaisedByName(raisedByName);
        dispute.setReason(cleanReason);
        dispute.setDescription(cleanDesc);
        dispute.setStatus(STATUS_OPEN);

        BrandCreatorDispute saved = disputeRepo.save(dispute);
        if (saved.getCaseCode() == null || saved.getCaseCode().isBlank()) {
            saved.setCaseCode(String.format("DSP-%04d", saved.getId()));
        }

        List<Map<String, Object>> evidenceFiles = storeEvidenceFiles(saved.getCaseCode(), files);
        List<String> evidenceUrls = evidenceFiles.stream()
                .map(e -> String.valueOf(e.get("url")))
                .toList();
        saved.setEvidenceUrlsJson(writeJson(evidenceUrls));

        // Freeze active contract / campaign payout & cancellation actions
        if (contract != null) {
            contract.setDisputeFrozen(true);
            appendContractActivity(contract, "DISPUTE_RAISED", raisedByName,
                    "Dispute " + saved.getCaseCode() + " opened (" + cleanReason + "). Payouts & cancellations frozen.");
            contractRepo.save(contract);
        }
        if (campaign != null) {
            campaign.setDisputeFrozen(true);
            campaignRepo.save(campaign);
        }
        if (directContract != null) {
            directContract.setDisputeFrozen(true);
            directContractRepo.save(directContract);
        }

        // Snapshot immutable Case File (never overwritten after creation)
        Map<String, Object> caseFile = buildImmutableCaseFile(saved, brand, contract, campaign, directContract, evidenceFiles);
        saved.setImmutableCaseFileJson(writeJson(caseFile));

        List<Map<String, Object>> initMsgs = new ArrayList<>();
        initMsgs.add(msgEntry("SYSTEM", "Dispute System", "BOTH",
                "Case " + saved.getCaseCode() + " opened by " + raisedByName + " (" + raisedByRole + "). "
                        + "Active payouts & cancellations are frozen and Case File snapshot has been locked."));
        saved.setMediationMessagesJson(writeJson(initMsgs));

        saved = disputeRepo.save(saved);

        // Notify Brand, Professional, and Admins
        String ctx = safe(saved.getContextTitle()).isEmpty() ? "Agreement" : saved.getContextTitle();
        String msgText = "Dispute " + saved.getCaseCode() + " opened on \"" + ctx + "\" (" + cleanReason + ") by " + raisedByName
                + ". Payout releases and cancellations are frozen pending Admin mediation.";
        notifyBrandWorkspace(brand, "DISPUTE_OPENED", "Dispute Opened: " + saved.getCaseCode(), msgText, saved.getId());
        notifyProfessionalParty(saved, "Dispute Opened: " + saved.getCaseCode(), msgText, "DISPUTE_OPENED");
        notifyAdmins("New Dispute Case: " + saved.getCaseCode(), msgText, "DISPUTE_OPENED", saved.getId());

        return toDto(saved);
    }

    public List<Map<String, Object>> listForBrand(Long brandId) {
        return disputeRepo.findByBrandIdOrderByUpdatedAtDesc(brandId).stream()
                .map(this::toDto)
                .toList();
    }

    public List<Map<String, Object>> listForProfessional(UserAccount user) {
        if (user == null) return List.of();
        Map<Long, BrandCreatorDispute> merged = new LinkedHashMap<>();
        if (user.getId() != null) {
            disputeRepo.findByProfessionalUserIdOrderByUpdatedAtDesc(user.getId())
                    .forEach(d -> merged.put(d.getId(), d));
        }
        if (user.getEmail() != null && !user.getEmail().isBlank()) {
            disputeRepo.findByProfessionalEmailIgnoreCaseOrderByUpdatedAtDesc(user.getEmail().trim())
                    .forEach(d -> merged.put(d.getId(), d));
        }
        return merged.values().stream().map(this::toDto).toList();
    }

    public List<Map<String, Object>> listForAdmin(String statusFilter) {
        String st = safe(statusFilter).trim().toUpperCase();
        return disputeRepo.findAllByOrderByUpdatedAtDesc().stream()
                .filter(d -> st.isEmpty() || "ALL".equals(st) || st.equalsIgnoreCase(d.getStatus()))
                .map(this::toDto)
                .toList();
    }

    public List<Map<String, Object>> listForPlatformHub(UserAccount user, String statusFilter) {
        if (user == null) return List.of();
        if (user.getRole() == UserRole.ADMIN) {
            return listForAdmin(statusFilter);
        }
        if (user.getRole() == UserRole.BRAND) {
            Optional<BrandProfile> brand = resolveBrandForUser(user);
            if (brand.isPresent()) {
                return listForBrand(brand.get().getId());
            }
            return List.of();
        }
        return listForProfessional(user);
    }

    public Map<String, Object> getForViewer(Long disputeId, UserAccount user) {
        BrandCreatorDispute d = disputeRepo.findById(disputeId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Dispute case not found."));
        verifyViewerAccess(d, user);
        return toDto(d);
    }

    @Transactional
    public Map<String, Object> markUnderReview(UserAccount admin, Long disputeId, String note) {
        BrandCreatorDispute d = disputeRepo.findById(disputeId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Dispute case not found."));
        if (STATUS_RESOLVED.equalsIgnoreCase(d.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Dispute is already resolved.");
        }
        String adminName = admin != null && admin.getFullName() != null ? admin.getFullName() : "Platform Admin";
        if (!STATUS_UNDER_REVIEW.equalsIgnoreCase(d.getStatus())) {
            d.setStatus(STATUS_UNDER_REVIEW);
            d.setUnderReviewAt(LocalDateTime.now());
            String cleanNote = safe(note).trim();
            String entryText = "Admin " + adminName + " moved case to UNDER REVIEW."
                    + (cleanNote.isEmpty() ? "" : " Note: " + cleanNote);
            appendMediationMessage(d, "ADMIN", adminName, "BOTH", entryText);
            BrandCreatorDispute saved = disputeRepo.save(d);

            String notifMsg = "Case " + saved.getCaseCode() + " (" + safe(saved.getContextTitle()) + ") is now Under Review by " + adminName + ".";
            notifyBothParties(saved, "Dispute Under Review: " + saved.getCaseCode(), notifMsg, "DISPUTE_UNDER_REVIEW");
            return toDto(saved);
        }
        return toDto(d);
    }

    @Transactional
    public Map<String, Object> postMediationMessage(UserAccount sender, Long disputeId, String message, String targetAudience) {
        BrandCreatorDispute d = disputeRepo.findById(disputeId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Dispute case not found."));
        verifyViewerAccess(d, sender);
        String cleanMsg = safe(message).trim();
        if (cleanMsg.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message cannot be empty.");
        }

        String senderRole = sender.getRole() == UserRole.ADMIN ? "ADMIN"
                : (sender.getRole() == UserRole.BRAND ? "BRAND" : "PROFESSIONAL");
        String senderName = sender.getFullName() != null ? sender.getFullName() : sender.getEmail();
        String audience = "ADMIN".equals(senderRole)
                ? (targetAudience != null && !targetAudience.isBlank() ? targetAudience.trim().toUpperCase() : "BOTH")
                : "ALL";

        boolean transitionedToReview = false;
        if ("ADMIN".equals(senderRole) && STATUS_OPEN.equalsIgnoreCase(d.getStatus())) {
            d.setStatus(STATUS_UNDER_REVIEW);
            d.setUnderReviewAt(LocalDateTime.now());
            transitionedToReview = true;
        }

        appendMediationMessage(d, senderRole, senderName, audience, cleanMsg);
        BrandCreatorDispute saved = disputeRepo.save(d);

        String title = "Mediation Message · " + saved.getCaseCode();
        String preview = cleanMsg.length() > 140 ? cleanMsg.substring(0, 140) + "..." : cleanMsg;
        if ("ADMIN".equals(senderRole)) {
            String fullMsg = (transitionedToReview ? "[Moved to Under Review] " : "") + senderName + " (Admin): " + preview;
            if ("BRAND".equals(audience)) {
                notifyBrandParty(saved, "DISPUTE_MESSAGE", title, fullMsg);
            } else if ("CREATOR".equals(audience) || "PROFESSIONAL".equals(audience)) {
                notifyProfessionalParty(saved, title, fullMsg, "DISPUTE_MESSAGE");
            } else {
                notifyBothParties(saved, title, fullMsg, "DISPUTE_MESSAGE");
            }
        } else if ("BRAND".equals(senderRole)) {
            notifyProfessionalParty(saved, title, senderName + " (Brand): " + preview, "DISPUTE_MESSAGE");
            notifyAdmins(title, senderName + " (Brand): " + preview, "DISPUTE_MESSAGE", saved.getId());
        } else {
            notifyBrandParty(saved, "DISPUTE_MESSAGE", title, senderName + " (Creator): " + preview);
            notifyAdmins(title, senderName + " (Creator): " + preview, "DISPUTE_MESSAGE", saved.getId());
        }

        return toDto(saved);
    }

    @Transactional
    public Map<String, Object> resolveDispute(
            UserAccount admin, Long disputeId, String resolutionOutcome, String resolutionNotes,
            Integer brandPct, Integer creatorPct, String extendedEndDateStr
    ) {
        BrandCreatorDispute d = disputeRepo.findById(disputeId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Dispute case not found."));
        if (STATUS_RESOLVED.equalsIgnoreCase(d.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Dispute is already resolved.");
        }

        String outcome = safe(resolutionOutcome).trim().toUpperCase();
        if (!Set.of("RELEASE_FULL_PAYOUT", "REFUND_BRAND", "SPLIT_SETTLEMENT", "GRANT_DEADLINE_EXTENSION").contains(outcome)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported resolution outcome: " + resolutionOutcome);
        }

        String adminName = admin != null && admin.getFullName() != null ? admin.getFullName() : "Platform Admin";
        String cleanNotes = safe(resolutionNotes).trim();

        BrandProfessionalContract contract = d.getContractId() != null ? contractRepo.findById(d.getContractId()).orElse(null) : null;
        Campaign campaign = d.getCampaignId() != null ? campaignRepo.findById(d.getCampaignId()).orElse(null) : null;
        DirectContract directContract = d.getDirectContractId() != null ? directContractRepo.findById(d.getDirectContractId()).orElse(null) : null;

        BigDecimal totalAmount = resolveDisputedAmount(contract, directContract, campaign);
        String outcomeSummary;

        switch (outcome) {
            case "RELEASE_FULL_PAYOUT" -> {
                d.setSettlementBrandPct(0);
                d.setSettlementCreatorPct(100);
                d.setSettlementBrandAmount(BigDecimal.ZERO);
                d.setSettlementCreatorAmount(totalAmount);
                applyFullPayoutResolution(contract, campaign, directContract, adminName);
                outcomeSummary = "Full payout released to Creator (₹" + totalAmount + ").";
            }
            case "REFUND_BRAND" -> {
                d.setSettlementBrandPct(100);
                d.setSettlementCreatorPct(0);
                d.setSettlementBrandAmount(totalAmount);
                d.setSettlementCreatorAmount(BigDecimal.ZERO);
                applyRefundResolution(contract, campaign, directContract, adminName);
                outcomeSummary = "Full refund issued to Brand (₹" + totalAmount + ").";
            }
            case "SPLIT_SETTLEMENT" -> {
                int cPct = creatorPct != null ? Math.max(0, Math.min(100, creatorPct)) : 50;
                int bPct = brandPct != null ? Math.max(0, Math.min(100, brandPct)) : (100 - cPct);
                if (cPct + bPct != 100) {
                    bPct = 100 - cPct;
                }
                BigDecimal creatorAmt = totalAmount.multiply(BigDecimal.valueOf(cPct))
                        .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                BigDecimal brandAmt = totalAmount.subtract(creatorAmt).setScale(2, RoundingMode.HALF_UP);
                d.setSettlementBrandPct(bPct);
                d.setSettlementCreatorPct(cPct);
                d.setSettlementBrandAmount(brandAmt);
                d.setSettlementCreatorAmount(creatorAmt);
                applySplitResolution(contract, campaign, directContract, bPct, cPct, brandAmt, creatorAmt, adminName);
                outcomeSummary = "Split settlement executed: " + cPct + "% to Creator (₹" + creatorAmt + "), "
                        + bPct + "% refunded to Brand (₹" + brandAmt + ").";
            }
            case "GRANT_DEADLINE_EXTENSION" -> {
                LocalDate newDate;
                if (extendedEndDateStr != null && !extendedEndDateStr.isBlank()) {
                    newDate = LocalDate.parse(extendedEndDateStr.trim());
                } else if (contract != null && contract.getEndDate() != null) {
                    newDate = contract.getEndDate().plusDays(7);
                } else {
                    newDate = LocalDate.now().plusDays(7);
                }
                d.setExtendedEndDate(newDate);
                applyDeadlineExtension(contract, campaign, directContract, newDate, adminName);
                outcomeSummary = "Deadline extended until " + newDate + ".";
            }
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid resolution.");
        }

        d.setStatus(STATUS_RESOLVED);
        d.setResolutionOutcome(outcome);
        d.setResolutionNotes(cleanNotes.isEmpty() ? outcomeSummary : cleanNotes);
        d.setResolvedBy(adminName);
        d.setResolvedAt(LocalDateTime.now());
        if (d.getUnderReviewAt() == null) d.setUnderReviewAt(d.getResolvedAt());

        appendMediationMessage(d, "ADMIN", adminName, "BOTH",
                "DISPUTE RESOLVED (" + outcome.replace('_', ' ') + "): " + outcomeSummary
                        + (cleanNotes.isEmpty() ? "" : " | Admin Notes: " + cleanNotes));

        BrandCreatorDispute saved = disputeRepo.save(d);

        String notifMsg = "Dispute " + saved.getCaseCode() + " resolved by " + adminName + ": " + outcomeSummary
                + (cleanNotes.isEmpty() ? "" : " (" + cleanNotes + ")");
        notifyBothParties(saved, "Dispute Resolved: " + saved.getCaseCode(), notifMsg, "DISPUTE_RESOLVED");

        return toDto(saved);
    }

    private void applyFullPayoutResolution(
            BrandProfessionalContract contract, Campaign campaign, DirectContract directContract, String adminName
    ) {
        if (contract != null) {
            contract.setDisputeFrozen(false);
            appendContractActivity(contract, "DISPUTE_RESOLVED_PAYOUT", adminName,
                    "Dispute resolved: Full payout released to Creator. Contract unfrozen.");
            contractRepo.save(contract);
            contractDeliverableRepo.findByContractIdOrderByIdAsc(contract.getId()).forEach(del -> {
                if (!ContractDeliverableService.STATUS_APPROVED.equals(del.getStatus())) {
                    del.setStatus(ContractDeliverableService.STATUS_APPROVED);
                    del.setApprovedAt(LocalDateTime.now());
                    contractDeliverableRepo.save(del);
                }
            });
        }
        if (directContract != null) {
            directContract.setDisputeFrozen(false);
            directContract.setContractStatus(ContractStatus.COMPLETED);
            directContractRepo.save(directContract);
            directDeliverableRepo.findByDirectContractId(directContract.getId()).forEach(del -> {
                del.setStatus(DeliverableStatus.APPROVED);
                del.setPayoutReleased(true);
                del.setReviewedAt(LocalDateTime.now());
                directDeliverableRepo.save(del);
            });
        }
        if (campaign != null) {
            campaign.setDisputeFrozen(false);
            escrowRepo.findByCampaignId(campaign.getId()).forEach(e -> {
                e.setEscrowStatus(EscrowStatus.FULLY_RELEASED);
                e.setReleasedAt(LocalDateTime.now());
                escrowRepo.save(e);
            });
            campaignRepo.save(campaign);
        }
    }

    private void applyRefundResolution(
            BrandProfessionalContract contract, Campaign campaign, DirectContract directContract, String adminName
    ) {
        if (contract != null) {
            contract.setDisputeFrozen(false);
            contract.setStatus(BrandProfessionalContractService.STATUS_CANCELLED);
            appendContractActivity(contract, "DISPUTE_RESOLVED_REFUND", adminName,
                    "Dispute resolved: Brand refunded and contract cancelled/closed.");
            contractRepo.save(contract);
        }
        if (directContract != null) {
            directContract.setDisputeFrozen(false);
            directContract.setContractStatus(ContractStatus.CANCELLED);
            directContractRepo.save(directContract);
        }
        if (campaign != null) {
            campaign.setDisputeFrozen(false);
            campaign.setStatus("CANCELLED");
            escrowRepo.findByCampaignId(campaign.getId()).forEach(e -> {
                e.setEscrowStatus(EscrowStatus.REFUNDED);
                e.setReleasedAt(LocalDateTime.now());
                escrowRepo.save(e);
            });
            campaignRepo.save(campaign);
        }
    }

    private void applySplitResolution(
            BrandProfessionalContract contract, Campaign campaign, DirectContract directContract,
            int brandPct, int creatorPct, BigDecimal brandAmt, BigDecimal creatorAmt, String adminName
    ) {
        if (contract != null) {
            contract.setDisputeFrozen(false);
            appendContractActivity(contract, "DISPUTE_RESOLVED_SPLIT", adminName,
                    "Dispute resolved via Split Settlement (" + creatorPct + "% Creator: ₹" + creatorAmt
                            + " / " + brandPct + "% Brand: ₹" + brandAmt + "). Contract unfrozen.");
            contractRepo.save(contract);
        }
        if (directContract != null) {
            directContract.setDisputeFrozen(false);
            directContract.setContractStatus(ContractStatus.COMPLETED);
            directContractRepo.save(directContract);
        }
        if (campaign != null) {
            campaign.setDisputeFrozen(false);
            escrowRepo.findByCampaignId(campaign.getId()).forEach(e -> {
                e.setEscrowStatus(EscrowStatus.PARTIALLY_RELEASED);
                e.setReleasedAt(LocalDateTime.now());
                escrowRepo.save(e);
            });
            campaignRepo.save(campaign);
        }
    }

    private void applyDeadlineExtension(
            BrandProfessionalContract contract, Campaign campaign, DirectContract directContract,
            LocalDate newDate, String adminName
    ) {
        if (contract != null) {
            contract.setDisputeFrozen(false);
            contract.setEndDate(newDate);
            if (BrandProfessionalContractService.STATUS_EXPIRED.equals(contract.getStatus())) {
                contract.setStatus(BrandProfessionalContractService.STATUS_ACTIVE);
            }
            contract.setNotified7Days(false);
            contract.setNotified1Day(false);
            contract.setNotifiedExpired(false);
            appendContractActivity(contract, "DISPUTE_DEADLINE_EXTENDED", adminName,
                    "Dispute resolved: Deadline extended to " + newDate + ". Contract unfrozen.");
            contractRepo.save(contract);
            contractDeliverableRepo.findByContractIdOrderByIdAsc(contract.getId()).forEach(del -> {
                if (!ContractDeliverableService.STATUS_APPROVED.equals(del.getStatus())) {
                    del.setDueDate(newDate);
                    contractDeliverableRepo.save(del);
                }
            });
        }
        if (directContract != null) {
            directContract.setDisputeFrozen(false);
            directContractRepo.save(directContract);
        }
        if (campaign != null) {
            campaign.setDisputeFrozen(false);
            campaign.setEndDate(newDate.toString());
            campaignRepo.save(campaign);
        }
    }

    private BigDecimal resolveDisputedAmount(BrandProfessionalContract contract, DirectContract directContract, Campaign campaign) {
        if (contract != null && contract.getPaymentAmount() != null && contract.getPaymentAmount().compareTo(BigDecimal.ZERO) > 0) {
            return contract.getPaymentAmount();
        }
        if (directContract != null && directContract.getAgreedRateInr() != null && directContract.getAgreedRateInr().compareTo(BigDecimal.ZERO) > 0) {
            return directContract.getAgreedRateInr();
        }
        if (campaign != null) {
            if (campaign.getTotalEscrowAmount() != null && campaign.getTotalEscrowAmount().compareTo(BigDecimal.ZERO) > 0) {
                return campaign.getTotalEscrowAmount();
            }
            if (campaign.getBudgetPerTalent() != null) return campaign.getBudgetPerTalent();
        }
        return BigDecimal.ZERO;
    }

    private Map<String, Object> buildImmutableCaseFile(
            BrandCreatorDispute dispute, BrandProfile brand, BrandProfessionalContract contract,
            Campaign campaign, DirectContract directContract, List<Map<String, Object>> evidenceFiles
    ) {
        Map<String, Object> caseFile = new LinkedHashMap<>();
        caseFile.put("locked", true);
        caseFile.put("snapshotCreatedAt", LocalDateTime.now().toString());
        caseFile.put("caseCode", dispute.getCaseCode());
        caseFile.put("disputeReason", dispute.getReason());
        caseFile.put("disputeDescription", dispute.getDescription());
        caseFile.put("raisedByRole", dispute.getRaisedByRole());
        caseFile.put("raisedByName", dispute.getRaisedByName());

        // 1. Signed Contract & Campaign Terms
        Map<String, Object> terms = new LinkedHashMap<>();
        if (contract != null) {
            terms.put("contractId", contract.getId());
            terms.put("contractCode", contract.getContractCode());
            terms.put("title", contract.getTitle());
            terms.put("templateType", contract.getTemplateType());
            terms.put("statusAtDispute", contract.getStatus());
            terms.put("brandName", contract.getBrandName());
            terms.put("professionalName", contract.getProfessionalName());
            terms.put("professionalEmail", contract.getProfessionalEmail());
            terms.put("scopeOfWork", contract.getScopeOfWork());
            terms.put("deliverables", contract.getDeliverables());
            terms.put("legalTerms", contract.getLegalTerms());
            terms.put("terminationTerms", contract.getTerminationTerms());
            terms.put("paymentAmount", contract.getPaymentAmount());
            terms.put("paymentMilestones", contract.getPaymentMilestones());
            terms.put("startDate", contract.getStartDate() != null ? contract.getStartDate().toString() : null);
            terms.put("endDate", contract.getEndDate() != null ? contract.getEndDate().toString() : null);
            terms.put("professionalSignatureType", contract.getProfessionalSignatureType());
            terms.put("professionalSignedAt", contract.getProfessionalSignedAt() != null ? contract.getProfessionalSignedAt().toString() : null);
            terms.put("brandSignatureName", contract.getBrandSignatureName());
            terms.put("brandSignatureType", contract.getBrandSignatureType());
            terms.put("brandCountersignedAt", contract.getBrandCountersignedAt() != null ? contract.getBrandCountersignedAt().toString() : null);
            terms.put("revisionComments", readJsonList(contract.getRevisionCommentsJson()));
            terms.put("activityHistory", readJsonList(contract.getActivityHistoryJson()));
        }
        if (directContract != null) {
            terms.put("directContractId", directContract.getId());
            terms.put("directContractNumber", directContract.getContractNumber());
            terms.put("agreedRateInr", directContract.getAgreedRateInr());
            terms.put("usageRights", directContract.getUsageRights());
            terms.put("directContractTerms", directContract.getContractTerms());
            terms.put("directContractStatus", directContract.getContractStatus().name());
            terms.put("acceptedAt", directContract.getAcceptedAt() != null ? directContract.getAcceptedAt().toString() : null);
            terms.put("lockedAt", directContract.getLockedAt() != null ? directContract.getLockedAt().toString() : null);
        }
        if (campaign != null) {
            terms.put("campaignId", campaign.getId());
            terms.put("campaignTitle", campaign.getTitle());
            terms.put("campaignStatus", campaign.getStatus());
            terms.put("shootType", campaign.getShootType());
            terms.put("location", campaign.getLocation());
            terms.put("startDate", campaign.getStartDate());
            terms.put("endDate", campaign.getEndDate());
            terms.put("campaignDeliverables", campaign.getDeliverables());
            terms.put("brief", campaign.getBrief());
            terms.put("escrowFunded", campaign.isEscrowFunded());
            terms.put("totalEscrowAmount", campaign.getTotalEscrowAmount());
        }
        caseFile.put("signedContractTerms", terms);

        // 2. Message Thread Logs (Brand-Talent Direct Chat + Platform Chat + Contract Comments)
        List<Map<String, Object>> threadLogs = new ArrayList<>();
        if (dispute.getBrandId() != null && dispute.getTalentId() != null) {
            brandChatRepo.findByBrandIdAndTalentIdOrderBySentAtAsc(dispute.getBrandId(), dispute.getTalentId()).forEach(m -> {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("source", "BRAND_DIRECT_CHAT");
                item.put("senderType", m.getSenderType());
                item.put("message", m.getMessage());
                item.put("sentAt", m.getSentAt() != null ? m.getSentAt().toString() : "");
                threadLogs.add(item);
            });
        }
        UserAccount brandUser = resolveBrandOwnerUser(brand);
        UserAccount profUser = resolveProfessionalUser(dispute);
        if (brandUser != null && profUser != null) {
            platformChatRepo.findConversation(brandUser, profUser).forEach(m -> {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("source", "PLATFORM_WORKFLOW_CHAT");
                item.put("senderType", m.getSender() != null ? m.getSender().getRole().name() : "");
                item.put("senderName", m.getSender() != null ? m.getSender().getFullName() : "");
                item.put("message", m.getMessageText());
                item.put("attachmentUrl", m.getAttachmentFileName() != null && !m.getAttachmentFileName().isBlank()
                        ? ("/api/platform/messages/attachment/" + m.getId()) : null);
                item.put("sentAt", m.getSentAt() != null ? m.getSentAt().toString() : "");
                threadLogs.add(item);
            });
        }
        if (contract != null) {
            for (Map<String, Object> rc : readJsonList(contract.getRevisionCommentsJson())) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("source", "CONTRACT_REVISION_COMMENT");
                item.put("senderType", rc.get("authorRole"));
                item.put("senderName", rc.get("authorName"));
                item.put("message", rc.get("comment"));
                item.put("sentAt", String.valueOf(rc.getOrDefault("createdAt", "")));
                threadLogs.add(item);
            }
        }
        threadLogs.sort(Comparator.comparing(m -> String.valueOf(m.getOrDefault("sentAt", ""))));
        caseFile.put("messageThreadLogs", threadLogs);

        // 3. Uploaded Video Drafts & Deliverables
        List<Map<String, Object>> drafts = new ArrayList<>();
        if (contract != null) {
            contractDeliverableRepo.findByContractIdOrderByIdAsc(contract.getId()).forEach(del -> {
                Map<String, Object> dMap = new LinkedHashMap<>();
                dMap.put("source", "CONTRACT_DELIVERABLE");
                dMap.put("id", del.getId());
                dMap.put("title", del.getTitle());
                dMap.put("deliverableType", del.getDeliverableType());
                dMap.put("status", del.getStatus());
                dMap.put("draftMediaUrl", del.getDraftMediaUrl());
                dMap.put("captionText", del.getCaptionText());
                dMap.put("creatorNotes", del.getCreatorNotes());
                dMap.put("revisionCount", del.getRevisionCount());
                dMap.put("feedbackComments", readJsonList(del.getFeedbackCommentsJson()));
                dMap.put("submittedAt", del.getSubmittedAt() != null ? del.getSubmittedAt().toString() : null);
                dMap.put("approvedAt", del.getApprovedAt() != null ? del.getApprovedAt().toString() : null);
                drafts.add(dMap);
            });
        }
        if (directContract != null) {
            directDeliverableRepo.findByDirectContractId(directContract.getId()).forEach(del -> {
                Map<String, Object> dMap = new LinkedHashMap<>();
                dMap.put("source", "DIRECT_HIRE_DELIVERABLE");
                dMap.put("id", del.getId());
                dMap.put("title", del.getMilestoneTitle());
                dMap.put("status", del.getStatus().name());
                dMap.put("draftMediaUrl", del.getFileUrl());
                dMap.put("creatorNotes", del.getSubmissionNotes());
                dMap.put("revisionNotes", del.getRevisionNotes());
                dMap.put("submittedAt", del.getSubmittedAt() != null ? del.getSubmittedAt().toString() : null);
                drafts.add(dMap);
            });
        } else if (campaign != null) {
            directDeliverableRepo.findByCampaignId(campaign.getId()).forEach(del -> {
                Map<String, Object> dMap = new LinkedHashMap<>();
                dMap.put("source", "CAMPAIGN_DELIVERABLE");
                dMap.put("id", del.getId());
                dMap.put("title", del.getMilestoneTitle());
                dMap.put("status", del.getStatus().name());
                dMap.put("draftMediaUrl", del.getFileUrl());
                dMap.put("creatorNotes", del.getSubmissionNotes());
                dMap.put("submittedAt", del.getSubmittedAt() != null ? del.getSubmittedAt().toString() : null);
                drafts.add(dMap);
            });
        }
        if (dispute.getBrandId() != null && dispute.getTalentId() != null) {
            hireRequestRepo.findByBrandId(dispute.getBrandId()).stream()
                    .filter(hr -> Objects.equals(hr.getTalentId(), dispute.getTalentId())
                            && hr.getDraftUrl() != null && !hr.getDraftUrl().isBlank())
                    .forEach(hr -> {
                        Map<String, Object> dMap = new LinkedHashMap<>();
                        dMap.put("source", "HIRE_REQUEST_DRAFT");
                        dMap.put("id", hr.getId());
                        dMap.put("title", hr.getCampaignTitle() != null ? hr.getCampaignTitle() : "Direct Collaboration Draft");
                        dMap.put("status", hr.getStatus().name());
                        dMap.put("draftMediaUrl", hr.getDraftUrl());
                        dMap.put("submittedAt", hr.getSentAt() != null ? hr.getSentAt().toString() : null);
                        drafts.add(dMap);
                    });
        }
        caseFile.put("uploadedVideoDrafts", drafts);

        // 4. Evidence & Timestamps
        caseFile.put("evidenceFiles", evidenceFiles);

        Map<String, Object> timestamps = new LinkedHashMap<>();
        timestamps.put("disputeCreatedAt", LocalDateTime.now().toString());
        if (contract != null) {
            timestamps.put("contractCreatedAt", contract.getCreatedAt() != null ? contract.getCreatedAt().toString() : null);
            timestamps.put("professionalSignedAt", contract.getProfessionalSignedAt() != null ? contract.getProfessionalSignedAt().toString() : null);
            timestamps.put("brandCountersignedAt", contract.getBrandCountersignedAt() != null ? contract.getBrandCountersignedAt().toString() : null);
        }
        if (campaign != null) {
            timestamps.put("campaignCreatedAt", campaign.getCreatedAt() != null ? campaign.getCreatedAt().toString() : null);
            escrowRepo.findByCampaignId(campaign.getId()).stream().findFirst().ifPresent(e ->
                    timestamps.put("escrowFundedAt", e.getFundedAt() != null ? e.getFundedAt().toString() : null));
        }
        caseFile.put("timestamps", timestamps);
        caseFile.put("integrityHash", sha256Hex(writeJson(caseFile)));
        return caseFile;
    }

    private List<Map<String, Object>> storeEvidenceFiles(String caseCode, MultipartFile[] files) {
        List<Map<String, Object>> list = new ArrayList<>();
        if (files == null || files.length == 0) return list;
        Path dir = Paths.get("uploads", "dispute-evidence", caseCode).toAbsolutePath().normalize();
        try {
            Files.createDirectories(dir);
            for (MultipartFile file : files) {
                if (file == null || file.isEmpty()) continue;
                String original = file.getOriginalFilename() == null ? "evidence.bin"
                        : Paths.get(file.getOriginalFilename()).getFileName().toString().replaceAll("[^a-zA-Z0-9._-]", "_");
                String stored = System.currentTimeMillis() + "_" + UUID.randomUUID().toString().substring(0, 6) + "_" + original;
                Path target = dir.resolve(stored);
                Files.write(target, file.getBytes());
                Map<String, Object> meta = new LinkedHashMap<>();
                meta.put("fileName", original);
                meta.put("url", "/uploads/dispute-evidence/" + caseCode + "/" + stored);
                meta.put("sizeBytes", file.getSize());
                meta.put("contentType", file.getContentType());
                meta.put("uploadedAt", LocalDateTime.now().toString());
                list.add(meta);
            }
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to store dispute evidence files.");
        }
        return list;
    }

    private void verifyViewerAccess(BrandCreatorDispute d, UserAccount user) {
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please sign in first.");
        }
        if (user.getRole() == UserRole.ADMIN) return;
        if (user.getRole() == UserRole.BRAND) {
            Optional<BrandProfile> b = resolveBrandForUser(user);
            if (b.isPresent() && Objects.equals(b.get().getId(), d.getBrandId())) return;
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have access to this dispute.");
        }
        boolean matchesId = user.getId() != null && user.getId().equals(d.getProfessionalUserId());
        boolean matchesEmail = user.getEmail() != null && d.getProfessionalEmail() != null
                && user.getEmail().trim().equalsIgnoreCase(d.getProfessionalEmail().trim());
        if (!matchesId && !matchesEmail) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have access to this dispute.");
        }
    }

    private boolean isProfessionalParty(UserAccount user, BrandProfessionalContract c) {
        boolean matchesId = user.getId() != null && user.getId().equals(c.getProfessionalUserId());
        boolean matchesEmail = user.getEmail() != null && c.getProfessionalEmail() != null
                && user.getEmail().trim().equalsIgnoreCase(c.getProfessionalEmail().trim());
        return matchesId || matchesEmail;
    }

    private Optional<BrandProfile> resolveBrandForUser(UserAccount user) {
        if (user == null || user.getEmail() == null) return Optional.empty();
        Optional<BrandProfile> direct = brandRepo.findByAccountEmailIgnoreCase(user.getEmail().trim());
        if (direct.isPresent()) return direct;
        return teamMemberRepo.findFirstByUserIdAndStatus(user.getId(), "ACTIVE")
                .or(() -> teamMemberRepo.findFirstByEmailIgnoreCaseAndStatus(user.getEmail().trim(), "ACTIVE"))
                .flatMap(tm -> brandRepo.findById(tm.getBrandId()));
    }

    private UserAccount resolveBrandOwnerUser(BrandProfile brand) {
        if (brand == null || brand.getAccountEmail() == null) return null;
        return userRepo.findByEmailAndRole(brand.getAccountEmail().trim().toLowerCase(Locale.ROOT), UserRole.BRAND)
                .or(() -> userRepo.findByEmailAndRole(brand.getAccountEmail().trim(), UserRole.BRAND))
                .orElse(null);
    }

    private UserAccount resolveProfessionalUser(BrandCreatorDispute d) {
        if (d.getProfessionalUserId() != null) {
            UserAccount u = userRepo.findById(d.getProfessionalUserId()).orElse(null);
            if (u != null) return u;
        }
        return resolveUserByEmail(d.getProfessionalEmail()).orElse(null);
    }

    private Optional<UserAccount> resolveUserByEmail(String email) {
        if (email == null || email.isBlank()) return Optional.empty();
        String norm = email.trim().toLowerCase(Locale.ROOT);
        return userRepo.findByEmailAndRole(norm, UserRole.ACTOR)
                .or(() -> userRepo.findByEmailAndRole(norm, UserRole.INFLUENCER));
    }

    private void notifyBothParties(BrandCreatorDispute d, String title, String message, String type) {
        notifyBrandParty(d, type, title, message);
        notifyProfessionalParty(d, title, message, type);
    }

    private void notifyBrandParty(BrandCreatorDispute d, String type, String title, String message) {
        BrandProfile brand = d.getBrandId() != null ? brandRepo.findById(d.getBrandId()).orElse(null) : null;
        notifyBrandWorkspace(brand, type, title, message, d.getId());
    }

    private void notifyBrandWorkspace(BrandProfile brand, String type, String title, String message, Long refId) {
        if (brand == null) return;
        Notification n = new Notification();
        n.setBrandId(brand.getId());
        n.setType(type);
        n.setMessage(message);
        n.setRead(false);
        brandNotifRepo.save(n);

        Set<Long> notifiedUsers = new HashSet<>();
        UserAccount owner = resolveBrandOwnerUser(brand);
        if (owner != null && notifiedUsers.add(owner.getId())) {
            userNotifRepo.save(new VendorNotification(owner, title, message, type, refId));
        }
        for (TeamMember tm : teamMemberRepo.findByBrandId(brand.getId())) {
            if ("ACTIVE".equalsIgnoreCase(tm.getStatus()) && tm.getUserId() != null && notifiedUsers.add(tm.getUserId())) {
                userRepo.findById(tm.getUserId()).ifPresent(u ->
                        userNotifRepo.save(new VendorNotification(u, title, message, type, refId)));
            }
        }
    }

    private void notifyProfessionalParty(BrandCreatorDispute d, String title, String message, String type) {
        UserAccount recipient = resolveProfessionalUser(d);
        if (recipient != null) {
            userNotifRepo.save(new VendorNotification(recipient, title, message, type, d.getId()));
        }
    }

    private void notifyAdmins(String title, String message, String type, Long refId) {
        userRepo.findByRoleInOrderByIdDesc(List.of(UserRole.ADMIN)).forEach(admin ->
                userNotifRepo.save(new VendorNotification(admin, title, message, type, refId)));
    }

    private void appendContractActivity(BrandProfessionalContract c, String action, String actor, String note) {
        List<Map<String, Object>> list = readJsonList(c.getActivityHistoryJson());
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("action", action);
        item.put("actor", actor);
        item.put("note", note);
        item.put("timestamp", LocalDateTime.now().toString());
        list.add(item);
        c.setActivityHistoryJson(writeJson(list));
    }

    private void appendMediationMessage(BrandCreatorDispute d, String senderRole, String senderName, String audience, String message) {
        List<Map<String, Object>> list = readJsonList(d.getMediationMessagesJson());
        list.add(msgEntry(senderRole, senderName, audience, message));
        d.setMediationMessagesJson(writeJson(list));
    }

    private Map<String, Object> msgEntry(String senderRole, String senderName, String audience, String message) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("senderRole", senderRole);
        m.put("senderName", senderName);
        m.put("targetAudience", audience);
        m.put("message", message);
        m.put("timestamp", LocalDateTime.now().toString());
        return m;
    }

    public Map<String, Object> toDto(BrandCreatorDispute d) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", d.getId());
        m.put("caseCode", d.getCaseCode() != null ? d.getCaseCode() : String.format("DSP-%04d", d.getId()));
        m.put("contractId", d.getContractId());
        m.put("campaignId", d.getCampaignId());
        m.put("directContractId", d.getDirectContractId());
        m.put("contextTitle", d.getContextTitle());
        m.put("brandId", d.getBrandId());
        m.put("brandName", d.getBrandName());
        m.put("talentId", d.getTalentId());
        m.put("professionalName", d.getProfessionalName());
        m.put("professionalEmail", d.getProfessionalEmail());
        m.put("professionalUserId", d.getProfessionalUserId());
        m.put("raisedByRole", d.getRaisedByRole());
        m.put("raisedByName", d.getRaisedByName());
        m.put("reason", d.getReason());
        m.put("description", d.getDescription());
        m.put("evidenceUrls", readStringList(d.getEvidenceUrlsJson()));
        m.put("status", d.getStatus());
        m.put("frozen", !STATUS_RESOLVED.equalsIgnoreCase(d.getStatus()));
        m.put("resolutionOutcome", d.getResolutionOutcome());
        m.put("resolutionNotes", d.getResolutionNotes());
        m.put("resolvedBy", d.getResolvedBy());
        m.put("resolvedAt", d.getResolvedAt());
        m.put("underReviewAt", d.getUnderReviewAt());
        m.put("settlementBrandPct", d.getSettlementBrandPct());
        m.put("settlementCreatorPct", d.getSettlementCreatorPct());
        m.put("settlementBrandAmount", d.getSettlementBrandAmount());
        m.put("settlementCreatorAmount", d.getSettlementCreatorAmount());
        m.put("extendedEndDate", d.getExtendedEndDate());
        m.put("immutableCaseFile", readJsonMap(d.getImmutableCaseFileJson()));
        m.put("mediationMessages", readJsonList(d.getMediationMessagesJson()));
        m.put("createdAt", d.getCreatedAt());
        m.put("updatedAt", d.getUpdatedAt());
        return m;
    }

    private List<Map<String, Object>> readJsonList(String json) {
        if (json == null || json.isBlank()) return new ArrayList<>();
        try { return objectMapper.readValue(json, LIST_MAP_TYPE); }
        catch (Exception e) { return new ArrayList<>(); }
    }

    private List<String> readStringList(String json) {
        if (json == null || json.isBlank()) return new ArrayList<>();
        try { return objectMapper.readValue(json, new TypeReference<List<String>>() {}); }
        catch (Exception e) { return new ArrayList<>(); }
    }

    private Map<String, Object> readJsonMap(String json) {
        if (json == null || json.isBlank()) return new LinkedHashMap<>();
        try { return objectMapper.readValue(json, MAP_TYPE); }
        catch (Exception e) { return new LinkedHashMap<>(); }
    }

    private String writeJson(Object obj) {
        try { return objectMapper.writeValueAsString(obj); }
        catch (Exception e) { return "{}"; }
    }

    private static String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    private static String safe(String s) { return s == null ? "" : s; }
}
