package com.example.demo;

import com.example.demo.model.CategoryVendorProfile;
import com.example.demo.model.SubscriptionPlan;
import com.example.demo.model.UserAccount;
import com.example.demo.model.UserRole;
import com.example.demo.model.UserSubscription;
import com.example.demo.model.Venue;
import com.example.demo.model.VerificationStatus;
import com.example.demo.repository.CategoryVendorProfileRepository;
import com.example.demo.repository.SubscriptionPlanRepository;
import com.example.demo.repository.UserAccountRepository;
import com.example.demo.repository.UserSubscriptionRepository;
import com.example.demo.repository.VenueRepository;
import com.example.demo.service.PortalBridgeService;
import com.example.demo.service.SubscriptionService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import in.sp.main.entity.ArtistProfile;
import in.sp.main.entity.CastingCompany;
import in.sp.main.repository.ArtistProfileRepository;
import in.sp.main.repository.CastingCompanyRepository;
import in.sp.main.service.PasswordService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = EntertainmentWorldApplication.class)
@Transactional
class CompleteCastingDashboardWorkflowTest {

    @Autowired
    private WebApplicationContext webApplicationContext;
    @Autowired
    private UserAccountRepository userAccountRepository;
    @Autowired
    private CastingCompanyRepository castingCompanyRepository;
    @Autowired
    private ArtistProfileRepository artistProfileRepository;
    @Autowired
    private CategoryVendorProfileRepository categoryVendorProfileRepository;
    @Autowired
    private VenueRepository venueRepository;
    @Autowired
    private PortalBridgeService portalBridgeService;
    @Autowired
    private SubscriptionService subscriptionService;
    @Autowired
    private SubscriptionPlanRepository subscriptionPlanRepository;
    @Autowired
    private UserSubscriptionRepository userSubscriptionRepository;
    @Autowired
    private PasswordService passwordService;
    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void completeCastingDashboardConnectedWorkflow() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        // 1. Seed Admin, Casting Studio, Artist, Event Manager, Vendor, and Investor
        UserAccount admin = new UserAccount("Admin " + suffix, "adm-cc-" + suffix + "@example.org", "Secret123!", UserRole.ADMIN);
        admin.setVerificationStatus(VerificationStatus.APPROVED);
        admin = userAccountRepository.save(admin);

        MockHttpSession admSession = loginJson(mockMvc, "/api/auth/admin/login", admin.getEmail());

        UserAccount castUser = new UserAccount("Director Studio " + suffix, "cast-cc-" + suffix + "@example.org", "Secret123!", UserRole.CASTING);
        castUser.setOrganizationName("Sahyadri Studios " + suffix);
        castUser.setVerificationStatus(VerificationStatus.APPROVED);
        castUser.setCity("Bengaluru");
        castUser = userAccountRepository.save(castUser);

        CastingCompany studio = new CastingCompany();
        studio.setRepresentativeName("Rohan Rao " + suffix);
        studio.setOrganizationType("Production House");
        studio.setCompanyName("Sahyadri Studios " + suffix);
        studio.setCompanyLogoPath("/uploads/logos/test.png");
        studio.setCompanyEmail(castUser.getEmail());
        studio.setContactNumber("+91 9845001122");
        studio.setPasswordHash(passwordService.hash("Secret123!"));
        studio.setCompanyAddress("MG Road");
        studio.setCity("Bengaluru");
        studio.setState("Karnataka");
        studio.setCountry("India");
        studio.setCompanyDescription("Feature films");
        studio.setAccountStatus("Approved");
        studio.setVerifiedBadge(true);
        studio.setSubscriptionActive(true);
        studio.setSubscriptionExpiry(LocalDate.now().plusDays(60));
        studio.setActivePassCode("PASS_3_SUBSCRIPTION");
        studio.setActivePassName("Subscription Pass");
        studio = castingCompanyRepository.save(studio);

        MockHttpSession castSession = loginCompany(mockMvc, castUser.getEmail());

        UserAccount artistUser = new UserAccount("Aarav Shetty " + suffix, "art-cc-" + suffix + "@example.org", "Secret123!", UserRole.ACTOR);
        artistUser.setProfessionalCategory("Actor");
        artistUser.setCity("Bengaluru");
        artistUser.setPhone("+91 9900011223");
        artistUser.setVerificationStatus(VerificationStatus.APPROVED);
        artistUser = userAccountRepository.save(artistUser);
        portalBridgeService.syncProfessionalProfiles(artistUser);
        ArtistProfile artistProfile = artistProfileRepository.findByEmailIgnoreCase(artistUser.getEmail()).orElseThrow();
        MockHttpSession artistSession = loginJson(mockMvc, "/api/auth/actors/login", artistUser.getEmail());

        UserAccount eventMgr = new UserAccount("Events Lead " + suffix, "evt-cc-" + suffix + "@example.org", "Secret123!", UserRole.EVENT_MANAGEMENT);
        eventMgr.setOrganizationName("Metro Shoot Events " + suffix);
        eventMgr.setCity("Bengaluru");
        eventMgr.setVerificationStatus(VerificationStatus.APPROVED);
        eventMgr = userAccountRepository.save(eventMgr);
        MockHttpSession evtSession = loginJson(mockMvc, "/api/auth/events/login", eventMgr.getEmail());

        UserAccount vendorOwner = new UserAccount("Camera House " + suffix, "ven-cc-" + suffix + "@example.org", "Secret123!", UserRole.VENDOR);
        vendorOwner.setOrganizationName("CineGrip Lights " + suffix);
        vendorOwner.setCity("Bengaluru");
        vendorOwner.setVerificationStatus(VerificationStatus.APPROVED);
        vendorOwner = userAccountRepository.save(vendorOwner);

        CategoryVendorProfile vp = new CategoryVendorProfile();
        vp.setUserAccount(vendorOwner);
        vp.setVendorCategory("Lighting & Equipment Rental");
        vp.setBusinessName("CineGrip Lights " + suffix);
        vp.setContactPerson("Camera House " + suffix);
        vp.setEmail(vendorOwner.getEmail());
        vp.setCity("Bengaluru");
        vp.setProfileVisible(true);
        categoryVendorProfileRepository.save(vp);

        UserAccount invUser = new UserAccount("Investor " + suffix, "inv-cc-" + suffix + "@example.org", "Secret123!", UserRole.INVESTOR);
        invUser.setOrganizationName("Kaveri Capital " + suffix);
        invUser.setVerificationStatus(VerificationStatus.APPROVED);
        invUser = userAccountRepository.save(invUser);
        MockHttpSession invSession = loginJson(mockMvc, "/api/auth/investors/login", invUser.getEmail());

        // 2A. Create Self-Funded Movie Project -> No investor listing & NOT_REQUIRED
        MvcResult selfRes = mockMvc.perform(multipart("/api/dashboard/projects")
                        .session(castSession)
                        .param("projectTitle", "Monsoon Echoes " + suffix)
                        .param("projectType", "Movie")
                        .param("productionHouseName", studio.getCompanyName())
                        .param("castingCompanyName", studio.getCompanyName())
                        .param("projectDetails", "Intimate coastal drama.")
                        .param("storyline", "Two fishermen reunite after twenty years.")
                        .param("genre", "Drama")
                        .param("directorName", "K. Menon")
                        .param("producerName", "S. Rao")
                        .param("totalEstimatedBudget", "12000000")
                        .param("projectLanguage", "Kannada")
                        .param("projectStage", "Pre-production")
                        .param("targetCategory", "Actor")
                        .param("requiresExternalInvestment", "false"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.requiresExternalInvestment").value(false))
                .andExpect(jsonPath("$.openForInvestment").value(false))
                .andExpect(jsonPath("$.fundraisingApprovalStatus").value("NOT_REQUIRED"))
                .andReturn();
        Long selfProjId = objectMapper.readTree(selfRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/investor/marketplace").session(invSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.projectId==" + selfProjId + ")]").isEmpty());

        // 2B. Create External-Investment Movie Project -> must NOT auto-publish to Investor Marketplace until Admin approves
        MvcResult extRes = mockMvc.perform(multipart("/api/dashboard/projects")
                        .session(castSession)
                        .param("projectTitle", "Vanguard Horizon " + suffix)
                        .param("projectType", "Movie")
                        .param("productionHouseName", studio.getCompanyName())
                        .param("castingCompanyName", studio.getCompanyName())
                        .param("projectDetails", "High-scale sci-fi thriller.")
                        .param("genre", "Sci-Fi")
                        .param("totalEstimatedBudget", "50000000")
                        .param("projectLanguage", "Kannada")
                        .param("projectStage", "Casting Open")
                        .param("targetCategory", "Actor")
                        .param("requiresExternalInvestment", "true")
                        .param("requiredInvestmentAmount", "20000000")
                        .param("investmentPurpose", "Principal photography & VFX")
                        .param("expectedReturns", "20% Equity + OTT First Recoup")
                        .param("investmentProposal", "Pan-India theatrical release slate")
                        .param("openForInvestment", "true"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.requiresExternalInvestment").value(true))
                .andExpect(jsonPath("$.openForInvestment").value(false))
                .andExpect(jsonPath("$.fundraisingApprovalStatus").value("DRAFT"))
                .andReturn();
        Long movieId = objectMapper.readTree(extRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/investor/marketplace").session(invSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.projectId==" + movieId + ")]").isEmpty());

        // 3. Submit Fundraising Request -> Admin Approves -> Reflects in Investor Marketplace
        MvcResult frRes = mockMvc.perform(post("/api/dashboard/investments/fundraising-requests")
                        .session(castSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"projectId\":" + movieId + ",\"requiredInvestmentAmount\":20000000,\"investmentPurpose\":\"Shoot & VFX\",\"expectedReturns\":\"20% Equity\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING_APPROVAL"))
                .andReturn();
        Long frId = objectMapper.readTree(frRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/admin/fundraising-requests/" + frId + "/approve")
                        .session(admSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"remarks\":\"Approved for Investor Dashboard\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(get("/api/investor/marketplace").session(invSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.projectId==" + movieId + ")].projectTitle").value("Vanguard Horizon " + suffix));

        // 4. Create multiple Acting Requirements -> Reflect in Artist Opportunities -> Apply -> Portfolio PDF Download
        MvcResult req1 = mockMvc.perform(post("/api/dashboard/projects/" + movieId + "/requirements")
                        .session(castSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"characterName\":\"Inspector Vikram\",\"genderPreference\":\"Male\",\"ageRange\":\"25-35\",\"language\":\"Kannada\",\"experienceRequired\":\"Experienced\",\"requiredSkills\":\"Action, Stunts\",\"location\":\"Bengaluru\",\"salaryRemuneration\":\"INR 3,50,000\",\"artistsRequired\":1,\"status\":\"PUBLISHED\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.characterName").value("Inspector Vikram"))
                .andReturn();
        Long actingReqId = objectMapper.readTree(req1.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/dashboard/projects/" + movieId + "/requirements")
                        .session(castSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"characterName\":\"Dr. Meera\",\"genderPreference\":\"Female\",\"ageRange\":\"24-32\",\"status\":\"PUBLISHED\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/workflow/opportunities").session(artistSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.actingRequirementId==" + actingReqId + ")].roleName").value("Inspector Vikram"));

        mockMvc.perform(post("/api/workflow/professional/apply")
                        .session(artistSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"projectId\":" + movieId + ",\"actingRequirementId\":" + actingReqId + ",\"roleName\":\"Inspector Vikram\"}"))
                .andExpect(status().isOk());

        MvcResult pdfRes = mockMvc.perform(get("/api/dashboard/artists/" + artistProfile.getId() + "/portfolio-download")
                        .session(castSession))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString("application/pdf")))
                .andReturn();
        assertTrue(pdfRes.getResponse().getContentAsByteArray().length > 100);

        // 5. Event Manager Coordination -> Event Manager Accepts & Messages -> Vendor Search & Enquiry
        mockMvc.perform(get("/api/dashboard/event-coordination/managers").session(castSession).param("city", "Bengaluru"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.userId==" + eventMgr.getId() + ")].fullName").value("Events Lead " + suffix));

        MvcResult coordRes = mockMvc.perform(post("/api/dashboard/event-coordination/requests")
                        .session(castSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"projectId\":" + movieId + ",\"eventManagerUserId\":" + eventMgr.getId() + ",\"serviceCategory\":\"SHOOTING_ARRANGEMENT\",\"requestDetails\":\"Arrange 10-day Bengaluru metro shoot permissions\",\"shootingDates\":\"2026-12-10 to 2026-12-20\",\"proposedBudget\":250000}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();
        Long coordReqId = objectMapper.readTree(coordRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/organizer/casting-requests").session(evtSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id==" + coordReqId + ")].status").value("PENDING"));

        mockMvc.perform(post("/api/organizer/casting-requests/" + coordReqId + "/respond")
                        .session(evtSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"ACCEPTED\",\"responseNote\":\"Dates locked\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));

        mockMvc.perform(post("/api/organizer/casting-requests/" + coordReqId + "/messages")
                        .session(evtSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"messageText\":\"Call sheet draft shared.\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/dashboard/vendor-coordination/vendors").session(castSession).param("category", "Lighting"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.vendorId==" + vendorOwner.getId() + ")].businessName").value("CineGrip Lights " + suffix));

        String futureDate = LocalDate.now().plusDays(12).toString();
        mockMvc.perform(post("/api/dashboard/vendor-coordination/enquiries/" + vendorOwner.getId())
                        .session(castSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"projectId\":" + movieId + ",\"eventDate\":\"" + futureDate + "\",\"eventLocation\":\"Bengaluru\",\"budget\":150000,\"requirementsNote\":\"Night exterior rig\"}"))
                .andExpect(status().isCreated());

        // 5B. Venue Vendors discovery & shooting venue enquiry from Casting Dashboard
        Venue shootVenue = new Venue();
        shootVenue.setVendor(vendorOwner);
        shootVenue.setVenueName("Prestige Film Stage " + suffix);
        shootVenue.setVenueType("Shooting Location");
        shootVenue.setCity("Bengaluru");
        shootVenue.setPricePerDay(new java.math.BigDecimal("85000"));
        shootVenue.setActive(true);
        shootVenue.setFlagged(false);
        shootVenue = venueRepository.save(shootVenue);

        mockMvc.perform(get("/api/dashboard/vendor-coordination/venues").session(castSession).param("city", "Bengaluru"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id==" + shootVenue.getId() + ")].venueName").value("Prestige Film Stage " + suffix));

        mockMvc.perform(post("/api/dashboard/vendor-coordination/venues/" + shootVenue.getId() + "/enquiries")
                        .session(castSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"projectId\":" + movieId + ",\"eventDate\":\"" + futureDate + "\",\"guestCount\":75,\"requirementsNote\":\"Main climax studio floor\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/dashboard/vendor-coordination/venues/enquiries").session(castSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.venueName=='Prestige Film Stage " + suffix + "')]").isNotEmpty());

        // 6. Production Schedule, Daily Updates, Budget Breakdown, Unified Comms, and 12 Overview KPIs
        mockMvc.perform(post("/api/dashboard/production/schedule")
                        .session(castSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"projectId\":" + movieId + ",\"scheduleDate\":\"" + futureDate + "\",\"locationName\":\"KR Market\",\"sceneTitle\":\"Metro Chase\",\"completionPercentage\":40,\"artistIds\":[" + artistProfile.getId() + "]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sceneTitle").value("Metro Chase"));

        mockMvc.perform(post("/api/dashboard/production/budget")
                        .session(castSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"projectId\":" + movieId + ",\"category\":\"Camera & Lighting\",\"lineItemTitle\":\"ARRI Alexa + Grip\",\"allocatedAmount\":1200000,\"spentAmount\":300000}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.category").value("Camera & Lighting"));

        mockMvc.perform(post("/api/dashboard/comms/threads/" + eventMgr.getId())
                        .session(castSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"projectId\":" + movieId + ",\"messageText\":\"Please confirm generator backup.\"}"))
                .andExpect(status().isOk());

        MvcResult ovRes = mockMvc.perform(get("/api/dashboard/overview").session(castSession))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode ov = objectMapper.readTree(ovRes.getResponse().getContentAsString());
        assertTrue(ov.get("totalProjectsCount").asLong() >= 2);
        assertTrue(ov.get("publishedRequirementsCount").asLong() >= 2);
        assertTrue(ov.get("totalApplicationsCount").asLong() >= 1);
        assertTrue(ov.has("pendingEventRequestsCount"));
        assertTrue(ov.has("pendingVendorRequestsCount"));
        assertTrue(ov.has("totalProjectBudget"));
        assertTrue(ov.has("totalInvestmentRequired"));
        assertTrue(ov.has("totalAmountRaised"));
        assertTrue(ov.has("pendingFundraisingApprovalsCount"));

        // 7. Movies & Reels Movie Category/Genre + Audience User Rating & Comments
        MvcResult reelRes = mockMvc.perform(multipart("/api/dashboard/profile/movies-reels")
                        .session(castSession)
                        .param("title", "Rolex Teaser " + suffix)
                        .param("category", "Movie")
                        .param("genre", "Action Drama")
                        .param("releaseYear", "2026 · Kannada")
                        .param("description", "High-octane action drama teaser.")
                        .param("videoUrl", "https://example.com/rolex-" + suffix + ".mp4"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.movieReel.genre").value("Action Drama"))
                .andReturn();
        String uploadedMovieId = objectMapper.readTree(reelRes.getResponse().getContentAsString())
                .get("movieReel").get("id").asText();

        UserAccount audienceUser = new UserAccount("Viewer " + suffix, "usr-cc-" + suffix + "@example.org", "Secret123!", UserRole.USER);
        audienceUser.setVerificationStatus(VerificationStatus.APPROVED);
        audienceUser = userAccountRepository.save(audienceUser);
        if (subscriptionService.ensureActiveOrDefaultFree(audienceUser) == null) {
            SubscriptionPlan uPlan = subscriptionPlanRepository
                    .findByDashboardRoleAndActiveTrueAndVisibleTrueOrderByMonthlyPriceAsc(UserRole.USER)
                    .stream().findFirst()
                    .orElseGet(() -> subscriptionPlanRepository.findAll().stream().findFirst().orElseGet(() -> {
                        SubscriptionPlan np = new SubscriptionPlan();
                        np.setDashboardRole(UserRole.USER);
                        np.setTier("STANDARD");
                        np.setPlanName("Test Plan");
                        np.setMonthlyPrice(BigDecimal.ZERO);
                        np.setAnnualPrice(BigDecimal.ZERO);
                        return subscriptionPlanRepository.save(np);
                    }));
            UserSubscription uSub = new UserSubscription();
            uSub.setUser(audienceUser);
            uSub.setPlan(uPlan);
            uSub.setBillingCycle("MONTHLY");
            uSub.setStatus("ACTIVE");
            uSub.setStartDate(LocalDate.now());
            uSub.setEndDate(LocalDate.now().plusDays(30));
            uSub.setAmountPaid(BigDecimal.ZERO);
            uSub.setTaxAmount(BigDecimal.ZERO);
            uSub.setTotalPaid(BigDecimal.ZERO);
            uSub.setPaymentReference("TEST_SUB");
            uSub.setInvoiceNumber("TEST-SUB-" + audienceUser.getId());
            uSub.setCreatedAt(LocalDateTime.now());
            userSubscriptionRepository.save(uSub);
        }
        MockHttpSession userSession = loginJson(mockMvc, "/api/auth/users/login", audienceUser.getEmail());

        mockMvc.perform(get("/api/users/dashboard/overview").session(userSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.movies[?(@.movieId=='" + uploadedMovieId + "')].genre").value("Action Drama"));

        mockMvc.perform(post("/api/movies/" + studio.getId() + "/" + uploadedMovieId + "/reviews")
                        .session(userSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":5,\"commentText\":\"Mind-blowing action sequences!\",\"movieTitle\":\"Rolex Teaser " + suffix + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.avgRating").value(5.0))
                .andExpect(jsonPath("$.ratingCount").value(1))
                .andExpect(jsonPath("$.commentCount").value(1));

        mockMvc.perform(get("/api/dashboard/movies-reels/reviews").session(castSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.byMovieId." + uploadedMovieId + ".avgRating").value(5.0))
                .andExpect(jsonPath("$.byMovieId." + uploadedMovieId + ".reviews[0].commentText").value("Mind-blowing action sequences!"));

        // 8. Casting explores Partner Companies' Works & submits ratings/reviews
        mockMvc.perform(get("/api/dashboard/partners/" + vendorOwner.getId() + "/works")
                        .session(castSession)
                        .param("partnerType", "VENUE_VENDOR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.works[?(@.workId==" + shootVenue.getId() + ")].title").value("Prestige Film Stage " + suffix));

        mockMvc.perform(post("/api/dashboard/partners/" + vendorOwner.getId() + "/works/reviews")
                        .session(castSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"partnerType\":\"VENUE_VENDOR\",\"workType\":\"VENUE\",\"workId\":" + shootVenue.getId()
                                + ",\"workTitle\":\"Prestige Film Stage " + suffix + "\",\"rating\":5,\"commentText\":\"Top-notch soundproof floor and power backup!\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.avgRating").value(5.0))
                .andExpect(jsonPath("$.reviews[0].commentText").value("Top-notch soundproof floor and power backup!"));

        mockMvc.perform(get("/api/dashboard/vendor-coordination/venues").session(castSession).param("city", "Bengaluru"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id==" + shootVenue.getId() + ")].avgRating").value(5.0));

        mockMvc.perform(post("/api/dashboard/partners/" + eventMgr.getId() + "/works/reviews")
                        .session(castSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"partnerType\":\"EVENT_MANAGER\",\"workType\":\"OVERALL\",\"workTitle\":\"Metro Shoot Events " + suffix + "\",\"rating\":4,\"commentText\":\"Smooth permit coordination\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.avgRating").value(4.0));
    }

    @Test
    void completeCastingToActorIntegrationFlow() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        UserAccount castUser = new UserAccount("Casting Director " + suffix, "cast-int-" + suffix + "@example.org", "Secret123!", UserRole.CASTING);
        castUser.setOrganizationName("Lotus Motion Pictures " + suffix);
        castUser.setVerificationStatus(VerificationStatus.APPROVED);
        castUser.setCity("Mumbai");
        castUser = userAccountRepository.save(castUser);

        CastingCompany studio = new CastingCompany();
        studio.setRepresentativeName("Meera Nair " + suffix);
        studio.setOrganizationType("Production House");
        studio.setCompanyName("Lotus Motion Pictures " + suffix);
        studio.setCompanyLogoPath("/uploads/logos/test.png");
        studio.setCompanyDescription("Feature films & series");
        studio.setCompanyEmail(castUser.getEmail());
        studio.setContactNumber("+91 9820011223");
        studio.setPasswordHash(passwordService.hash("Secret123!"));
        studio.setCompanyAddress("Andheri West");
        studio.setCity("Mumbai");
        studio.setState("Maharashtra");
        studio.setCountry("India");
        studio.setAccountStatus("Approved");
        studio.setVerifiedBadge(true);
        studio.setSubscriptionActive(true);
        studio.setSubscriptionExpiry(LocalDate.now().plusDays(45));
        studio.setActivePassCode("PASS_3_SUBSCRIPTION");
        studio.setActivePassName("Subscription Pass");
        studio = castingCompanyRepository.save(studio);
        MockHttpSession castSession = loginCompany(mockMvc, castUser.getEmail());

        UserAccount actorUser = new UserAccount("Kabir Verma " + suffix, "actor-int-" + suffix + "@example.org", "Secret123!", UserRole.ACTOR);
        actorUser.setProfessionalCategory("Actor");
        actorUser.setCity("Mumbai");
        actorUser.setPhone("+91 9911223344");
        actorUser.setActingStartAge(27);
        actorUser.setVerificationStatus(VerificationStatus.APPROVED);
        actorUser = userAccountRepository.save(actorUser);
        portalBridgeService.syncProfessionalProfiles(actorUser);
        ArtistProfile artist = artistProfileRepository.findByEmailIgnoreCase(actorUser.getEmail()).orElseThrow();
        artist.setAge(27);
        artist.setLanguages("Hindi, English");
        artist.setExpertise("Experienced");
        artist = artistProfileRepository.save(artist);
        MockHttpSession actorSession = loginJson(mockMvc, "/api/auth/actors/login", actorUser.getEmail());

        // 1. Casting creates Movie Project & publishes an Acting Requirement
        MvcResult projRes = mockMvc.perform(multipart("/api/dashboard/projects")
                        .session(castSession)
                        .param("projectTitle", "Midnight Express " + suffix)
                        .param("projectType", "Movie")
                        .param("productionHouseName", studio.getCompanyName())
                        .param("castingCompanyName", studio.getCompanyName())
                        .param("projectDetails", "Neo-noir thriller feature film.")
                        .param("genre", "Thriller")
                        .param("projectLanguage", "Hindi")
                        .param("projectStage", "Casting Open")
                        .param("targetCategory", "Actor")
                        .param("requiresExternalInvestment", "false"))
                .andExpect(status().isCreated())
                .andReturn();
        Long projectId = objectMapper.readTree(projRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult reqRes = mockMvc.perform(post("/api/dashboard/projects/" + projectId + "/requirements")
                        .session(castSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"characterName\":\"Detective Arjun\",\"genderPreference\":\"Male\",\"ageRange\":\"24-32\",\"language\":\"Hindi\",\"actingExperience\":\"Experienced\",\"remuneration\":\"90000\",\"location\":\"Mumbai\",\"status\":\"PUBLISHED\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        Long actingReqId = objectMapper.readTree(reqRes.getResponse().getContentAsString()).get("id").asLong();

        // 2. Actor explores published opportunity & submits rich application; duplicate is blocked
        mockMvc.perform(get("/api/workflow/opportunities").session(actorSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.actingRequirementId==" + actingReqId + ")].roleName").value("Detective Arjun"));

        MvcResult applyRes = mockMvc.perform(post("/api/workflow/professional/apply")
                        .session(actorSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"projectId\":" + projectId + ",\"actingRequirementId\":" + actingReqId + ",\"roleName\":\"Detective Arjun\",\"coverMessage\":\"5 years theatre & Hindi crime drama lead\",\"portfolioUrl\":\"https://portfolio.example.org/" + suffix + "\",\"additionalPhotos\":[\"/uploads/p1.jpg\"]}"))
                .andExpect(status().isOk())
                .andReturn();
        Long applicationId = objectMapper.readTree(applyRes.getResponse().getContentAsString()).get("applicationId").asLong();

        mockMvc.perform(post("/api/workflow/professional/apply")
                        .session(actorSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"projectId\":" + projectId + ",\"actingRequirementId\":" + actingReqId + ",\"roleName\":\"Detective Arjun\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Already applied to this casting call."))
                .andExpect(jsonPath("$.applicationId").value(applicationId));

        // 3. Casting filters applications & shortlists candidate -> Actor gets notified
        mockMvc.perform(get("/api/dashboard/applications")
                        .session(castSession)
                        .param("projectId", String.valueOf(projectId))
                        .param("actingRequirementId", String.valueOf(actingReqId))
                        .param("language", "Hindi")
                        .param("ageMin", "24")
                        .param("ageMax", "32"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applications[?(@.applicationId==" + applicationId + ")].coverMessage").value("5 years theatre & Hindi crime drama lead"));

        mockMvc.perform(post("/api/dashboard/applications/" + applicationId + "/review")
                        .session(castSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SHORTLISTED\",\"rating\":5,\"internalComment\":\"Strong intensity\"}"))
                .andExpect(status().isOk());

        // 4. Casting schedules audition -> Actor requests reschedule -> submits self-tape -> Casting evaluates
        MvcResult audRes = mockMvc.perform(post("/api/dashboard/ops/auditions")
                        .session(castSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"projectId\":" + projectId + ",\"artistId\":" + artist.getId() + ",\"applicationId\":" + applicationId + ",\"roleName\":\"Detective Arjun\",\"auditionMode\":\"Online\",\"auditionTime\":\"11:00 AM\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        Long auditionId = objectMapper.readTree(audRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/professional/audition-invitations/" + auditionId + "/respond")
                        .session(actorSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESCHEDULE_REQUESTED\",\"requestedDate\":\"" + LocalDate.now().plusDays(4) + "\",\"requestedTime\":\"04:00 PM\",\"reason\":\"Morning flight\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESCHEDULED"));

        mockMvc.perform(get("/api/professional/audition-invitations").session(actorSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id==" + auditionId + ")].rescheduleReason").value("Morning flight"));

        mockMvc.perform(multipart("/api/professional/audition-invitations/" + auditionId + "/self-tape")
                        .session(actorSession)
                        .param("videoUrl", "https://cdn.example.org/selftape-" + suffix + ".mp4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        mockMvc.perform(put("/api/dashboard/ops/auditions/" + auditionId)
                        .session(castSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\",\"rating\":5,\"feedback\":\"Commanding screen presence!\",\"shareEvaluationWithActor\":true,\"candidateDecision\":\"SELECTED\",\"assignedRole\":\"Detective Arjun\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applicationStatus").value("SELECTED"));

        mockMvc.perform(get("/api/dashboard/ops/selection/summary")
                        .session(castSession)
                        .param("projectId", String.valueOf(projectId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.selected[?(@.applicationId==" + applicationId + ")].artistName").value(actorUser.getFullName()));

        // 5. Offer -> Accept Offer -> Sign Contract -> Confirmed Gate
        MvcResult offerRes = mockMvc.perform(post("/api/dashboard/ops/offers")
                        .session(castSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"applicationId\":" + applicationId + ",\"roleName\":\"Detective Arjun\",\"remuneration\":90000,\"shootingDates\":\"2026-08-01 to 2026-08-20\",\"workingConditions\":\"12-hour call sheet, travel covered\",\"createContract\":true}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OFFER_SENT"))
                .andReturn();
        Long offerId = objectMapper.readTree(offerRes.getResponse().getContentAsString()).get("id").asLong();
        Long contractId = objectMapper.readTree(offerRes.getResponse().getContentAsString()).get("contractId").asLong();

        mockMvc.perform(post("/api/professional/casting/offers/" + offerId + "/respond")
                        .session(actorSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"ACCEPT\",\"note\":\"Excited to join!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OFFER_ACCEPTED"));

        mockMvc.perform(post("/api/professional/casting/artist-contracts/" + contractId + "/sign")
                        .session(actorSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"signatureName\":\"" + actorUser.getFullName() + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contractStatus").value("SIGNED"))
                .andExpect(jsonPath("$.applicationStatus").value("CONFIRMED"));

        mockMvc.perform(get("/api/dashboard/ops/selection/summary")
                        .session(castSession)
                        .param("projectId", String.valueOf(projectId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.confirmed[?(@.applicationId==" + applicationId + ")].offerStatus").value("CONFIRMED"));

        // 6. Bidirectional Studio Messages & Assigned Shooting Schedule Sync
        mockMvc.perform(post("/api/dashboard/ops/messages")
                        .session(castSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"artistId\":" + artist.getId() + ",\"projectId\":" + projectId + ",\"subject\":\"Script Packet\",\"messageBody\":\"Table read tomorrow\",\"attachmentUrl\":\"/uploads/script.pdf\",\"attachmentName\":\"script.pdf\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/professional/casting/studio-messages")
                        .session(actorSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"companyId\":" + studio.getId() + ",\"projectId\":" + projectId + ",\"subject\":\"Re: Script Packet\",\"messageBody\":\"Received script, will be there!\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.senderRole").value("ACTOR"));

        mockMvc.perform(post("/api/dashboard/production/schedule")
                        .session(castSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"projectId\":" + projectId + ",\"sceneTitle\":\"Interrogation Scene 4\",\"scheduleDate\":\"" + LocalDate.now().plusDays(10) + "\",\"callTime\":\"06:30 AM\",\"wrapTime\":\"06:30 PM\",\"locationName\":\"Film City Stage 2\",\"artistIds\":[" + artist.getId() + "]}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/professional/casting/shoot-schedules").session(actorSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.projectId==" + projectId + ")].sceneTitle").value("Interrogation Scene 4"));

        // 7. Log Actor Fee Payment & verify dedicated Casting-side My Actors Hub sub-dashboard
        mockMvc.perform(post("/api/dashboard/ops/expenses")
                        .session(castSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"projectId\":" + projectId + ",\"artistId\":" + artist.getId() + ",\"category\":\"ARTIST_FEE\",\"title\":\"50% Signing Advance\",\"amountInr\":45000,\"paymentStatus\":\"PAID\",\"paymentMethod\":\"UPI\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/dashboard/ops/cast-actors-hub")
                        .session(castSession)
                        .param("projectId", String.valueOf(projectId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.confirmedCount").value(1))
                .andExpect(jsonPath("$.summary.totalPaidInr").value(45000.0))
                .andExpect(jsonPath("$.summary.totalPendingInr").value(45000.0))
                .andExpect(jsonPath("$.actors[?(@.artistId==" + artist.getId() + ")].actorSignatureName").value(actorUser.getFullName()))
                .andExpect(jsonPath("$.actors[?(@.artistId==" + artist.getId() + ")].payments[0].title").value("50% Signing Advance"));
    }

    private MockHttpSession loginJson(MockMvc mockMvc, String url, String email) throws Exception {
        MvcResult res = mockMvc.perform(post(url)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"Secret123!\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) res.getRequest().getSession(false);
    }

    private MockHttpSession loginCompany(MockMvc mockMvc, String email) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"Secret123!\",\"portal\":\"COMPANY\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) res.getRequest().getSession(false);
    }
}
