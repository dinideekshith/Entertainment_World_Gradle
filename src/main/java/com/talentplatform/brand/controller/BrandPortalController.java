package com.talentplatform.brand.controller;

import com.example.demo.model.RazorpayPaymentTransaction;
import com.example.demo.model.UserAccount;
import com.example.demo.model.UserRole;
import com.example.demo.model.VendorNotification;
import com.example.demo.model.VerificationStatus;
import com.example.demo.repository.RazorpayPaymentTransactionRepository;
import com.example.demo.repository.UserAccountRepository;
import com.example.demo.repository.VendorNotificationRepository;
import com.example.demo.service.PortalBridgeService;
import com.example.demo.service.SessionAuthService;
import com.talentplatform.brand.enums.HireRequestStatus;
import com.talentplatform.brand.enums.PlanType;
import com.talentplatform.brand.model.*;
import com.talentplatform.brand.repository.*;
import com.talentplatform.brand.service.SubscriptionGuardService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@RestController
@RequestMapping("/api/v1/brand")
public class BrandPortalController {
    private final BrandProfileRepository brands;
    private final TalentProfileRepository talents;
    private final CampaignRepository campaigns;
    private final WishlistItemRepository wishlists;
    private final HireRequestRepository requests;
    private final TeamMemberRepository members;
    private final InfluencerTeamSquadRepository squads;
    private final TalentReviewRepository reviews;
    private final NotificationRepository notifications;
    private final ChatMessageRepository messages;
    private final PaymentInvoiceRepository invoices;
    private final SubscriptionGuardService guard;
    private final SessionAuthService sessionAuthService;
    private final UserAccountRepository userAccountRepository;
    private final PortalBridgeService portalBridgeService;
    private final VendorNotificationRepository vendorNotificationRepository;
    private final RazorpayPaymentTransactionRepository razorpayTransactionRepository;

    public BrandPortalController(BrandProfileRepository brands, TalentProfileRepository talents,
            CampaignRepository campaigns, WishlistItemRepository wishlists, HireRequestRepository requests,
            TeamMemberRepository members, InfluencerTeamSquadRepository squads, TalentReviewRepository reviews,
            NotificationRepository notifications, ChatMessageRepository messages, PaymentInvoiceRepository invoices,
            SubscriptionGuardService guard, SessionAuthService sessionAuthService,
            UserAccountRepository userAccountRepository, PortalBridgeService portalBridgeService,
            VendorNotificationRepository vendorNotificationRepository,
            RazorpayPaymentTransactionRepository razorpayTransactionRepository) {
        this.brands = brands;
        this.talents = talents;
        this.campaigns = campaigns;
        this.wishlists = wishlists;
        this.requests = requests;
        this.members = members;
        this.squads = squads;
        this.reviews = reviews;
        this.notifications = notifications;
        this.messages = messages;
        this.invoices = invoices;
        this.guard = guard;
        this.sessionAuthService = sessionAuthService;
        this.userAccountRepository = userAccountRepository;
        this.portalBridgeService = portalBridgeService;
        this.vendorNotificationRepository = vendorNotificationRepository;
        this.razorpayTransactionRepository = razorpayTransactionRepository;
    }

    @PostMapping("/auth/sign-in")
    public Map<String, Object> signIn(@RequestBody Map<String, String> credentials, HttpServletRequest httpRequest) {
        String email = credentials.getOrDefault("email", "").trim().toLowerCase(Locale.ROOT);
        String password = credentials.getOrDefault("password", "");
        if (email.isBlank() || password.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email and password are required.");
        }

        UserAccount user = userAccountRepository.findByEmailAndRole(email, UserRole.BRAND)
                .filter(u -> u.getPassword().equals(password))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials for Brand Promotions."));
        if (user.isSuspended()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Your account is currently suspended by Admin.");
        }
        if (user.getVerificationStatus() == VerificationStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Your brand verification is still pending Admin approval.");
        }
        if (user.getVerificationStatus() == VerificationStatus.REJECTED) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Your brand verification request was rejected by Admin.");
        }

        portalBridgeService.establishUnifiedSession(httpRequest, user, password);
        BrandProfile profile = portalBridgeService.ensureBrandProfileForUser(user);
        Map<String, Object> summary = toBrandSessionSummary(profile);
        PortalBridgeService.populateReferralFields(user, userAccountRepository, summary);
        return summary;
    }

    @GetMapping("/me")
    public Map<String, Object> currentBrand(HttpServletRequest httpRequest) {
        UserAccount user = sessionAuthService.requireUser(httpRequest, UserRole.BRAND);
        BrandProfile profile = portalBridgeService.ensureBrandProfileForUser(user);
        Map<String, Object> summary = toBrandSessionSummary(profile);
        PortalBridgeService.populateReferralFields(user, userAccountRepository, summary);
        return summary;
    }

    @GetMapping("/{brandId}/profile")
    public BrandProfile getProfile(@PathVariable Long brandId, HttpServletRequest httpRequest) {
        return requireOwnedBrand(brandId, httpRequest);
    }

    @PutMapping("/{brandId}/profile")
    public BrandProfile saveProfile(@PathVariable Long brandId, @RequestBody BrandProfile incoming, HttpServletRequest httpRequest) {
        BrandProfile profile = requireOwnedBrand(brandId, httpRequest);
        if (incoming.getBrandName() == null || incoming.getBrandName().isBlank()
                || incoming.getCompanyType() == null || incoming.getCompanyType().isBlank()
                || incoming.getIndustryCategory() == null || incoming.getIndustryCategory().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Company name, company type, and industry are required.");
        }
        profile.setBrandName(incoming.getBrandName());
        profile.setLegalEntityName(incoming.getLegalEntityName());
        profile.setLogoUrl(incoming.getLogoUrl());
        profile.setCompanyType(incoming.getCompanyType());
        profile.setEstablishedYear(incoming.getEstablishedYear());
        profile.setIndustryCategory(incoming.getIndustryCategory());
        profile.setAboutCompany(incoming.getAboutCompany());
        profile.setWebsiteUrl(incoming.getWebsiteUrl());
        profile.setContactPerson(incoming.getContactPerson());
        profile.setContactDesignation(incoming.getContactDesignation());
        profile.setInstagramHandle(incoming.getInstagramHandle());
        profile.setGstin(incoming.getGstin());
        profile.setBillingState(incoming.getBillingState());
        return brands.save(profile);
    }

    @GetMapping("/plans")
    public List<Map<String, Object>> plans() {
        return Arrays.stream(PlanType.values()).map(p -> Map.<String, Object>of(
                "code", p.name(), "monthlyPriceInr", p.getMonthlyPriceInr(), "activeCampaigns", p.getActiveCampaignLimit(),
                "teamSeats", p.getTeamSeatsLimit(), "advancedSearch", p.hasAdvancedSearch(), "detailedAnalytics", p.hasDetailedAnalytics(),
                "teamBuilder", p.canBuildTeams(), "reportExport", p.canExportReports(), "aiMatches", p.getAiMatchesPerCampaign())).toList();
    }

    @PutMapping("/{brandId}/subscription")
    public Map<String, Object> changePlan(@PathVariable Long brandId, @RequestBody Map<String, String> request, HttpServletRequest httpRequest) {
        BrandProfile profile = requireOwnedBrand(brandId, httpRequest);
        String rawPlan = request.get("planType");
        if (rawPlan == null || rawPlan.isBlank()) {
            rawPlan = request.get("subscriptionTier");
        }
        PlanType plan = parsePlanType(rawPlan);
        if (plan.getMonthlyPriceInr() > 0) {
            String rzpPayId = request.getOrDefault("razorpayPaymentId", "").trim();
            if (rzpPayId.isBlank()) {
                throw new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED,
                        "Paid Brand subscription requires verified Razorpay checkout.");
            }
            RazorpayPaymentTransaction tx = razorpayTransactionRepository.findByRazorpayPaymentId(rzpPayId)
                    .filter(t -> "PAID".equalsIgnoreCase(t.getStatus()))
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED,
                            "Unverified Razorpay payment reference."));
            if (tx.getAmountInr() == null || tx.getAmountInr().compareTo(BigDecimal.valueOf(plan.getMonthlyPriceInr())) < 0) {
                throw new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED,
                        "Verified payment amount is insufficient for this plan.");
            }
        }
        profile.setPlanType(plan);
        BrandProfile saved = brands.save(profile);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", saved.getId());
        out.put("planType", saved.getPlanType().name());
        out.put("subscriptionTier", toSubscriptionTier(saved.getPlanType()));
        out.put("activeCampaignLimit", saved.getActiveCampaignLimit());
        out.put("teamSeatsLimit", saved.getTeamSeatsLimit());
        return out;
    }

    public static PlanType parsePlanType(String rawPlan) {
        String norm = rawPlan == null ? "" : rawPlan.trim().toUpperCase(Locale.ROOT);
        return switch (norm) {
            case "FREE" -> PlanType.FREE;
            case "STARTER", "PREMIUM", "PREMIUM_1499" -> PlanType.PREMIUM_1499;
            case "PRO", "ENTERPRISE", "PRO_3999" -> PlanType.PRO_3999;
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown subscription plan: " + rawPlan);
        };
    }

    @GetMapping("/{brandId}/talents")
    public List<TalentProfile> searchTalents(@PathVariable Long brandId, HttpServletRequest httpRequest,
            @RequestParam(required = false) String category, @RequestParam(required = false) String gender,
            @RequestParam(required = false) String specialty,
            @RequestParam(required = false) String contractType, @RequestParam(required = false) String city,
            @RequestParam(required = false) String language, @RequestParam(required = false) BigDecimal minBudget,
            @RequestParam(required = false) BigDecimal maxBudget, @RequestParam(required = false) Boolean verified,
            @RequestParam(required = false) String q) {
        requireOwnedBrand(brandId, httpRequest);
        if (city != null || language != null || minBudget != null || maxBudget != null || verified != null) {
            guard.requireAdvancedSearch(brandId);
        }
        Specification<TalentProfile> spec = (root, query, cb) -> cb.conjunction();
        spec = spec.and(contains("category", category)).and(contains("specialty", specialty)).and(contains("gender", gender)).and(contains("contractTypes", contractType))
                .and(contains("city", city)).and(contains("languages", language)).and(contains("fullName", q));
        if (minBudget != null) spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("baseRate"), minBudget));
        if (maxBudget != null) spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("baseRate"), maxBudget));
        if (verified != null) spec = spec.and((root, query, cb) -> cb.equal(root.get("verified"), verified));
        return talents.findAll(spec);
    }

    @GetMapping("/{brandId}/ai-matches")
    public List<TalentProfile> aiMatches(@PathVariable Long brandId, HttpServletRequest httpRequest) {
        requireOwnedBrand(brandId, httpRequest);
        int limit = guard.aiMatchLimit(brandId);
        if (limit == 0) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "AI matching is available on Premium and Pro.");
        List<TalentProfile> ranked = talents.findAll(org.springframework.data.domain.Sort.by(
                org.springframework.data.domain.Sort.Direction.DESC, "averageRating"));
        return limit == Integer.MAX_VALUE ? ranked : ranked.stream().limit(limit).toList();
    }

    private Specification<TalentProfile> contains(String field, String value) {
        if (value == null || value.isBlank()) return (root, query, cb) -> cb.conjunction();
        return (root, query, cb) -> cb.like(cb.lower(root.get(field)), "%" + value.toLowerCase(Locale.ROOT) + "%");
    }

    @GetMapping("/{brandId}/campaigns")
    public List<Campaign> campaigns(@PathVariable Long brandId, HttpServletRequest httpRequest) {
        requireOwnedBrand(brandId, httpRequest);
        return campaigns.findByBrandId(brandId);
    }

    @PostMapping("/{brandId}/campaigns")
    public Campaign createCampaign(@PathVariable Long brandId, @RequestBody Campaign campaign, HttpServletRequest httpRequest) {
        requireOwnedBrand(brandId, httpRequest);
        guard.requireCampaignSlot(brandId);
        campaign.setBrandId(brandId);
        return campaigns.save(campaign);
    }

    @PutMapping("/{brandId}/campaigns/{campaignId}")
    public Campaign updateCampaign(@PathVariable Long brandId, @PathVariable Long campaignId, @RequestBody Campaign incoming, HttpServletRequest httpRequest) {
        requireOwnedBrand(brandId, httpRequest);
        Campaign campaign = campaigns.findById(campaignId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project post not found."));
        if (!Objects.equals(campaign.getBrandId(), brandId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        campaign.setTitle(incoming.getTitle());
        campaign.setShootType(incoming.getShootType());
        campaign.setShootCity(incoming.getShootCity());
        campaign.setBudgetPerTalent(incoming.getBudgetPerTalent());
        campaign.setDeliverables(incoming.getDeliverables());
        campaign.setUsageRightsDuration(incoming.getUsageRightsDuration());
        campaign.setProductShippingRequired(incoming.isProductShippingRequired());
        campaign.setBrief(incoming.getBrief());
        return campaigns.save(campaign);
    }

    @GetMapping("/{brandId}/wishlist")
    public List<WishlistItem> wishlist(@PathVariable Long brandId, HttpServletRequest httpRequest) {
        requireOwnedBrand(brandId, httpRequest);
        return wishlists.findByBrandId(brandId);
    }

    @PostMapping("/{brandId}/wishlist")
    public WishlistItem addWishlist(@PathVariable Long brandId, @RequestBody WishlistItem item, HttpServletRequest httpRequest) {
        requireOwnedBrand(brandId, httpRequest);
        if (!talents.existsById(item.getTalentId())) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Talent not found.");
        String folder = item.getFolderName() == null || item.getFolderName().isBlank() ? "My shortlist" : item.getFolderName();
        if (wishlists.existsByBrandIdAndTalentIdAndFolderName(brandId, item.getTalentId(), folder))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Talent is already in this shortlist.");
        item.setBrandId(brandId);
        item.setFolderName(folder);
        return wishlists.save(item);
    }

    @DeleteMapping("/{brandId}/wishlist/{itemId}")
    public void removeWishlist(@PathVariable Long brandId, @PathVariable Long itemId, HttpServletRequest httpRequest) {
        requireOwnedBrand(brandId, httpRequest);
        WishlistItem item = wishlists.findById(itemId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!Objects.equals(item.getBrandId(), brandId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        wishlists.delete(item);
    }

    @GetMapping("/{brandId}/requests")
    public List<HireRequest> requests(@PathVariable Long brandId, HttpServletRequest httpRequest) {
        requireOwnedBrand(brandId, httpRequest);
        return requests.findByBrandId(brandId);
    }

    @PostMapping("/{brandId}/requests")
    public HireRequest sendRequest(@PathVariable Long brandId, @RequestBody HireRequest request, HttpServletRequest httpRequest) {
        BrandProfile brand = requireOwnedBrand(brandId, httpRequest);
        TalentProfile talent = talents.findById(request.getTalentId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Talent not found."));
        request.setBrandId(brandId);
        request.setStatus(HireRequestStatus.PENDING_RESPONSE);
        if ((request.getCampaignTitle() == null || request.getCampaignTitle().isBlank()) && request.getCampaignId() != null) {
            campaigns.findById(request.getCampaignId()).ifPresent(c -> request.setCampaignTitle(c.getTitle()));
        }
        HireRequest saved = requests.save(request);

        if (talent.getAccountEmail() != null && !talent.getAccountEmail().isBlank()) {
            userAccountRepository.findByEmailAndRole(talent.getAccountEmail().trim().toLowerCase(Locale.ROOT), UserRole.ACTOR)
                    .or(() -> userAccountRepository.findByEmailAndRole(talent.getAccountEmail().trim().toLowerCase(Locale.ROOT), UserRole.INFLUENCER))
                    .ifPresent(profUser -> vendorNotificationRepository.save(new VendorNotification(
                            profUser,
                            "Brand Collaboration Request",
                            brand.getBrandName() + " invited you to collaborate" +
                                    (saved.getCampaignTitle() != null ? " on " + saved.getCampaignTitle() : "") + ".",
                            "BRAND_INVITATION",
                            saved.getId()
                    )));
        }
        return saved;
    }

    @PatchMapping("/{brandId}/requests/{requestId}/{action}")
    public HireRequest updateRequest(@PathVariable Long brandId, @PathVariable Long requestId, @PathVariable String action, HttpServletRequest httpRequest) {
        requireOwnedBrand(brandId, httpRequest);
        HireRequest request = requests.findById(requestId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!Objects.equals(request.getBrandId(), brandId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        HireRequestStatus status = switch (action.toLowerCase(Locale.ROOT)) {
            case "accept" -> HireRequestStatus.ACCEPTED;
            case "decline" -> HireRequestStatus.DECLINED;
            case "escrow" -> HireRequestStatus.HIRED_IN_ESCROW;
            case "complete", "approve" -> HireRequestStatus.COMPLETED;
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown request action.");
        };
        request.setStatus(status);
        return requests.save(request);
    }

    @PutMapping("/{brandId}/requests/{requestId}/draft")
    public HireRequest attachDraft(@PathVariable Long brandId, @PathVariable Long requestId, @RequestBody Map<String, String> body, HttpServletRequest httpRequest) {
        requireOwnedBrand(brandId, httpRequest);
        HireRequest request = requests.findById(requestId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!Objects.equals(request.getBrandId(), brandId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        if (request.getStatus() != HireRequestStatus.HIRED_IN_ESCROW) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Draft review is available after escrow is locked.");
        }
        request.setDraftUrl(body.get("draftUrl"));
        return requests.save(request);
    }

    @GetMapping("/{brandId}/team-members")
    public List<TeamMember> teamMembers(@PathVariable Long brandId, HttpServletRequest httpRequest) {
        requireOwnedBrand(brandId, httpRequest);
        return members.findByBrandId(brandId);
    }

    @PostMapping("/{brandId}/team-members")
    public TeamMember addTeamMember(@PathVariable Long brandId, @RequestBody TeamMember member, HttpServletRequest httpRequest) {
        requireOwnedBrand(brandId, httpRequest);
        guard.requireTeamSeat(brandId);
        member.setBrandId(brandId);
        return members.save(member);
    }

    @GetMapping("/{brandId}/squads")
    public List<InfluencerTeamSquad> squads(@PathVariable Long brandId, HttpServletRequest httpRequest) {
        requireOwnedBrand(brandId, httpRequest);
        guard.requireTeamBuilder(brandId);
        return squads.findByBrandId(brandId);
    }

    @PostMapping("/{brandId}/squads")
    public InfluencerTeamSquad createSquad(@PathVariable Long brandId, @RequestBody InfluencerTeamSquad squad, HttpServletRequest httpRequest) {
        requireOwnedBrand(brandId, httpRequest);
        guard.requireTeamBuilder(brandId);
        BigDecimal combined = BigDecimal.ZERO;
        if (squad.getTalentIds() != null && !squad.getTalentIds().isBlank()) {
            for (String rawId : squad.getTalentIds().split(",")) {
                try {
                    combined = combined.add(talents.findById(Long.valueOf(rawId.trim())).orElseThrow().getBaseRate());
                } catch (Exception ex) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Squad contains an unknown talent id.");
                }
            }
        }
        squad.setCombinedBudget(combined);
        squad.setBrandId(brandId);
        return squads.save(squad);
    }

    @PostMapping("/{brandId}/reviews")
    public TalentReview addReview(@PathVariable Long brandId, @RequestBody TalentReview review, HttpServletRequest httpRequest) {
        requireOwnedBrand(brandId, httpRequest);
        HireRequest request = requests.findById(review.getHireRequestId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Hire request not found."));
        if (!Objects.equals(request.getBrandId(), brandId) || request.getStatus() != HireRequestStatus.COMPLETED) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only completed hires can be reviewed by the hiring brand.");
        }
        if (reviews.existsByHireRequestId(request.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This hire already has a review.");
        }
        validateRating(review.getOverallRating());
        validateRating(review.getQualityRating());
        validateRating(review.getPunctualityRating());
        validateRating(review.getCommunicationRating());
        review.setBrandId(brandId);
        review.setTalentId(request.getTalentId());
        TalentProfile talent = talents.findById(request.getTalentId()).orElseThrow();
        int oldCount = talent.getTotalReviews() == null ? 0 : talent.getTotalReviews();
        double oldAverage = talent.getAverageRating() == null ? 0 : talent.getAverageRating();
        talent.setAverageRating(((oldAverage * oldCount) + review.getOverallRating()) / (oldCount + 1));
        talent.setTotalReviews(oldCount + 1);
        talents.save(talent);
        return reviews.save(review);
    }

    private void validateRating(int rating) {
        if (rating < 1 || rating > 5) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ratings must be between 1 and 5.");
    }

    @GetMapping("/{brandId}/reviews")
    public List<TalentReview> reviews(@PathVariable Long brandId, HttpServletRequest httpRequest) {
        requireOwnedBrand(brandId, httpRequest);
        return reviews.findByBrandId(brandId);
    }

    @PatchMapping("/{brandId}/notifications/{notificationId}/read")
    public Notification markNotificationRead(@PathVariable Long brandId, @PathVariable Long notificationId, HttpServletRequest httpRequest) {
        requireOwnedBrand(brandId, httpRequest);
        Notification notification = notifications.findById(notificationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found."));
        if (!Objects.equals(notification.getBrandId(), brandId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        notification.setRead(true);
        return notifications.save(notification);
    }

    @GetMapping("/{brandId}/notifications")
    public List<Notification> notifications(@PathVariable Long brandId, HttpServletRequest httpRequest) {
        requireOwnedBrand(brandId, httpRequest);
        return notifications.findByBrandIdOrderByCreatedAtDesc(brandId);
    }

    @GetMapping("/{brandId}/chat/{talentId}")
    public List<ChatMessage> chat(@PathVariable Long brandId, @PathVariable Long talentId, HttpServletRequest httpRequest) {
        requireOwnedBrand(brandId, httpRequest);
        return messages.findByBrandIdAndTalentIdOrderBySentAtAsc(brandId, talentId);
    }

    @PostMapping("/{brandId}/chat/{talentId}")
    public ChatMessage sendMessage(@PathVariable Long brandId, @PathVariable Long talentId, @RequestBody ChatMessage message, HttpServletRequest httpRequest) {
        requireOwnedBrand(brandId, httpRequest);
        message.setBrandId(brandId);
        message.setTalentId(talentId);
        message.setSenderType("BRAND");
        return messages.save(message);
    }

    @PatchMapping("/{brandId}/invoices/{invoiceId}/paid")
    public PaymentInvoice recordInvoicePayment(@PathVariable Long brandId, @PathVariable Long invoiceId, HttpServletRequest httpRequest) {
        requireOwnedBrand(brandId, httpRequest);
        PaymentInvoice invoice = invoices.findById(invoiceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invoice not found."));
        if (!Objects.equals(invoice.getBrandId(), brandId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        invoice.setStatus("PAID");
        return invoices.save(invoice);
    }

    @GetMapping("/{brandId}/invoices")
    public List<PaymentInvoice> invoices(@PathVariable Long brandId, HttpServletRequest httpRequest) {
        requireOwnedBrand(brandId, httpRequest);
        return invoices.findByBrandIdOrderByCreatedAtDesc(brandId);
    }

    @PostMapping("/{brandId}/invoices")
    public PaymentInvoice createInvoice(@PathVariable Long brandId, @RequestBody Map<String, BigDecimal> body, HttpServletRequest httpRequest) {
        requireOwnedBrand(brandId, httpRequest);
        BigDecimal subtotal = Optional.ofNullable(body.get("subtotal")).orElse(BigDecimal.ZERO);
        if (subtotal.signum() < 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Subtotal cannot be negative.");
        PaymentInvoice invoice = new PaymentInvoice();
        invoice.setBrandId(brandId);
        invoice.setInvoiceNumber("INV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
        invoice.setSubtotal(subtotal);
        invoice.setGstAmount(subtotal.multiply(new BigDecimal("0.18")).setScale(2, RoundingMode.HALF_UP));
        invoice.setTdsAmount(subtotal.multiply(new BigDecimal("0.10")).setScale(2, RoundingMode.HALF_UP));
        invoice.setTotalAmount(subtotal.add(invoice.getGstAmount()).subtract(invoice.getTdsAmount()));
        return invoices.save(invoice);
    }

    @GetMapping("/{brandId}/overview")
    public Map<String, Object> overview(@PathVariable Long brandId, HttpServletRequest httpRequest) {
        BrandProfile profile = requireOwnedBrand(brandId, httpRequest);
        PlanType plan = profile.getPlanType() != null ? profile.getPlanType() : PlanType.FREE;

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("activeCampaigns", campaigns.countByBrandIdAndStatus(brandId, "ACTIVE"));
        out.put("campaignLimit", profile.getActiveCampaignLimit());
        out.put("pendingRequests", requests.countByBrandIdAndStatus(brandId, HireRequestStatus.PENDING_RESPONSE));
        out.put("wishlistedTalent", wishlists.findByBrandId(brandId).size());
        out.put("walletBalanceInr", 0);
        out.put("planType", plan.name());
        out.put("subscriptionTier", toSubscriptionTier(plan));
        out.put("isProfileComplete", profile.isProfileComplete());
        out.put("featureFlags", featureFlagsFor(plan));
        return out;
    }

    private BrandProfile requireOwnedBrand(Long brandId, HttpServletRequest request) {
        UserAccount user = sessionAuthService.requireUser(request, UserRole.BRAND);
        BrandProfile profile = guard.profile(brandId);
        if (profile.getAccountEmail() == null || !profile.getAccountEmail().equalsIgnoreCase(user.getEmail())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have access to this brand workspace.");
        }
        return profile;
    }

    private static String toSubscriptionTier(PlanType plan) {
        if (plan == PlanType.PREMIUM_1499) return "STARTER";
        if (plan == PlanType.PRO_3999) return "PRO";
        return "FREE";
    }

    private static Map<String, Boolean> featureFlagsFor(PlanType plan) {
        PlanType effective = plan != null ? plan : PlanType.FREE;
        Map<String, Boolean> flags = new LinkedHashMap<>();
        flags.put("FIND_CREATORS", true);
        flags.put("WISHLISTED", true);
        flags.put("PROJECT_POST", true);
        flags.put("MESSAGES", true);
        flags.put("REQUEST_ALERTS", true);
        flags.put("TEAMS", effective == PlanType.PRO_3999);
        flags.put("CREATOR_REVIEW", effective == PlanType.PRO_3999);
        flags.put("INFLUENCER_TEAM_BUILDER", effective == PlanType.PRO_3999);
        return flags;
    }

    private static Map<String, Object> toBrandSessionSummary(BrandProfile profile) {
        PlanType plan = profile.getPlanType() != null ? profile.getPlanType() : PlanType.FREE;
        boolean complete = profile.isProfileComplete();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("brandId", profile.getId());
        m.put("brandName", profile.getBrandName());
        m.put("accountEmail", profile.getAccountEmail());
        m.put("planType", plan.name());
        m.put("subscriptionTier", toSubscriptionTier(plan));
        m.put("isProfileComplete", complete);
        m.put("profileComplete", complete);
        m.put("subscriptionSelected", complete || plan != PlanType.FREE);
        m.put("featureFlags", featureFlagsFor(plan));
        return m;
    }
}
