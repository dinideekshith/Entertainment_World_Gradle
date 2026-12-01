package com.example.demo.service;

import com.example.demo.model.*;
import com.example.demo.repository.*;
import in.sp.main.entity.CastingCompany;
import in.sp.main.entity.CastingProject;
import in.sp.main.entity.ProjectBudgetItem;
import in.sp.main.repository.CastingCompanyRepository;
import in.sp.main.repository.CastingProjectRepository;
import in.sp.main.repository.ProjectBudgetItemRepository;
import in.sp.main.service.NotificationService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class InvestorWorkspaceService {

    public static final List<String> VALID_MODELS = List.of("Equity", "Revenue Share", "Co-Production", "Debt");
    public static final List<String> DEAL_STAGES = List.of("INTEREST_EXPRESSED", "DUE_DILIGENCE", "TERM_SHEET", "COMMITTED");

    private final InvestorProfileRepository investorProfileRepo;
    private final InvestmentRequestRepository requestRepo;
    private final InvestmentDealRepository dealRepo;
    private final InvestmentDealMessageRepository messageRepo;
    private final CastingProjectRepository projectRepo;
    private final CastingCompanyRepository companyRepo;
    private final UserAccountRepository userAccountRepo;
    private final VendorNotificationRepository vendorNotificationRepo;
    private final NotificationService companyNotificationService;
    private final PortalBridgeService portalBridgeService;
    private final FundraisingRequestRepository fundraisingRepo;
    private final ProjectBudgetItemRepository budgetItemRepo;

    public InvestorWorkspaceService(
            InvestorProfileRepository investorProfileRepo,
            InvestmentRequestRepository requestRepo,
            InvestmentDealRepository dealRepo,
            InvestmentDealMessageRepository messageRepo,
            CastingProjectRepository projectRepo,
            CastingCompanyRepository companyRepo,
            UserAccountRepository userAccountRepo,
            VendorNotificationRepository vendorNotificationRepo,
            NotificationService companyNotificationService,
            PortalBridgeService portalBridgeService,
            FundraisingRequestRepository fundraisingRepo,
            ProjectBudgetItemRepository budgetItemRepo
    ) {
        this.investorProfileRepo = investorProfileRepo;
        this.requestRepo = requestRepo;
        this.dealRepo = dealRepo;
        this.messageRepo = messageRepo;
        this.projectRepo = projectRepo;
        this.companyRepo = companyRepo;
        this.userAccountRepo = userAccountRepo;
        this.vendorNotificationRepo = vendorNotificationRepo;
        this.companyNotificationService = companyNotificationService;
        this.portalBridgeService = portalBridgeService;
        this.fundraisingRepo = fundraisingRepo;
        this.budgetItemRepo = budgetItemRepo;
    }

    // ==================== INVESTOR DASHBOARD & PROFILE ====================

    @Transactional
    public Map<String, Object> getInvestorDashboard(UserAccount investorUser) {
        InvestorProfile profile = portalBridgeService.ensureInvestorProfileForUser(investorUser);
        profile.setVerified(investorUser.getVerificationStatus() == VerificationStatus.APPROVED && !investorUser.isSuspended());

        List<Map<String, Object>> requests = listInvestorRequests(investorUser);
        List<Map<String, Object>> marketplace = listOpenProjects(null, null, null, null, null);
        List<Map<String, Object>> deals = listInvestorDeals(investorUser);
        List<VendorNotification> notifs = vendorNotificationRepo.findByRecipientOrderByCreatedAtDesc(investorUser);

        BigDecimal totalCommitted = dealRepo.findByInvestorUserIdOrderByUpdatedAtDescIdDesc(investorUser.getId()).stream()
                .filter(d -> "COMMITTED".equalsIgnoreCase(d.getDealStage()) && d.getCommittedAmount() != null)
                .map(InvestmentDeal::getCommittedAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> kpis = new LinkedHashMap<>();
        kpis.put("directRequestsReceived", requests.size());
        kpis.put("openProjectsAvailable", marketplace.size());
        kpis.put("activeDeals", deals.size());
        kpis.put("totalCommittedCapital", totalCommitted);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("kpis", kpis);
        out.put("profile", toProfileMap(profile, investorUser));
        out.put("requests", requests);
        out.put("marketplace", marketplace);
        out.put("deals", deals);
        out.put("notifications", notifs.stream().map(this::toNotifMap).toList());
        out.put("unreadNotifications", notifs.stream().filter(n -> !n.isReadFlag()).count());
        return out;
    }

    public Map<String, Object> getProfile(UserAccount investorUser) {
        InvestorProfile profile = portalBridgeService.ensureInvestorProfileForUser(investorUser);
        return toProfileMap(profile, investorUser);
    }

    @Transactional
    public Map<String, Object> updateProfile(UserAccount investorUser, Map<String, Object> body) {
        InvestorProfile profile = portalBridgeService.ensureInvestorProfileForUser(investorUser);

        String invName = str(body.get("investorName"));
        if (!invName.isBlank()) {
            profile.setInvestorName(truncate(invName, 150));
            investorUser.setFullName(truncate(invName, 120));
        }
        if (body.containsKey("firmName")) {
            String firm = truncate(str(body.get("firmName")), 150);
            profile.setFirmName(firm);
            investorUser.setOrganizationName(firm.isBlank() ? investorUser.getFullName() : firm);
        }
        BigDecimal minT = parseBigDecimal(body.get("minTicketSize"));
        BigDecimal maxT = parseBigDecimal(body.get("maxTicketSize"));
        if (minT != null) profile.setMinTicketSize(minT.max(BigDecimal.ZERO));
        if (maxT != null) profile.setMaxTicketSize(maxT.max(BigDecimal.ZERO));
        if (profile.getMaxTicketSize() != null && profile.getMinTicketSize() != null
                && profile.getMaxTicketSize().compareTo(BigDecimal.ZERO) > 0
                && profile.getMinTicketSize().compareTo(profile.getMaxTicketSize()) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Minimum ticket size cannot exceed maximum ticket size.");
        }

        if (body.containsKey("preferredGenres")) {
            Object rawGenres = body.get("preferredGenres");
            if (rawGenres instanceof Collection<?> col) {
                profile.setPreferredGenres(col.stream().map(String::valueOf).map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.joining(", ")));
            } else {
                profile.setPreferredGenres(truncate(str(rawGenres), 600));
            }
        }
        if (body.containsKey("investmentModel")) {
            String model = str(body.get("investmentModel"));
            if (!model.isBlank()) {
                String canonical = VALID_MODELS.stream().filter(m -> m.equalsIgnoreCase(model)).findFirst()
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported investment model: " + model));
                profile.setInvestmentModel(canonical);
                investorUser.setProfessionalCategory(canonical);
            }
        }
        if (body.containsKey("bio")) {
            String bio = truncate(str(body.get("bio")), 2000);
            profile.setBio(bio);
            investorUser.setPortfolioOrBio(truncate(bio, 500));
        }
        if (body.containsKey("city")) {
            String city = truncate(str(body.get("city")), 80);
            profile.setCity(city);
            investorUser.setCity(city);
        }
        if (body.containsKey("websiteUrl")) {
            profile.setWebsiteUrl(truncate(str(body.get("websiteUrl")), 255));
        }
        profile.setVerified(investorUser.getVerificationStatus() == VerificationStatus.APPROVED && !investorUser.isSuspended());
        profile.setUpdatedAt(LocalDateTime.now());

        userAccountRepo.save(investorUser);
        InvestorProfile saved = investorProfileRepo.save(profile);
        return toProfileMap(saved, investorUser);
    }

    // ==================== DIRECT REQUESTS INBOX ====================

    public List<Map<String, Object>> listInvestorRequests(UserAccount investorUser) {
        List<InvestmentRequest> rows = requestRepo.findByInvestorUserIdOrderByIdDesc(investorUser.getId());
        return enrichRequests(rows);
    }

    @Transactional
    public Map<String, Object> respondToRequest(UserAccount investorUser, Long requestId, String actionRaw, String note) {
        InvestmentRequest req = requestRepo.findByIdAndInvestorUserId(requestId, investorUser.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Investment request not found."));
        String action = str(actionRaw).toUpperCase(Locale.ROOT);
        CastingProject project = projectRepo.findById(req.getProjectId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Linked project not found."));
        CastingCompany company = companyRepo.findById(req.getCastingCompanyId()).orElse(null);
        InvestorProfile invProfile = portalBridgeService.ensureInvestorProfileForUser(investorUser);
        String invDisplay = nonBlank(invProfile.getFirmName(), invProfile.getInvestorName());

        req.setInvestorResponseNote(truncate(str(note), 1500));
        req.setUpdatedAt(LocalDateTime.now());

        InvestmentDeal deal = null;
        switch (action) {
            case "ACCEPT", "ACCEPT_OPEN_DEAL_ROOM" -> {
                req.setStatus("ACCEPTED");
                deal = dealRepo.findByProjectIdAndInvestorUserId(project.getId(), investorUser.getId())
                        .orElseGet(() -> createNewDeal(project, req.getCastingCompanyId(), investorUser.getId(), req.getId(),
                                "INTEREST_EXPRESSED", BigDecimal.ZERO, req.getProposedTerms(), note));
                if ("INTEREST_EXPRESSED".equalsIgnoreCase(deal.getDealStage())) {
                    deal.setDealStage("DUE_DILIGENCE");
                }
                if (deal.getInvestmentRequestId() == null) deal.setInvestmentRequestId(req.getId());
                if (notBlank(note)) deal.setNotes(truncate(note, 2000));
                deal.setUpdatedAt(LocalDateTime.now());
                deal = dealRepo.save(deal);

                if (notBlank(note)) {
                    saveDealMessageInternal(deal, investorUser.getId(), invDisplay, "Investor", note);
                }
                notifyCompanyParties(company, "Investment Pitch Accepted",
                        invDisplay + " accepted your pitch for '" + project.getProjectTitle() + "' and opened a Deal Room.",
                        "INVESTMENT_REQUEST_ACCEPTED", deal.getId());
            }
            case "REQUEST_INFO", "MORE_INFO", "MORE_INFO_REQUESTED" -> {
                req.setStatus("MORE_INFO_REQUESTED");
                notifyCompanyParties(company, "More Information Requested",
                        invDisplay + " requested additional details for '" + project.getProjectTitle() + "'."
                                + (notBlank(note) ? " Note: " + note : ""),
                        "INVESTMENT_REQUEST_INFO", req.getId());
            }
            case "DECLINE" -> {
                req.setStatus("DECLINED");
                notifyCompanyParties(company, "Investment Pitch Declined",
                        invDisplay + " declined the investment request for '" + project.getProjectTitle() + "'."
                                + (notBlank(note) ? " Note: " + note : ""),
                        "INVESTMENT_REQUEST_DECLINED", req.getId());
            }
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported action: " + actionRaw);
        }

        requestRepo.save(req);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("request", enrichRequests(List.of(req)).get(0));
        if (deal != null) {
            out.put("deal", enrichDeals(List.of(deal)).get(0));
        }
        return out;
    }

    // ==================== LIVE PROJECT MARKETPLACE ====================

    public List<Map<String, Object>> listOpenProjects(String q, String genre, BigDecimal minTicket, BigDecimal maxTicket, String productionStage) {
        Map<Long, CastingCompany> activeCompanies = companyRepo.findAll().stream()
                .filter(c -> !"Suspended".equalsIgnoreCase(c.getAccountSuspension()) && "Approved".equalsIgnoreCase(c.getAccountStatus()))
                .collect(Collectors.toMap(CastingCompany::getId, Function.identity()));

        String qF = str(q).toLowerCase(Locale.ROOT);
        String gF = str(genre).toLowerCase(Locale.ROOT);
        String sF = str(productionStage).toLowerCase(Locale.ROOT);

        return projectRepo.findByOpenForInvestmentTrueOrderByPostedDateDescIdDesc().stream()
                .filter(p -> activeCompanies.containsKey(p.getCompanyId()))
                .filter(p -> "APPROVED".equalsIgnoreCase(p.getFundraisingApprovalStatus()))
                .filter(p -> !"INVITE_ONLY".equalsIgnoreCase(p.getInvestmentVisibility()))
                .filter(p -> !"CLOSED".equalsIgnoreCase(p.getStatus()) && !"CANCELLED".equalsIgnoreCase(p.getStatus()))
                .filter(p -> {
                    CastingCompany c = activeCompanies.get(p.getCompanyId());
                    if (!qF.isBlank()) {
                        String hay = String.join(" ",
                                nonBlank(p.getProjectTitle(), ""),
                                nonBlank(p.getLogline(), ""),
                                nonBlank(p.getProjectDetails(), ""),
                                nonBlank(p.getTags(), ""),
                                nonBlank(p.getProjectLanguage(), ""),
                                c.getCompanyName()
                        ).toLowerCase(Locale.ROOT);
                        if (!hay.contains(qF)) return false;
                    }
                    if (!gF.isBlank()) {
                        String genreHay = String.join(" ",
                                nonBlank(p.getProjectType(), ""),
                                nonBlank(p.getTags(), ""),
                                nonBlank(p.getLogline(), ""),
                                nonBlank(p.getProjectDetails(), "")
                        ).toLowerCase(Locale.ROOT);
                        if (!genreHay.contains(gF)) return false;
                    }
                    if (!sF.isBlank()) {
                        String st = nonBlank(p.getProductionStage(), nonBlank(p.getProjectStage(), "")).toLowerCase(Locale.ROOT);
                        if (!st.contains(sF)) return false;
                    }
                    BigDecimal goal = p.getFundingGoal() != null ? p.getFundingGoal() : BigDecimal.ZERO;
                    if (minTicket != null && goal.compareTo(BigDecimal.ZERO) > 0 && goal.compareTo(minTicket) < 0) return false;
                    if (maxTicket != null && maxTicket.compareTo(BigDecimal.ZERO) > 0 && goal.compareTo(maxTicket) > 0) return false;
                    return true;
                })
                .map(p -> toMarketplaceProjectMap(p, activeCompanies.get(p.getCompanyId())))
                .toList();
    }

    @Transactional
    public Map<String, Object> expressInterestOrCommit(UserAccount investorUser, Long projectId, Map<String, Object> body) {
        CastingProject project = projectRepo.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found."));
        if (!project.isOpenForInvestment() || !"APPROVED".equalsIgnoreCase(project.getFundraisingApprovalStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This project is not approved and open for investment.");
        }
        CastingCompany company = companyRepo.findById(project.getCompanyId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Casting studio not found."));

        boolean commitFunds = Boolean.TRUE.equals(body.get("commitFunds")) || "COMMITTED".equalsIgnoreCase(str(body.get("dealStage")));
        BigDecimal parsedCommit = parseBigDecimal(body.get("committedAmount"));
        final BigDecimal commitAmount = (parsedCommit == null || parsedCommit.compareTo(BigDecimal.ZERO) < 0)
                ? BigDecimal.ZERO : parsedCommit;
        if (commitFunds && commitAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Committed amount must be greater than zero.");
        }

        String terms = str(body.get("agreedTerms"));
        String notes = str(body.get("notes"));
        String targetStage = commitFunds ? "COMMITTED" : "INTEREST_EXPRESSED";

        InvestmentDeal deal = dealRepo.findByProjectIdAndInvestorUserId(projectId, investorUser.getId())
                .orElseGet(() -> createNewDeal(project, company.getId(), investorUser.getId(), null,
                        targetStage, commitAmount, terms, notes));

        if (commitFunds) {
            deal.setDealStage("COMMITTED");
            deal.setCommittedAmount(commitAmount);
        }
        if (!terms.isBlank()) deal.setAgreedTerms(truncate(terms, 1500));
        if (!notes.isBlank()) deal.setNotes(truncate(notes, 2000));
        deal.setUpdatedAt(LocalDateTime.now());
        InvestmentDeal saved = dealRepo.save(deal);

        InvestorProfile invProfile = portalBridgeService.ensureInvestorProfileForUser(investorUser);
        String invDisplay = nonBlank(invProfile.getFirmName(), invProfile.getInvestorName());
        if (!notes.isBlank()) {
            saveDealMessageInternal(saved, investorUser.getId(), invDisplay, "Investor", notes);
        }

        recomputeProjectAmountRaised(projectId);

        String title = commitFunds ? "New Capital Commitment Received" : "Investor Interest Expressed";
        String msg = commitFunds
                ? invDisplay + " committed ₹" + commitAmount.toPlainString() + " to '" + project.getProjectTitle() + "'."
                : invDisplay + " expressed interest in '" + project.getProjectTitle() + "' and opened a Deal Room.";
        notifyCompanyParties(company, title, msg, "INVESTMENT_DEAL_UPDATE", saved.getId());

        return enrichDeals(List.of(saved)).get(0);
    }

    // ==================== ACTIVE DEALS & DEAL ROOM ====================

    public List<Map<String, Object>> listInvestorDeals(UserAccount investorUser) {
        return enrichDeals(dealRepo.findByInvestorUserIdOrderByUpdatedAtDescIdDesc(investorUser.getId()));
    }

    @Transactional
    public Map<String, Object> updateDealStage(UserAccount investorUser, Long dealId, Map<String, Object> body) {
        InvestmentDeal deal = dealRepo.findByIdAndInvestorUserId(dealId, investorUser.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Deal not found."));

        String requestedStage = str(body.get("dealStage")).toUpperCase(Locale.ROOT);
        if (!DEAL_STAGES.contains(requestedStage)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid dealStage. Allowed: " + DEAL_STAGES);
        }

        BigDecimal amt = parseBigDecimal(body.get("committedAmount"));
        if (amt != null) {
            if (amt.compareTo(BigDecimal.ZERO) < 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Committed amount cannot be negative.");
            }
            deal.setCommittedAmount(amt);
        }
        if ("COMMITTED".equals(requestedStage)
                && (deal.getCommittedAmount() == null || deal.getCommittedAmount().compareTo(BigDecimal.ZERO) <= 0)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a positive committed amount before marking deal as Committed.");
        }

        deal.setDealStage(requestedStage);
        if (body.containsKey("agreedTerms")) deal.setAgreedTerms(truncate(str(body.get("agreedTerms")), 1500));
        if (body.containsKey("notes")) deal.setNotes(truncate(str(body.get("notes")), 2000));
        deal.setUpdatedAt(LocalDateTime.now());
        InvestmentDeal saved = dealRepo.save(deal);

        recomputeProjectAmountRaised(saved.getProjectId());

        CastingProject project = projectRepo.findById(saved.getProjectId()).orElse(null);
        CastingCompany company = companyRepo.findById(saved.getCastingCompanyId()).orElse(null);
        InvestorProfile invProfile = portalBridgeService.ensureInvestorProfileForUser(investorUser);
        String invDisplay = nonBlank(invProfile.getFirmName(), invProfile.getInvestorName());
        String projName = project != null ? project.getProjectTitle() : "Project #" + saved.getProjectId();

        notifyCompanyParties(company, "Deal Stage Updated: " + requestedStage.replace("_", " "),
                invDisplay + " moved '" + projName + "' to " + requestedStage.replace("_", " ")
                        + ("COMMITTED".equals(requestedStage) ? " (Committed ₹" + saved.getCommittedAmount().toPlainString() + ")" : ""),
                "INVESTMENT_DEAL_STAGE", saved.getId());

        return enrichDeals(List.of(saved)).get(0);
    }

    public List<Map<String, Object>> listDealMessagesForInvestor(UserAccount investorUser, Long dealId) {
        dealRepo.findByIdAndInvestorUserId(dealId, investorUser.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Deal not found."));
        return listDealMessagesRaw(dealId);
    }

    @Transactional
    public Map<String, Object> postDealMessageAsInvestor(UserAccount investorUser, Long dealId, String textRaw) {
        InvestmentDeal deal = dealRepo.findByIdAndInvestorUserId(dealId, investorUser.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Deal not found."));
        String text = str(textRaw);
        if (text.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message cannot be empty.");

        InvestorProfile invProfile = portalBridgeService.ensureInvestorProfileForUser(investorUser);
        String senderDisplay = nonBlank(invProfile.getFirmName(), invProfile.getInvestorName());
        InvestmentDealMessage saved = saveDealMessageInternal(deal, investorUser.getId(), senderDisplay, "Investor", text);

        CastingCompany company = companyRepo.findById(deal.getCastingCompanyId()).orElse(null);
        notifyCompanyParties(company, "New Deal Room Note",
                senderDisplay + ": " + truncate(text, 140),
                "DEAL_ROOM_MESSAGE", deal.getId());

        return toMessageMap(saved);
    }

    // ==================== CASTING COMPANY -> INVESTOR FLOWS ====================

    public List<Map<String, Object>> browseInvestors(String q, String genre, String investmentModel, BigDecimal minTicket, BigDecimal maxTicket) {
        String qF = str(q).toLowerCase(Locale.ROOT);
        String gF = str(genre).toLowerCase(Locale.ROOT);
        String mF = str(investmentModel).toLowerCase(Locale.ROOT);

        return userAccountRepo.findByRoleInOrderByIdDesc(List.of(UserRole.INVESTOR)).stream()
                .filter(u -> !u.isSuspended() && u.getVerificationStatus() != VerificationStatus.REJECTED)
                .map(u -> {
                    InvestorProfile p = portalBridgeService.ensureInvestorProfileForUser(u);
                    Map<String, Object> m = toProfileMap(p, u);
                    m.put("investorUserId", u.getId());
                    return m;
                })
                .filter(m -> {
                    if (!qF.isBlank()) {
                        String hay = (m.get("investorName") + " " + m.get("firmName") + " " + m.get("city") + " " + m.get("bio") + " " + m.get("preferredGenres")).toLowerCase(Locale.ROOT);
                        if (!hay.contains(qF)) return false;
                    }
                    if (!gF.isBlank()) {
                        if (!String.valueOf(m.get("preferredGenres")).toLowerCase(Locale.ROOT).contains(gF)) return false;
                    }
                    if (!mF.isBlank()) {
                        if (!String.valueOf(m.get("investmentModel")).toLowerCase(Locale.ROOT).contains(mF)) return false;
                    }
                    BigDecimal pMin = (BigDecimal) m.get("minTicketSize");
                    BigDecimal pMax = (BigDecimal) m.get("maxTicketSize");
                    if (minTicket != null && pMax != null && pMax.compareTo(BigDecimal.ZERO) > 0 && pMax.compareTo(minTicket) < 0) return false;
                    if (maxTicket != null && maxTicket.compareTo(BigDecimal.ZERO) > 0 && pMin != null && pMin.compareTo(maxTicket) > 0) return false;
                    return true;
                })
                .toList();
    }

    @Transactional
    public Map<String, Object> sendDirectPitch(CastingCompany company, Map<String, Object> body) {
        Long projectId = parseLong(body.get("projectId"));
        Long investorUserId = parseLong(body.get("investorUserId"));
        BigDecimal askAmount = parseBigDecimal(body.get("askAmount"));
        String proposedTerms = str(body.get("proposedTerms"));
        String pitchMessage = str(body.get("pitchMessage"));

        if (projectId == null || investorUserId == null || askAmount == null || askAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Valid projectId, investorUserId, and positive askAmount are required.");
        }
        CastingProject project = projectRepo.findByIdAndCompanyId(projectId, company.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found for your casting company."));
        UserAccount investor = userAccountRepo.findById(investorUserId)
                .filter(u -> u.getRole() == UserRole.INVESTOR && !u.isSuspended())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Target investor account not found."));

        InvestmentRequest req = new InvestmentRequest();
        req.setRequestCode("INV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
        req.setProjectId(project.getId());
        req.setCastingCompanyId(company.getId());
        req.setInvestorUserId(investor.getId());
        req.setAskAmount(askAmount);
        req.setProposedTerms(truncate(proposedTerms, 1500));
        req.setPitchMessage(truncate(pitchMessage, 3000));
        req.setStatus("PENDING");
        req.setCreatedAt(LocalDateTime.now());
        req.setUpdatedAt(LocalDateTime.now());
        InvestmentRequest saved = requestRepo.save(req);

        VendorNotification invNotif = new VendorNotification(
                investor,
                "New Investment Pitch: " + project.getProjectTitle(),
                company.getCompanyName() + " sent you a direct pitch requesting ₹" + askAmount.toPlainString() + ".",
                "COMPANY_PITCH",
                saved.getId()
        );
        vendorNotificationRepo.save(invNotif);

        companyNotificationService.notifyCompany(
                company.getId(),
                company.getCompanyEmail(),
                "Investment Request Sent",
                "Sent pitch for '" + project.getProjectTitle() + "' to " + investor.getFullName() + "."
        );

        return enrichRequests(List.of(saved)).get(0);
    }

    public List<Map<String, Object>> listCompanyRequests(CastingCompany company) {
        return enrichRequests(requestRepo.findByCastingCompanyIdOrderByIdDesc(company.getId()));
    }

    public List<Map<String, Object>> listCompanyDeals(CastingCompany company) {
        return enrichDeals(dealRepo.findByCastingCompanyIdOrderByUpdatedAtDescIdDesc(company.getId()));
    }

    public List<Map<String, Object>> listDealMessagesForCompany(CastingCompany company, Long dealId) {
        dealRepo.findByIdAndCastingCompanyId(dealId, company.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Deal not found for your company."));
        return listDealMessagesRaw(dealId);
    }

    @Transactional
    public Map<String, Object> postDealMessageAsCompany(CastingCompany company, Long dealId, String textRaw) {
        InvestmentDeal deal = dealRepo.findByIdAndCastingCompanyId(dealId, company.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Deal not found for your company."));
        String text = str(textRaw);
        if (text.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message cannot be empty.");

        UserAccount companyUser = userAccountRepo.findByEmailAndRole(company.getCompanyEmail().toLowerCase(Locale.ROOT), UserRole.CASTING).orElse(null);
        InvestmentDealMessage saved = saveDealMessageInternal(deal, companyUser != null ? companyUser.getId() : null,
                company.getCompanyName(), "Casting Company", text);

        userAccountRepo.findById(deal.getInvestorUserId()).ifPresent(inv -> {
            VendorNotification vn = new VendorNotification(
                    inv,
                    "Deal Room Message: " + company.getCompanyName(),
                    truncate(text, 160),
                    "DEAL_ROOM_MESSAGE",
                    deal.getId()
            );
            vendorNotificationRepo.save(vn);
        });

        return toMessageMap(saved);
    }

    @Transactional
    public void notifyInvestorsOfOpenProject(CastingProject project, CastingCompany company) {
        if (project == null || !project.isOpenForInvestment() || !"APPROVED".equalsIgnoreCase(project.getFundraisingApprovalStatus())) return;
        List<UserAccount> investors = userAccountRepo.findByRoleInOrderByIdDesc(List.of(UserRole.INVESTOR)).stream()
                .filter(u -> !u.isSuspended() && u.getVerificationStatus() != VerificationStatus.REJECTED)
                .toList();
        for (UserAccount inv : investors) {
            VendorNotification n = new VendorNotification(
                    inv,
                    "New Project Open for Investment: " + project.getProjectTitle(),
                    company.getCompanyName() + " published '" + project.getProjectTitle()
                            + "' seeking ₹" + (project.getFundingGoal() != null ? project.getFundingGoal().toPlainString() : "0") + ".",
                    "PROJECT_OPEN_FOR_INVESTMENT",
                    project.getId()
            );
            vendorNotificationRepo.save(n);
        }
    }

    // ==================== FUNDRAISING REQUESTS & ADMIN APPROVAL ====================

    @Transactional
    public Map<String, Object> submitFundraisingRequest(CastingCompany company, Map<String, Object> body) {
        Long projectId = parseLong(body.get("projectId"));
        if (projectId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "projectId is required.");
        }
        CastingProject project = projectRepo.findByIdAndCompanyId(projectId, company.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found for your casting company."));

        boolean requiresInvestment = body.containsKey("requiresExternalInvestment")
                ? Boolean.TRUE.equals(body.get("requiresExternalInvestment")) || "true".equalsIgnoreCase(str(body.get("requiresExternalInvestment")))
                : project.isRequiresExternalInvestment();
        if (!requiresInvestment) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "External investment must be enabled before submitting a fundraising request.");
        }

        BigDecimal totalBudget = parseBigDecimal(body.get("totalProjectBudget"));
        if (totalBudget == null) totalBudget = project.getTotalEstimatedBudget();
        BigDecimal alreadyRaised = parseBigDecimal(body.get("alreadyRaisedAmount"));
        if (alreadyRaised == null) alreadyRaised = project.getAlreadyRaisedAmount() != null ? project.getAlreadyRaisedAmount() : BigDecimal.ZERO;
        BigDecimal requiredAmt = parseBigDecimal(body.get("requiredInvestmentAmount"));
        if (requiredAmt == null) requiredAmt = parseBigDecimal(body.get("fundingGoal"));
        if (requiredAmt == null) requiredAmt = project.getRequiredInvestmentAmount() != null ? project.getRequiredInvestmentAmount() : project.getFundingGoal();
        if (requiredAmt == null || requiredAmt.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Required investment amount must be greater than zero.");
        }

        String purpose = nonBlank(str(body.get("investmentPurpose")), nonBlank(project.getInvestmentPurpose(), "Movie production & casting"));
        String proposal = nonBlank(str(body.get("investmentProposal")), nonBlank(project.getInvestmentProposal(), project.getLogline()));
        String expectedReturns = nonBlank(str(body.get("expectedReturns")), nonBlank(project.getExpectedReturns(), project.getEquityOrRevShareTerms()));
        String proposedTerms = nonBlank(str(body.get("proposedTerms")), nonBlank(expectedReturns, "Equity / Revenue Share"));
        String visibility = nonBlank(str(body.get("investmentVisibility")), nonBlank(project.getInvestmentVisibility(), "PUBLIC")).toUpperCase(Locale.ROOT);
        if (!Set.of("PUBLIC", "INVITE_ONLY").contains(visibility)) visibility = "PUBLIC";

        java.time.LocalDate deadline = project.getFundingDeadline();
        String dlStr = str(body.get("fundingDeadline"));
        if (!dlStr.isBlank()) {
            deadline = java.time.LocalDate.parse(dlStr);
        }

        // Sync project fields and enforce Admin approval gate (never auto-publish)
        project.setRequiresExternalInvestment(true);
        project.setTotalEstimatedBudget(totalBudget);
        project.setAlreadyRaisedAmount(alreadyRaised);
        project.setRequiredInvestmentAmount(requiredAmt);
        project.setFundingGoal(requiredAmt);
        project.setInvestmentPurpose(truncate(purpose, 1000));
        project.setInvestmentProposal(proposal);
        project.setExpectedReturns(truncate(expectedReturns, 1000));
        project.setEquityOrRevShareTerms(truncate(proposedTerms, 1000));
        project.setInvestmentVisibility(visibility);
        project.setFundingDeadline(deadline);
        project.setOpenForInvestment(false);
        project.setFundraisingApprovalStatus("PENDING_APPROVAL");
        project.setFundraisingSubmittedAt(LocalDateTime.now());
        projectRepo.save(project);

        FundraisingRequest fr = fundraisingRepo.findTopByProjectIdOrderByIdDesc(project.getId())
                .filter(existing -> "PENDING_APPROVAL".equalsIgnoreCase(existing.getStatus()))
                .orElseGet(FundraisingRequest::new);
        fr.setProject(project);
        fr.setCompany(company);
        fr.setTotalProjectBudget(totalBudget);
        fr.setAlreadyRaisedAmount(alreadyRaised);
        fr.setRequiredInvestmentAmount(requiredAmt);
        fr.setInvestmentPurpose(truncate(purpose, 1000));
        fr.setFundingDeadline(deadline);
        fr.setInvestmentProposal(proposal);
        fr.setExpectedReturns(truncate(expectedReturns, 1000));
        fr.setProposedTerms(truncate(proposedTerms, 1000));
        fr.setInvestmentVisibility(visibility);
        fr.setStatus("PENDING_APPROVAL");
        fr.setSubmittedAt(LocalDateTime.now());
        fr.setUpdatedAt(LocalDateTime.now());
        FundraisingRequest saved = fundraisingRepo.save(fr);

        final BigDecimal reqAmountFinal = requiredAmt;
        userAccountRepo.findByRoleInOrderByIdDesc(List.of(UserRole.ADMIN)).forEach(admin ->
                vendorNotificationRepo.save(new VendorNotification(
                        admin,
                        "Fundraising Approval Needed: " + project.getProjectTitle(),
                        company.getCompanyName() + " submitted a fundraising request for ₹" + reqAmountFinal.toPlainString() + ".",
                        "FUNDRAISING_APPROVAL",
                        saved.getId()
                )));

        companyNotificationService.notifyCompany(company.getId(), company.getCompanyEmail(),
                "Fundraising Request Submitted",
                "Fundraising request for '" + project.getProjectTitle() + "' (₹" + requiredAmt.toPlainString() + ") is pending Admin approval.");

        return toFundraisingRequestMap(saved);
    }

    public List<Map<String, Object>> listCompanyFundraisingRequests(CastingCompany company) {
        return fundraisingRepo.findByCompanyIdOrderBySubmittedAtDescIdDesc(company.getId()).stream()
                .map(this::toFundraisingRequestMap)
                .toList();
    }

    public List<Map<String, Object>> listAdminFundraisingRequests(String statusFilter) {
        List<FundraisingRequest> rows = (statusFilter != null && !statusFilter.isBlank() && !"ALL".equalsIgnoreCase(statusFilter))
                ? fundraisingRepo.findByStatusIgnoreCaseOrderBySubmittedAtDescIdDesc(statusFilter.trim())
                : fundraisingRepo.findAllByOrderBySubmittedAtDescIdDesc();
        return rows.stream().map(this::toFundraisingRequestMap).toList();
    }

    @Transactional
    public Map<String, Object> reviewFundraisingRequest(UserAccount admin, Long requestId, boolean approved, String remarks) {
        FundraisingRequest fr = fundraisingRepo.findById(requestId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Fundraising request not found."));
        CastingProject project = fr.getProject();
        CastingCompany company = fr.getCompany();

        String status = approved ? "APPROVED" : "REJECTED";
        fr.setStatus(status);
        fr.setAdminRemarks(truncate(str(remarks), 1000));
        fr.setReviewedBy(admin.getFullName() + " (" + admin.getEmail() + ")");
        fr.setReviewedAt(LocalDateTime.now());
        fr.setUpdatedAt(LocalDateTime.now());
        FundraisingRequest saved = fundraisingRepo.save(fr);

        project.setFundraisingApprovalStatus(status);
        project.setFundraisingAdminRemarks(fr.getAdminRemarks());
        project.setFundraisingReviewedBy(fr.getReviewedBy());
        project.setFundraisingReviewedAt(fr.getReviewedAt());
        project.setOpenForInvestment(approved);
        if (approved && project.getFundingGoal() == null) {
            project.setFundingGoal(fr.getRequiredInvestmentAmount());
        }
        projectRepo.save(project);

        notifyCompanyParties(company,
                "Fundraising Request " + status + ": " + project.getProjectTitle(),
                approved
                        ? "Approved by Admin! Your project is now live on the Investor Dashboard."
                        : "Rejected by Admin." + (notBlank(remarks) ? " Remarks: " + remarks : ""),
                "FUNDRAISING_" + status,
                saved.getId());

        if (approved) {
            notifyInvestorsOfOpenProject(project, company);
        }
        return toFundraisingRequestMap(saved);
    }

    public List<Map<String, Object>> getProjectBudgetBreakdown(Long projectId) {
        return budgetItemRepo.findByProjectIdOrderByIdDesc(projectId).stream().map(b -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", b.getId());
            m.put("category", b.getCategory());
            m.put("lineItemTitle", b.getLineItemTitle());
            m.put("allocatedAmount", b.getAllocatedAmount());
            m.put("spentAmount", b.getSpentAmount());
            m.put("notes", nonBlank(b.getNotes(), ""));
            return m;
        }).toList();
    }

    private Map<String, Object> toFundraisingRequestMap(FundraisingRequest fr) {
        CastingProject p = fr.getProject();
        CastingCompany c = fr.getCompany();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", fr.getId());
        m.put("projectId", p != null ? p.getId() : null);
        m.put("projectTitle", p != null ? p.getProjectTitle() : "");
        m.put("genre", p != null ? nonBlank(p.getGenre(), nonBlank(p.getProjectType(), "")) : "");
        m.put("companyId", c != null ? c.getId() : null);
        m.put("companyName", c != null ? c.getCompanyName() : "");
        m.put("totalProjectBudget", fr.getTotalProjectBudget() != null ? fr.getTotalProjectBudget() : BigDecimal.ZERO);
        m.put("alreadyRaisedAmount", fr.getAlreadyRaisedAmount() != null ? fr.getAlreadyRaisedAmount() : BigDecimal.ZERO);
        m.put("requiredInvestmentAmount", fr.getRequiredInvestmentAmount() != null ? fr.getRequiredInvestmentAmount() : BigDecimal.ZERO);
        m.put("investmentPurpose", nonBlank(fr.getInvestmentPurpose(), ""));
        m.put("fundingDeadline", fr.getFundingDeadline() != null ? fr.getFundingDeadline().toString() : "");
        m.put("investmentProposal", nonBlank(fr.getInvestmentProposal(), ""));
        m.put("expectedReturns", nonBlank(fr.getExpectedReturns(), ""));
        m.put("proposedTerms", nonBlank(fr.getProposedTerms(), ""));
        m.put("investmentVisibility", nonBlank(fr.getInvestmentVisibility(), "PUBLIC"));
        m.put("status", fr.getStatus());
        m.put("adminRemarks", nonBlank(fr.getAdminRemarks(), ""));
        m.put("reviewedBy", nonBlank(fr.getReviewedBy(), ""));
        m.put("submittedAt", fr.getSubmittedAt() != null ? fr.getSubmittedAt().toString() : "");
        m.put("reviewedAt", fr.getReviewedAt() != null ? fr.getReviewedAt().toString() : "");
        return m;
    }

    // ==================== SHARED HELPERS ====================

    private InvestmentDeal createNewDeal(
            CastingProject project,
            Long companyId,
            Long investorUserId,
            Long requestId,
            String stage,
            BigDecimal amount,
            String terms,
            String notes
    ) {
        InvestmentDeal deal = new InvestmentDeal();
        deal.setDealCode("DEAL-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
        deal.setProjectId(project.getId());
        deal.setCastingCompanyId(companyId);
        deal.setInvestorUserId(investorUserId);
        deal.setInvestmentRequestId(requestId);
        deal.setDealStage(stage);
        deal.setCommittedAmount(amount != null ? amount : BigDecimal.ZERO);
        deal.setAgreedTerms(truncate(notBlank(terms) ? terms : nonBlank(project.getEquityOrRevShareTerms(), ""), 1500));
        deal.setNotes(truncate(str(notes), 2000));
        deal.setCreatedAt(LocalDateTime.now());
        deal.setUpdatedAt(LocalDateTime.now());
        return deal;
    }

    private void recomputeProjectAmountRaised(Long projectId) {
        CastingProject project = projectRepo.findById(projectId).orElse(null);
        if (project == null) return;
        BigDecimal committedSum = dealRepo.findByProjectId(projectId).stream()
                .filter(d -> "COMMITTED".equalsIgnoreCase(d.getDealStage()) && d.getCommittedAmount() != null)
                .map(InvestmentDeal::getCommittedAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        project.setAmountRaised(committedSum);
        projectRepo.save(project);
    }

    private InvestmentDealMessage saveDealMessageInternal(InvestmentDeal deal, Long senderUserId, String senderName, String roleLabel, String text) {
        InvestmentDealMessage m = new InvestmentDealMessage();
        m.setDealId(deal.getId());
        m.setProjectId(deal.getProjectId());
        m.setSenderUserId(senderUserId);
        m.setSenderName(truncate(senderName, 150));
        m.setSenderRoleLabel(roleLabel);
        m.setMessageText(truncate(text, 2500));
        m.setCreatedAt(LocalDateTime.now());
        return messageRepo.save(m);
    }

    private List<Map<String, Object>> listDealMessagesRaw(Long dealId) {
        return messageRepo.findByDealIdOrderByIdAsc(dealId).stream().map(this::toMessageMap).toList();
    }

    private void notifyCompanyParties(CastingCompany company, String title, String message, String type, Long refId) {
        if (company == null) return;
        companyNotificationService.notifyCompany(company.getId(), company.getCompanyEmail(), title, message);
        if (company.getCompanyEmail() != null) {
            userAccountRepo.findByEmailAndRole(company.getCompanyEmail().toLowerCase(Locale.ROOT), UserRole.CASTING)
                    .ifPresent(u -> vendorNotificationRepo.save(new VendorNotification(u, title, message, type, refId)));
        }
    }

    private List<Map<String, Object>> enrichRequests(List<InvestmentRequest> rows) {
        if (rows.isEmpty()) return List.of();
        Map<Long, CastingProject> projectsById = projectRepo.findAll().stream().collect(Collectors.toMap(CastingProject::getId, Function.identity()));
        Map<Long, CastingCompany> companiesById = companyRepo.findAll().stream().collect(Collectors.toMap(CastingCompany::getId, Function.identity()));
        Map<Long, UserAccount> usersById = userAccountRepo.findAll().stream().collect(Collectors.toMap(UserAccount::getId, Function.identity()));

        return rows.stream().map(r -> {
            CastingProject p = projectsById.get(r.getProjectId());
            CastingCompany c = companiesById.get(r.getCastingCompanyId());
            UserAccount inv = usersById.get(r.getInvestorUserId());
            InvestorProfile invProf = inv != null ? investorProfileRepo.findByUserAccountId(inv.getId()).orElse(null) : null;

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("requestId", r.getId());
            m.put("requestCode", r.getRequestCode());
            m.put("projectId", r.getProjectId());
            m.put("castingCompanyId", r.getCastingCompanyId());
            m.put("investorId", r.getInvestorUserId());
            m.put("askAmount", r.getAskAmount());
            m.put("proposedTerms", nonBlank(r.getProposedTerms(), ""));
            m.put("pitchMessage", nonBlank(r.getPitchMessage(), ""));
            m.put("status", r.getStatus());
            m.put("investorResponseNote", nonBlank(r.getInvestorResponseNote(), ""));
            m.put("createdAt", r.getCreatedAt() != null ? r.getCreatedAt().toString() : "");

            m.put("projectTitle", p != null ? p.getProjectTitle() : "Project #" + r.getProjectId());
            m.put("projectType", p != null ? nonBlank(p.getProjectType(), "") : "");
            m.put("projectLanguage", p != null ? nonBlank(p.getProjectLanguage(), "") : "");
            m.put("logline", p != null ? nonBlank(p.getLogline(), nonBlank(p.getProjectDetails(), "")) : "");
            m.put("fundingGoal", p != null && p.getFundingGoal() != null ? p.getFundingGoal() : BigDecimal.ZERO);
            m.put("amountRaised", p != null && p.getAmountRaised() != null ? p.getAmountRaised() : BigDecimal.ZERO);
            m.put("productionStage", p != null ? nonBlank(p.getProductionStage(), nonBlank(p.getProjectStage(), "")) : "");
            m.put("expectedTimeline", p != null ? nonBlank(p.getExpectedTimeline(), "") : "");
            m.put("pitchDeckUrl", p != null ? nonBlank(p.getPitchDeckUrl(), "") : "");

            m.put("companyName", c != null ? c.getCompanyName() : "Casting Studio");
            m.put("companyCity", c != null ? nonBlank(c.getCity(), "") : "");
            m.put("companyVerified", c != null && c.isVerifiedBadge());
            m.put("companyLogoPath", c != null ? nonBlank(c.getCompanyLogoPath(), "") : "");

            m.put("investorName", invProf != null ? invProf.getInvestorName() : (inv != null ? inv.getFullName() : "Investor"));
            m.put("investorFirm", invProf != null ? nonBlank(invProf.getFirmName(), "") : "");
            m.put("investorVerified", invProf != null && invProf.isVerified());
            return m;
        }).toList();
    }

    private List<Map<String, Object>> enrichDeals(List<InvestmentDeal> rows) {
        if (rows.isEmpty()) return List.of();
        Map<Long, CastingProject> projectsById = projectRepo.findAll().stream().collect(Collectors.toMap(CastingProject::getId, Function.identity()));
        Map<Long, CastingCompany> companiesById = companyRepo.findAll().stream().collect(Collectors.toMap(CastingCompany::getId, Function.identity()));
        Map<Long, UserAccount> usersById = userAccountRepo.findAll().stream().collect(Collectors.toMap(UserAccount::getId, Function.identity()));

        return rows.stream().map(d -> {
            CastingProject p = projectsById.get(d.getProjectId());
            CastingCompany c = companiesById.get(d.getCastingCompanyId());
            UserAccount inv = usersById.get(d.getInvestorUserId());
            InvestorProfile invProf = inv != null ? investorProfileRepo.findByUserAccountId(inv.getId()).orElse(null) : null;

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("dealId", d.getId());
            m.put("dealCode", d.getDealCode());
            m.put("projectId", d.getProjectId());
            m.put("castingCompanyId", d.getCastingCompanyId());
            m.put("investorId", d.getInvestorUserId());
            m.put("investmentRequestId", d.getInvestmentRequestId());
            m.put("dealStage", d.getDealStage());
            m.put("committedAmount", d.getCommittedAmount());
            m.put("agreedTerms", nonBlank(d.getAgreedTerms(), ""));
            m.put("notes", nonBlank(d.getNotes(), ""));
            m.put("updatedAt", d.getUpdatedAt() != null ? d.getUpdatedAt().toString() : "");

            m.put("projectTitle", p != null ? p.getProjectTitle() : "Project #" + d.getProjectId());
            m.put("projectType", p != null ? nonBlank(p.getProjectType(), "") : "");
            m.put("fundingGoal", p != null && p.getFundingGoal() != null ? p.getFundingGoal() : BigDecimal.ZERO);
            m.put("amountRaised", p != null && p.getAmountRaised() != null ? p.getAmountRaised() : BigDecimal.ZERO);
            m.put("productionStage", p != null ? nonBlank(p.getProductionStage(), nonBlank(p.getProjectStage(), "")) : "");

            m.put("companyName", c != null ? c.getCompanyName() : "Casting Studio");
            m.put("companyCity", c != null ? nonBlank(c.getCity(), "") : "");
            m.put("investorName", invProf != null ? invProf.getInvestorName() : (inv != null ? inv.getFullName() : "Investor"));
            m.put("investorFirm", invProf != null ? nonBlank(invProf.getFirmName(), "") : "");
            m.put("investorVerified", invProf != null && invProf.isVerified());
            m.put("messagesCount", messageRepo.findByDealIdOrderByIdAsc(d.getId()).size());
            return m;
        }).toList();
    }

    private Map<String, Object> toMarketplaceProjectMap(CastingProject p, CastingCompany c) {
        BigDecimal goal = p.getFundingGoal() != null ? p.getFundingGoal()
                : (p.getRequiredInvestmentAmount() != null ? p.getRequiredInvestmentAmount() : BigDecimal.ZERO);
        BigDecimal dealRaised = p.getAmountRaised() != null ? p.getAmountRaised() : BigDecimal.ZERO;
        BigDecimal initialRaised = p.getAlreadyRaisedAmount() != null ? p.getAlreadyRaisedAmount() : BigDecimal.ZERO;
        BigDecimal raised = dealRaised.compareTo(BigDecimal.ZERO) > 0 ? dealRaised : initialRaised;
        int pct = goal.compareTo(BigDecimal.ZERO) > 0
                ? raised.multiply(BigDecimal.valueOf(100)).divide(goal, 0, RoundingMode.HALF_UP).min(BigDecimal.valueOf(100)).intValue()
                : 0;
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("projectId", p.getId());
        m.put("companyId", p.getCompanyId());
        m.put("companyName", c != null ? c.getCompanyName() : nonBlank(p.getCastingCompanyName(), "Studio"));
        m.put("companyCity", c != null ? nonBlank(c.getCity(), "") : nonBlank(p.getLocation(), ""));
        m.put("companyVerified", c != null && c.isVerifiedBadge());
        m.put("projectTitle", p.getProjectTitle());
        m.put("projectType", nonBlank(p.getProjectType(), ""));
        m.put("genre", nonBlank(p.getGenre(), nonBlank(p.getProjectType(), "")));
        m.put("directorName", nonBlank(p.getDirectorName(), ""));
        m.put("producerName", nonBlank(p.getProducerName(), ""));
        m.put("projectLanguage", nonBlank(p.getProjectLanguage(), ""));
        m.put("storyline", nonBlank(p.getStoryline(), nonBlank(p.getProjectDetails(), "")));
        m.put("logline", nonBlank(p.getLogline(), nonBlank(p.getProjectDetails(), "")));
        m.put("productionStage", nonBlank(p.getProductionStage(), nonBlank(p.getProjectStage(), "")));
        m.put("expectedTimeline", nonBlank(p.getExpectedTimeline(), ""));
        m.put("totalEstimatedBudget", p.getTotalEstimatedBudget() != null ? p.getTotalEstimatedBudget() : BigDecimal.ZERO);
        m.put("alreadyRaisedAmount", initialRaised);
        m.put("requiredInvestmentAmount", p.getRequiredInvestmentAmount() != null ? p.getRequiredInvestmentAmount() : goal);
        m.put("investmentPurpose", nonBlank(p.getInvestmentPurpose(), ""));
        m.put("fundingDeadline", p.getFundingDeadline() != null ? p.getFundingDeadline().toString() : "");
        m.put("investmentProposal", nonBlank(p.getInvestmentProposal(), ""));
        m.put("expectedReturns", nonBlank(p.getExpectedReturns(), nonBlank(p.getEquityOrRevShareTerms(), "")));
        m.put("investmentVisibility", nonBlank(p.getInvestmentVisibility(), "PUBLIC"));
        m.put("fundraisingApprovalStatus", nonBlank(p.getFundraisingApprovalStatus(), "NOT_REQUIRED"));
        m.put("fundingGoal", goal);
        m.put("amountRaised", raised);
        m.put("fundingProgressPct", pct);
        m.put("equityOrRevShareTerms", nonBlank(p.getEquityOrRevShareTerms(), ""));
        m.put("pitchDeckUrl", nonBlank(p.getPitchDeckUrl(), ""));
        m.put("projectPosterPath", nonBlank(p.getProjectPosterPath(), ""));
        m.put("tags", nonBlank(p.getTags(), ""));
        m.put("postedDate", p.getPostedDate() != null ? p.getPostedDate().toString() : "");
        m.put("budgetBreakdown", getProjectBudgetBreakdown(p.getId()));
        return m;
    }

    private Map<String, Object> toProfileMap(InvestorProfile p, UserAccount u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId());
        m.put("userId", u.getId());
        m.put("email", u.getEmail());
        m.put("investorName", nonBlank(p.getInvestorName(), u.getFullName()));
        m.put("firmName", nonBlank(p.getFirmName(), ""));
        m.put("minTicketSize", p.getMinTicketSize() != null ? p.getMinTicketSize() : BigDecimal.ZERO);
        m.put("maxTicketSize", p.getMaxTicketSize() != null ? p.getMaxTicketSize() : BigDecimal.ZERO);
        m.put("preferredGenres", nonBlank(p.getPreferredGenres(), ""));
        m.put("preferredGenresList", p.getPreferredGenresList());
        m.put("investmentModel", nonBlank(p.getInvestmentModel(), "Equity"));
        m.put("bio", nonBlank(p.getBio(), ""));
        m.put("city", nonBlank(p.getCity(), ""));
        m.put("websiteUrl", nonBlank(p.getWebsiteUrl(), ""));
        m.put("verified", u.getVerificationStatus() == VerificationStatus.APPROVED && !u.isSuspended());
        m.put("verificationStatus", u.getVerificationStatus() != null ? u.getVerificationStatus().name() : VerificationStatus.PENDING.name());
        PortalBridgeService.populateReferralFields(u, userAccountRepo, m);
        return m;
    }

    private Map<String, Object> toMessageMap(InvestmentDealMessage msg) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", msg.getId());
        m.put("dealId", msg.getDealId());
        m.put("projectId", msg.getProjectId());
        m.put("senderUserId", msg.getSenderUserId());
        m.put("senderName", msg.getSenderName());
        m.put("senderRoleLabel", msg.getSenderRoleLabel());
        m.put("messageText", msg.getMessageText());
        m.put("createdAt", msg.getCreatedAt() != null ? msg.getCreatedAt().toString() : "");
        return m;
    }

    private Map<String, Object> toNotifMap(VendorNotification n) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", n.getId());
        m.put("title", n.getTitle());
        m.put("message", n.getMessage());
        m.put("type", nonBlank(n.getType(), ""));
        m.put("referenceId", n.getReferenceId());
        m.put("readFlag", n.isReadFlag());
        m.put("createdAt", n.getCreatedAt() != null ? n.getCreatedAt().toString() : "");
        return m;
    }

    private static boolean notBlank(String v) { return v != null && !v.isBlank(); }
    private static String str(Object o) { return o == null ? "" : String.valueOf(o).trim(); }
    private static String nonBlank(String v, String fallback) { return notBlank(v) ? v : fallback; }
    private static String truncate(String v, int max) { return v == null || v.length() <= max ? v : v.substring(0, max); }
    private static Long parseLong(Object o) {
        try { return o == null || String.valueOf(o).isBlank() ? null : Long.valueOf(String.valueOf(o).trim()); }
        catch (NumberFormatException ex) { return null; }
    }
    private static BigDecimal parseBigDecimal(Object o) {
        if (o == null) return null;
        String raw = String.valueOf(o).trim().replace(",", "");
        if (raw.isBlank()) return null;
        try { return new BigDecimal(raw); }
        catch (NumberFormatException ex) { return null; }
    }
}
