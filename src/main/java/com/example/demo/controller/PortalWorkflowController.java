package com.example.demo.controller;

import com.example.demo.model.UserAccount;
import com.example.demo.model.UserRole;
import com.example.demo.repository.UserAccountRepository;
import com.example.demo.service.PortalBridgeService;
import com.example.demo.service.SessionAuthService;
import com.talentplatform.brand.model.BrandCampaignPitch;
import com.talentplatform.brand.model.BrandProfile;
import com.talentplatform.brand.model.Campaign;
import com.talentplatform.brand.repository.BrandCampaignPitchRepository;
import com.talentplatform.brand.repository.BrandProfileRepository;
import com.talentplatform.brand.repository.CampaignRepository;
import com.talentplatform.brand.repository.NotificationRepository;
import in.sp.main.entity.ArtistProfile;
import in.sp.main.entity.CastingCompany;
import in.sp.main.entity.CastingProject;
import in.sp.main.entity.ProjectApplication;
import in.sp.main.repository.ArtistProfileRepository;
import in.sp.main.repository.CastingCompanyRepository;
import in.sp.main.repository.CastingProjectRepository;
import in.sp.main.repository.ProjectApplicationRepository;
import in.sp.main.service.CastingMediaJsonHelper;
import in.sp.main.service.NotificationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Unified backend workflow bridge connecting Super Admin, Professionals (Actors & Influencers),
 * Casting Productions (Studios), and Brand Promotions (Campaigns).
 */
@RestController
@RequestMapping("/api/workflow")
public class PortalWorkflowController {

    private final SessionAuthService sessionAuthService;
    private final PortalBridgeService portalBridgeService;
    private final CastingCompanyRepository companyRepo;
    private final CastingProjectRepository projectRepo;
    private final CampaignRepository campaignRepo;
    private final BrandProfileRepository brandRepo;
    private final NotificationRepository brandNotificationRepo;
    private final BrandCampaignPitchRepository brandPitchRepo;
    private final ArtistProfileRepository artistRepo;
    private final ProjectApplicationRepository applicationRepo;
    private final UserAccountRepository userAccountRepo;
    private final NotificationService notificationService;
    private final CastingMediaJsonHelper mediaJsonHelper;

    public PortalWorkflowController(
            SessionAuthService sessionAuthService,
            PortalBridgeService portalBridgeService,
            CastingCompanyRepository companyRepo,
            CastingProjectRepository projectRepo,
            CampaignRepository campaignRepo,
            BrandProfileRepository brandRepo,
            NotificationRepository brandNotificationRepo,
            BrandCampaignPitchRepository brandPitchRepo,
            ArtistProfileRepository artistRepo,
            ProjectApplicationRepository applicationRepo,
            UserAccountRepository userAccountRepo,
            NotificationService notificationService,
            CastingMediaJsonHelper mediaJsonHelper
    ) {
        this.sessionAuthService = sessionAuthService;
        this.portalBridgeService = portalBridgeService;
        this.companyRepo = companyRepo;
        this.projectRepo = projectRepo;
        this.campaignRepo = campaignRepo;
        this.brandRepo = brandRepo;
        this.brandNotificationRepo = brandNotificationRepo;
        this.brandPitchRepo = brandPitchRepo;
        this.artistRepo = artistRepo;
        this.applicationRepo = applicationRepo;
        this.userAccountRepo = userAccountRepo;
        this.notificationService = notificationService;
        this.mediaJsonHelper = mediaJsonHelper;
    }

    /**
     * Lists active casting projects published by Admin-approved Casting Productions
     * and open Brand Promotion campaigns so signed-in Professionals can browse and apply.
     */
    @GetMapping("/opportunities")
    public List<Map<String, Object>> listApprovedOpportunities(HttpServletRequest request) {
        sessionAuthService.requireUser(request);

        Map<Long, CastingCompany> approvedCompanies = companyRepo.findAll().stream()
                .filter(c -> "Approved".equalsIgnoreCase(c.getAccountStatus())
                        && !"Suspended".equalsIgnoreCase(c.getAccountSuspension()))
                .collect(Collectors.toMap(CastingCompany::getId, Function.identity()));

        List<Map<String, Object>> result = new ArrayList<>();
        projectRepo.findByStatusIgnoreCaseOrderByPostedDateDescIdDesc("ACTIVE").stream()
                .filter(p -> approvedCompanies.containsKey(p.getCompanyId()))
                .forEach(p -> result.add(toCastingOpportunityMap(p, approvedCompanies.get(p.getCompanyId()))));

        Map<Long, BrandProfile> brandsById = brandRepo.findAll().stream()
                .collect(Collectors.toMap(BrandProfile::getId, Function.identity()));

        campaignRepo.findAll().stream()
                .filter(c -> "ACTIVE".equalsIgnoreCase(c.getStatus())
                        || "ACCEPTING_APPLICATIONS".equalsIgnoreCase(c.getStatus())
                        || "PUBLISHED".equalsIgnoreCase(c.getStatus()))
                .forEach(c -> {
                    BrandProfile brand = brandsById.get(c.getBrandId());
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", "br-" + c.getId());
                    item.put("sourceType", "BRAND");
                    item.put("campaignId", c.getId());
                    item.put("brandId", c.getBrandId());
                    item.put("title", c.getTitle());
                    item.put("company", brand != null && brand.getBrandName() != null ? brand.getBrandName() : "Brand Campaign");
                    String loc = (c.getShootCity() != null && !c.getShootCity().isBlank()) ? c.getShootCity()
                            : (c.getLocation() != null && !c.getLocation().isBlank() ? c.getLocation() : "Remote");
                    item.put("location", loc);
                    item.put("category", (c.getProfessionalTypes() != null && !c.getProfessionalTypes().isBlank()) ? c.getProfessionalTypes() : "Brand Campaign");
                    item.put("budget", c.getBudgetPerTalent() != null ? "₹" + c.getBudgetPerTalent().toPlainString() : "Negotiable");
                    item.put("postedAt", c.getCreatedAt() != null ? c.getCreatedAt().toLocalDate().toString() : "Active");
                    item.put("description", c.getBrief());
                    item.put("roleName", c.getDeliverables() != null ? c.getDeliverables() : c.getShootType());
                    item.put("auditionType", c.getShootType());
                    item.put("auditionDate", c.getStartDate() != null ? c.getStartDate() : "");
                    result.add(item);
                });

        return result;
    }

    @GetMapping("/brand-campaigns")
    public List<Map<String, Object>> listOpenBrandCampaigns(HttpServletRequest request) {
        UserAccount user = sessionAuthService.requireUser(request);
        Map<Long, BrandProfile> brandsById = brandRepo.findAll().stream()
                .collect(Collectors.toMap(BrandProfile::getId, Function.identity()));
        return campaignRepo.findAll().stream()
                .filter(c -> "ACTIVE".equalsIgnoreCase(c.getStatus())
                        || "ACCEPTING_APPLICATIONS".equalsIgnoreCase(c.getStatus())
                        || "PUBLISHED".equalsIgnoreCase(c.getStatus()))
                .map(c -> {
                    BrandProfile brand = brandsById.get(c.getBrandId());
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", c.getId());
                    item.put("brandId", c.getBrandId());
                    item.put("brandName", brand != null && brand.getBrandName() != null ? brand.getBrandName() : "Brand Partner");
                    item.put("title", c.getTitle());
                    item.put("shootType", c.getShootType() != null ? c.getShootType() : "Brand Campaign");
                    String loc = (c.getShootCity() != null && !c.getShootCity().isBlank()) ? c.getShootCity()
                            : (c.getLocation() != null && !c.getLocation().isBlank() ? c.getLocation() : "Remote");
                    item.put("location", loc);
                    item.put("professionalTypes", c.getProfessionalTypes() != null ? c.getProfessionalTypes() : "All Professionals");
                    item.put("budgetPerTalent", c.getBudgetPerTalent() != null ? c.getBudgetPerTalent() : java.math.BigDecimal.ZERO);
                    item.put("deliverables", c.getDeliverables() != null ? c.getDeliverables() : "");
                    item.put("brief", c.getBrief() != null ? c.getBrief() : "");
                    item.put("startDate", c.getStartDate() != null ? c.getStartDate() : "");
                    item.put("endDate", c.getEndDate() != null ? c.getEndDate() : "");
                    item.put("alreadyPitched", brandPitchRepo.existsByCampaignIdAndApplicantUserId(c.getId(), user.getId()));
                    return item;
                })
                .toList();
    }

    @PostMapping("/brand-campaigns/{campaignId}/pitch")
    public Map<String, Object> pitchBrandCampaign(
            @PathVariable Long campaignId,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request) {
        UserAccount user = sessionAuthService.requireUser(request, UserRole.ACTOR, UserRole.VENDOR, UserRole.EVENT_MANAGEMENT);
        Campaign campaign = campaignRepo.findById(campaignId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Brand campaign not found."));

        BrandCampaignPitch pitch = new BrandCampaignPitch();
        pitch.setBrandId(campaign.getBrandId());
        pitch.setCampaignId(campaign.getId());
        pitch.setCampaignTitle(campaign.getTitle());
        pitch.setApplicantUserId(user.getId());
        String name = user.getFullName() != null && !user.getFullName().isBlank() ? user.getFullName() : user.getEmail();
        pitch.setApplicantName(name);
        pitch.setApplicantEmail(user.getEmail());
        pitch.setApplicantRole(user.getRole().name());
        pitch.setPortfolioUrl(String.valueOf(body.getOrDefault("portfolioUrl", "")).trim());
        Object rawQuote = body.get("quoteInr");
        try {
            pitch.setQuoteInr(rawQuote != null && !String.valueOf(rawQuote).isBlank()
                    ? new java.math.BigDecimal(String.valueOf(rawQuote))
                    : java.math.BigDecimal.ZERO);
        } catch (Exception ignored) {
            pitch.setQuoteInr(java.math.BigDecimal.ZERO);
        }
        pitch.setPitchMessage(String.valueOf(body.getOrDefault("pitchMessage", "")).trim());
        pitch.setStatus("PENDING");
        BrandCampaignPitch saved = brandPitchRepo.save(pitch);

        com.talentplatform.brand.model.Notification note = new com.talentplatform.brand.model.Notification();
        note.setBrandId(campaign.getBrandId());
        note.setType("APPLICANT_PITCH");
        note.setMessage(name + " (" + user.getRole().name() + ") pitched for \"" + campaign.getTitle() + "\" with quote ₹" + saved.getQuoteInr().toPlainString() + ".");
        note.setRead(false);
        brandNotificationRepo.save(note);

        return Map.of("ok", true, "pitchId", saved.getId(), "message", "Pitch sent to Brand Applicant Inbox!");
    }

    @PostMapping("/brand-campaigns/{campaignId}/interest")
    public Map<String, Object> showBrandCampaignInterest(@PathVariable Long campaignId, HttpServletRequest request) {
        UserAccount prof = sessionAuthService.requireUser(request, UserRole.ACTOR);
        Campaign campaign = campaignRepo.findById(campaignId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Brand campaign not found."));
        com.talentplatform.brand.model.Notification note = new com.talentplatform.brand.model.Notification();
        note.setBrandId(campaign.getBrandId());
        note.setType("CREATOR_INTEREST");
        String profName = prof.getFullName() != null && !prof.getFullName().isBlank() ? prof.getFullName() : prof.getEmail();
        note.setMessage(profName + " (" + prof.getEmail() + ") showed interest in your campaign \"" + campaign.getTitle() + "\".");
        note.setRead(false);
        brandNotificationRepo.save(note);
        return Map.of("ok", true, "message", "Interest sent to brand!");
    }

    /**
     * Exposes approved Casting Company profiles, their uploaded Movies & Reels, portfolio photos,
     * and active casting requirements to Professionals, Event Organizers, and Vendors.
     */
    @GetMapping("/casting-studios")
    public List<Map<String, Object>> listApprovedCastingStudios(HttpServletRequest request) {
        sessionAuthService.requireUser(request);

        Map<String, Long> castingUserIdsByEmail = userAccountRepo.findByRoleInOrderByIdDesc(List.of(UserRole.CASTING)).stream()
                .filter(u -> u.getEmail() != null)
                .collect(Collectors.toMap(u -> u.getEmail().trim().toLowerCase(Locale.ROOT), UserAccount::getId, (a, b) -> a));

        Map<Long, List<CastingProject>> activeProjectsByCompany = projectRepo.findByStatusIgnoreCaseOrderByPostedDateDescIdDesc("ACTIVE").stream()
                .collect(Collectors.groupingBy(CastingProject::getCompanyId, LinkedHashMap::new, Collectors.toList()));

        return companyRepo.findAllByOrderByCreatedAtDesc().stream()
                .filter(this::isApprovedActiveCompany)
                .map(c -> toStudioProfileMap(
                        c,
                        castingUserIdsByEmail.get(c.getCompanyEmail() == null ? "" : c.getCompanyEmail().trim().toLowerCase(Locale.ROOT)),
                        activeProjectsByCompany.getOrDefault(c.getId(), List.of())
                ))
                .toList();
    }

    @GetMapping("/casting-studios/{companyId}")
    public Map<String, Object> getCastingStudioProfile(@PathVariable Long companyId, HttpServletRequest request) {
        sessionAuthService.requireUser(request);
        CastingCompany company = companyRepo.findById(companyId)
                .filter(this::isApprovedActiveCompany)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Casting studio profile not found."));

        Long userId = company.getCompanyEmail() == null ? null : userAccountRepo
                .findByEmailAndRole(company.getCompanyEmail().trim().toLowerCase(Locale.ROOT), UserRole.CASTING)
                .map(UserAccount::getId)
                .orElse(null);

        List<CastingProject> activeProjects = projectRepo.findByCompanyIdOrderByPostedDateDescIdDesc(company.getId()).stream()
                .filter(p -> "ACTIVE".equalsIgnoreCase(p.getStatus()))
                .toList();

        return toStudioProfileMap(company, userId, activeProjects);
    }

    private boolean isApprovedActiveCompany(CastingCompany c) {
        return c != null
                && "Approved".equalsIgnoreCase(c.getAccountStatus())
                && !"Suspended".equalsIgnoreCase(c.getAccountSuspension());
    }

    private Map<String, Object> toStudioProfileMap(CastingCompany studio, Long userId, List<CastingProject> activeProjects) {
        List<Map<String, Object>> moviesAndReels = mediaJsonHelper.parseVideos(studio.getShowreelVideosJson());
        List<String> portfolioPhotos = mediaJsonHelper.parsePhotos(studio.getPortfolioPhotosJson());
        List<Map<String, Object>> requirements = activeProjects.stream()
                .map(p -> toCastingOpportunityMap(p, studio, moviesAndReels.size()))
                .toList();

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", studio.getId());
        m.put("companyId", studio.getId());
        m.put("userId", userId);
        m.put("companyName", studio.getCompanyName());
        m.put("organizationType", studio.getOrganizationType() != null ? studio.getOrganizationType() : "Casting Production");
        m.put("representativeName", studio.getRepresentativeName());
        m.put("city", studio.getCity());
        m.put("state", studio.getState());
        m.put("country", studio.getCountry());
        m.put("website", studio.getWebsite() != null ? studio.getWebsite() : "");
        m.put("companyEmail", studio.getCompanyEmail());
        m.put("contactNumber", studio.getContactNumber());
        m.put("companyLogoPath", studio.getCompanyLogoPath() != null ? studio.getCompanyLogoPath() : "");
        m.put("companyDescription", studio.getCompanyDescription() != null ? studio.getCompanyDescription() : "");
        m.put("talentSought", studio.getTalentSought() != null ? studio.getTalentSought() : "");
        m.put("projectTypesInterest", studio.getProjectTypesInterest() != null ? studio.getProjectTypesInterest() : "");
        m.put("yearEstablished", studio.getYearEstablished());
        m.put("verifiedBadge", studio.isVerifiedBadge());
        m.put("followersCount", studio.getFollowersCount());
        m.put("activePassName", studio.getActivePassName() != null ? studio.getActivePassName() : "");
        m.put("moviesAndReels", moviesAndReels);
        m.put("moviesCount", moviesAndReels.size());
        m.put("portfolioPhotos", portfolioPhotos);
        m.put("openRequirements", requirements);
        m.put("openRequirementsCount", requirements.size());
        return m;
    }

    private Map<String, Object> toCastingOpportunityMap(CastingProject p, CastingCompany studio) {
        int moviesCount = mediaJsonHelper.parseVideos(studio.getShowreelVideosJson()).size();
        return toCastingOpportunityMap(p, studio, moviesCount);
    }

    private Map<String, Object> toCastingOpportunityMap(CastingProject p, CastingCompany studio, int studioMoviesCount) {
        String companyTitle = (p.getCastingCompanyName() != null && !p.getCastingCompanyName().isBlank())
                ? p.getCastingCompanyName()
                : studio.getCompanyName();
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", "cp-" + p.getId());
        item.put("sourceType", "CASTING");
        item.put("backendProjectId", p.getId());
        item.put("title", p.getProjectTitle());
        item.put("projectType", p.getProjectType() != null ? p.getProjectType() : "Casting Call");
        item.put("productionHouseName", p.getProductionHouseName() != null ? p.getProductionHouseName() : companyTitle);
        item.put("company", companyTitle);
        item.put("companyId", studio.getId());
        item.put("companyLogoPath", studio.getCompanyLogoPath() != null ? studio.getCompanyLogoPath() : "");
        item.put("studioMoviesCount", studioMoviesCount);
        item.put("companyVerified", studio.isVerifiedBadge());
        item.put("location", p.getLocation() != null && !p.getLocation().isBlank() ? p.getLocation() : studio.getCity());
        item.put("language", p.getProjectLanguage() != null ? p.getProjectLanguage() : "Hindi");
        item.put("projectStage", p.getProjectStage() != null ? p.getProjectStage() : "Casting Open");
        item.put("category", p.getTargetCategory() != null ? p.getTargetCategory() : "Actor");
        item.put("targetGender", p.getTargetGender() != null ? p.getTargetGender() : "Any");
        item.put("ageRange", p.getAgeMin() + " - " + p.getAgeMax() + " yrs");
        item.put("experienceLevel", p.getExperienceLevel() != null ? p.getExperienceLevel() : "Both");
        item.put("artistsRequiredCount", p.getArtistsRequiredCount() != null ? p.getArtistsRequiredCount() : 1);
        item.put("budget", p.getBudget() != null && !p.getBudget().isBlank() ? p.getBudget() : (p.getPaymentType() != null ? p.getPaymentType() : "Paid"));
        item.put("paymentType", p.getPaymentType() != null ? p.getPaymentType() : "Paid");
        item.put("paymentBasis", p.getPaymentBasis() != null ? p.getPaymentBasis() : "Per project");
        item.put("postedAt", p.getPostedDate() != null ? p.getPostedDate().toString() : "Active");
        item.put("lastDateToApply", p.getLastDateToApply() != null ? p.getLastDateToApply().toString() : (p.getExpiryDate() != null ? p.getExpiryDate().toString() : ""));
        item.put("description", p.getProjectDetails());
        item.put("roleDescription", p.getRoleDescription() != null ? p.getRoleDescription() : "");
        item.put("roleName", p.getCharacterName() != null && !p.getCharacterName().isBlank() ? p.getCharacterName() : p.getTargetCategory());
        item.put("auditionType", p.getAuditionType() != null ? p.getAuditionType() : "Online");
        item.put("auditionLocation", p.getAuditionLocation() != null ? p.getAuditionLocation() : "");
        item.put("auditionDate", p.getAuditionDate() != null ? p.getAuditionDate().toString() : "");
        item.put("auditionProcess", p.getAuditionProcess() != null ? p.getAuditionProcess() : "");
        item.put("auditionInstructions", p.getAuditionInstructions() != null ? p.getAuditionInstructions() : "");
        item.put("auditionScript", p.getAuditionScript() != null ? p.getAuditionScript() : "");
        item.put("castingDirectorName", p.getCastingDirectorName() != null ? p.getCastingDirectorName() : studio.getRepresentativeName());
        item.put("contactEmail", p.getContactEmail() != null ? p.getContactEmail() : studio.getCompanyEmail());
        item.put("contactNumber", p.getContactNumber() != null ? p.getContactNumber() : studio.getContactNumber());
        item.put("websiteOrSocialLinks", p.getWebsiteOrSocialLinks() != null ? p.getWebsiteOrSocialLinks() : "");
        item.put("projectPosterPath", p.getProjectPosterPath() != null ? p.getProjectPosterPath() : "");
        item.put("onlineAuditionEnabled", p.isOnlineAuditionEnabled());
        item.put("promoted", p.isPromoted());
        item.put("tags", p.getTags() != null ? p.getTags() : "");
        return item;
    }

    /**
     * Returns all casting applications for the authenticated Professional.
     */
    @GetMapping("/professional/applications")
    public List<Map<String, Object>> listProfessionalApplications(HttpServletRequest request) {
        UserAccount me = sessionAuthService.requireUser(request, UserRole.ACTOR, UserRole.INFLUENCER);
        Optional<ArtistProfile> artistOpt = artistRepo.findByEmailIgnoreCase(me.getEmail());
        if (artistOpt.isEmpty()) {
            return List.of();
        }

        Map<Long, CastingProject> projectsById = projectRepo.findAll().stream()
                .collect(Collectors.toMap(CastingProject::getId, Function.identity()));
        Map<Long, CastingCompany> companiesById = companyRepo.findAll().stream()
                .collect(Collectors.toMap(CastingCompany::getId, Function.identity()));

        return applicationRepo.findByArtistIdOrderByAppliedAtDesc(artistOpt.get().getId()).stream()
                .map(app -> {
                    CastingProject project = projectsById.get(app.getProjectId());
                    CastingCompany studio = project != null ? companiesById.get(project.getCompanyId()) : null;
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("applicationId", app.getId());
                    row.put("backendProjectId", app.getProjectId());
                    row.put("title", project != null ? project.getProjectTitle() : app.getRoleName());
                    row.put("company", studio != null ? studio.getCompanyName() : "Casting Studio");
                    row.put("location", project != null && project.getLocation() != null ? project.getLocation() : "India");
                    row.put("category", project != null ? project.getTargetCategory() : "Acting");
                    row.put("roleName", app.getRoleName());
                    row.put("status", app.getStatus());
                    row.put("auditionType", project != null ? project.getAuditionType() : "Online");
                    row.put("auditionDate", project != null && project.getAuditionDate() != null ? project.getAuditionDate().toString() : "");
                    row.put("appliedAt", app.getAppliedAt() != null ? app.getAppliedAt().toLocalDate().toString() : "Recently");
                    return row;
                })
                .toList();
    }

    /**
     * Submits the authenticated Professional's application to a Casting Production project and notifies the studio.
     */
    @PostMapping("/professional/apply")
    public ResponseEntity<?> applyToCastingProject(@RequestBody Map<String, Object> payload, HttpServletRequest request) {
        UserAccount me = sessionAuthService.requireUser(request, UserRole.ACTOR, UserRole.INFLUENCER);
        Object projectIdRaw = payload.get("projectId");
        if (projectIdRaw == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "projectId is required."));
        }

        Long projectId = Long.valueOf(String.valueOf(projectIdRaw));
        CastingProject project = projectRepo.findById(projectId).orElse(null);
        if (project == null) {
            return ResponseEntity.notFound().build();
        }
        if (!"ACTIVE".equalsIgnoreCase(project.getStatus())) {
            return ResponseEntity.badRequest().body(Map.of("error", "This casting call is currently paused or closed."));
        }

        CastingCompany company = companyRepo.findById(project.getCompanyId()).orElse(null);
        if (company == null || !"Approved".equalsIgnoreCase(company.getAccountStatus())
                || "Suspended".equalsIgnoreCase(company.getAccountSuspension())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Casting studio is pending verification approval."));
        }

        portalBridgeService.syncProfessionalProfiles(me);
        ArtistProfile artist = artistRepo.findByEmailIgnoreCase(me.getEmail()).orElseThrow();

        Optional<ProjectApplication> existing = applicationRepo.findByProjectIdAndArtistId(projectId, artist.getId());
        if (existing.isPresent()) {
            return ResponseEntity.ok(Map.of(
                    "message", "Already applied to this casting call.",
                    "applicationId", existing.get().getId(),
                    "status", existing.get().getStatus()
            ));
        }

        ProjectApplication app = new ProjectApplication();
        app.setProjectId(projectId);
        app.setArtistId(artist.getId());
        String roleName = stringVal(payload.get("roleName"));
        app.setRoleName(!roleName.isBlank() ? roleName : project.getTargetCategory());
        app.setStatus("APPLIED");
        String subTitle = stringVal(payload.get("auditionSubmissionTitle"));
        String subVideo = stringVal(payload.get("auditionVideoUrl"));
        app.setAuditionSubmissionTitle(!subTitle.isBlank() ? subTitle : (artist.isHasVideo() && artist.getVideoTitle() != null ? artist.getVideoTitle() : "Professional Application"));
        app.setAuditionVideoUrl(!subVideo.isBlank() ? subVideo : artist.getVideoUrl());
        ProjectApplication saved = applicationRepo.save(app);

        notificationService.notifyCompany(
                company.getId(),
                company.getCompanyEmail(),
                "New Talent Application: " + project.getProjectTitle(),
                artist.getFullName() + " (" + artist.getCategory() + ") applied for " + saved.getRoleName() + "."
        );

        return ResponseEntity.ok(Map.of(
                "message", "Application submitted to " + company.getCompanyName(),
                "applicationId", saved.getId(),
                "status", saved.getStatus()
        ));
    }

    /**
     * Allows the authenticated Professional to respond to an audition invitation from a Casting Production.
     */
    @PostMapping("/professional/invitations/{applicationId}/respond")
    public ResponseEntity<?> respondToInvitation(
            @PathVariable Long applicationId,
            @RequestBody Map<String, String> payload,
            HttpServletRequest request
    ) {
        UserAccount me = sessionAuthService.requireUser(request, UserRole.ACTOR, UserRole.INFLUENCER);
        ArtistProfile artist = artistRepo.findByEmailIgnoreCase(me.getEmail()).orElse(null);
        ProjectApplication app = applicationRepo.findById(applicationId).orElse(null);
        if (app == null || artist == null || !Objects.equals(app.getArtistId(), artist.getId())) {
            return ResponseEntity.notFound().build();
        }
        String status = payload.getOrDefault("status", "ACCEPTED").toUpperCase(Locale.ROOT);
        app.setStatus(status);
        applicationRepo.save(app);

        projectRepo.findById(app.getProjectId()).ifPresent(project ->
                companyRepo.findById(project.getCompanyId()).ifPresent(company ->
                        notificationService.notifyCompany(
                                company.getId(),
                                company.getCompanyEmail(),
                                "Invitation Response: " + project.getProjectTitle(),
                                me.getFullName() + " updated invitation status to " + status + " for " + app.getRoleName() + "."
                        )
                )
        );

        return ResponseEntity.ok(Map.of("applicationId", app.getId(), "status", app.getStatus()));
    }

    /**
     * Syncs the authenticated Professional's profile into ArtistProfile & TalentProfile.
     */
    @PostMapping("/professional/sync-profile")
    public ResponseEntity<?> syncProfessionalProfile(HttpServletRequest request) {
        UserAccount me = sessionAuthService.requireUser(request, UserRole.ACTOR, UserRole.INFLUENCER);
        portalBridgeService.syncProfessionalProfiles(me);
        ArtistProfile artist = artistRepo.findByEmailIgnoreCase(me.getEmail()).orElse(null);
        return ResponseEntity.ok(Map.of(
                "artistId", artist != null ? artist.getId() : 0L,
                "fullName", me.getFullName()
        ));
    }

    /**
     * Cross-portal workflow metrics for Super Admin (Admin <-> Casting <-> Professionals).
     */
    @GetMapping("/admin/overview")
    public Map<String, Object> adminWorkflowOverview(HttpServletRequest request) {
        sessionAuthService.requireUser(request, UserRole.ADMIN);
        List<CastingCompany> studios = companyRepo.findAll();
        long approvedStudios = studios.stream().filter(c -> "Approved".equalsIgnoreCase(c.getAccountStatus())).count();
        long pendingStudios = studios.stream().filter(c -> "Pending".equalsIgnoreCase(c.getAccountStatus())).count();

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("professionalsCount", Math.max(artistRepo.count(), userAccountRepo.findByRoleInOrderByIdDesc(List.of(UserRole.ACTOR, UserRole.INFLUENCER)).size()));
        summary.put("castingStudiosCount", studios.size());
        summary.put("approvedStudiosCount", approvedStudios);
        summary.put("pendingStudiosCount", pendingStudios);
        summary.put("activeProjectsCount", projectRepo.findByStatusIgnoreCaseOrderByPostedDateDescIdDesc("ACTIVE").size());
        summary.put("applicationsCount", applicationRepo.count());
        return summary;
    }

    private static String stringVal(Object obj) {
        return obj == null ? "" : String.valueOf(obj).trim();
    }
}
