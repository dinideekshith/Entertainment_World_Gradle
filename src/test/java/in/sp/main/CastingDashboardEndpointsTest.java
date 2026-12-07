package in.sp.main;

import com.example.demo.EntertainmentWorldApplication;
import com.example.demo.model.UserAccount;
import com.example.demo.model.UserRole;
import com.example.demo.repository.UserAccountRepository;
import in.sp.main.entity.ArtistProfile;
import in.sp.main.entity.CastingCompany;
import in.sp.main.entity.CastingProject;
import in.sp.main.entity.ProjectApplication;
import in.sp.main.repository.ArtistProfileRepository;
import in.sp.main.repository.CastingCompanyRepository;
import in.sp.main.repository.CastingProjectRepository;
import in.sp.main.repository.ProjectApplicationRepository;
import in.sp.main.service.DataSeedService;
import in.sp.main.service.PasswordService;
import in.sp.main.service.SessionAuthHelper;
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

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = EntertainmentWorldApplication.class)
class CastingDashboardEndpointsTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private CastingCompanyRepository companyRepo;

    @Autowired
    private ArtistProfileRepository artistRepo;

    @Autowired
    private PasswordService passwordService;

    @Autowired
    private DataSeedService seedService;

    @Autowired
    private UserAccountRepository userAccountRepo;

    @Autowired
    private CastingProjectRepository projectRepo;

    @Autowired
    private ProjectApplicationRepository appRepo;

    @Test
    @Transactional
    void verifyStaticAssetsAndDashboardEndpoints() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        // 1. Static dashboard resources resolve cleanly
        mockMvc.perform(get("/dashboard.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("ew-dashboard-ops.js")));
        mockMvc.perform(get("/js/ew-dashboard-ops.js")).andExpect(status().isOk());
        mockMvc.perform(get("/js/ew-dashboard.js")).andExpect(status().isOk());

        // 2. Create isolated transactional Casting Company & Artist fixtures and authenticate
        CastingCompany company = new CastingCompany();
        company.setRepresentativeName("Test Casting Director " + suffix);
        company.setCompanyName("Test Casting Studio " + suffix);
        company.setCompanyLogoPath("/assets/images/hero-spotlight.jpg");
        company.setCompanyEmail("casting-" + suffix + "@example.org");
        company.setContactNumber("+91 9820000001");
        company.setPasswordHash(passwordService.hash("Test@1234"));
        company.setCompanyAddress("Plot 10, Test Road");
        company.setCity("Mumbai");
        company.setState("Maharashtra");
        company.setCountry("India");
        company.setCompanyDescription("Isolated test casting studio");
        company.setAccountStatus("Approved");
        company.setAccountSuspension("Active");
        company.setVerifiedBadge(true);
        company.setActivePassCode("PASS_3_SUBSCRIPTION");
        company.setActivePassName("Subscription Pass");
        company.setSubscriptionActive(true);
        company.setSubscriptionExpiry(LocalDate.now().plusMonths(3));
        company.setContactViewsTotal(500);
        company.setPortfolioViewsTotal(1000);
        company.setAuditionInvitesTotal(500);
        company = companyRepo.save(company);
        seedService.createDefaultFolders(company.getId());

        ArtistProfile testArtist = new ArtistProfile();
        testArtist.setFullName("Test Performer " + suffix);
        testArtist.setCategory("Actor");
        testArtist.setGender("Any");
        testArtist.setAge(25);
        testArtist.setCity("Mumbai");
        testArtist.setAgencyName("Independent");
        testArtist.setExpertise("Professional");
        testArtist.setLanguages("Hindi, English");
        testArtist.setBio("Transactional test performer");
        testArtist.setEmail("artist-" + suffix + "@example.org");
        testArtist.setPhone("+91 9820000002");
        testArtist.setAvatarUrl("");
        testArtist.setSkills("Acting, Screen Test");
        testArtist.setHasVideo(false);
        testArtist = artistRepo.save(testArtist);

        MvcResult loginRes = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + company.getCompanyEmail() + "\",\"password\":\"Test@1234\",\"portal\":\"COMPANY\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value(SessionAuthHelper.ROLE_COMPANY))
                .andReturn();
        MockHttpSession session = (MockHttpSession) loginRes.getRequest().getSession(false);
        assertNotNull(session);

        // 3. Verify RecruiterDashboardController endpoints
        mockMvc.perform(get("/api/dashboard/overview").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalActorsCount").isNumber())
                .andExpect(jsonPath("$.activeProjectsCount").isNumber())
                .andExpect(jsonPath("$.totalApplicationsCount").isNumber())
                .andExpect(jsonPath("$.upcomingAuditionsCount").isNumber())
                .andExpect(jsonPath("$.shortlistedCount").isNumber())
                .andExpect(jsonPath("$.selectedCount").isNumber())
                .andExpect(jsonPath("$.recentActivities").isArray())
                .andExpect(jsonPath("$.chartData.monthlyActivity").isArray())
                .andExpect(jsonPath("$.chartData.applicationsByStatus").exists());

        mockMvc.perform(get("/api/dashboard/projects").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        mockMvc.perform(get("/api/dashboard/applications").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applications").isArray())
                .andExpect(jsonPath("$.statusCounts").exists());

        mockMvc.perform(post("/api/dashboard/artists/search")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skills\":\"Acting\",\"verifiedOnly\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.artists").isArray());

        mockMvc.perform(get("/api/dashboard/artists/recommended").param("type", "AI_MATCH").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.artists").isArray())
                .andExpect(jsonPath("$.projects").isArray());

        // 4. Verify CastingOperationsController endpoints
        mockMvc.perform(get("/api/dashboard/ops/auditions").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.auditions").isArray())
                .andExpect(jsonPath("$.stats").exists());

        mockMvc.perform(get("/api/dashboard/ops/compare").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.compared").isArray())
                .andExpect(jsonPath("$.availableArtists").isArray());

        mockMvc.perform(get("/api/dashboard/ops/selection/summary").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shortlisted").isArray())
                .andExpect(jsonPath("$.selected").isArray())
                .andExpect(jsonPath("$.backups").isArray());

        mockMvc.perform(get("/api/dashboard/ops/messages").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.messages").isArray());

        mockMvc.perform(get("/api/dashboard/ops/reports").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.actorReport").exists())
                .andExpect(jsonPath("$.projectReport").isArray())
                .andExpect(jsonPath("$.auditionReport").exists())
                .andExpect(jsonPath("$.selectionReport").isArray())
                .andExpect(jsonPath("$.financialSummary").exists());

        mockMvc.perform(get("/api/dashboard/ops/reports/export-excel").session(session))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString(".xls")));

        MvcResult pdfRes = mockMvc.perform(get("/api/dashboard/ops/reports/export-pdf").session(session))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn();
        String pdfHeader = new String(pdfRes.getResponse().getContentAsByteArray(), 0,
                Math.min(5, pdfRes.getResponse().getContentAsByteArray().length), StandardCharsets.US_ASCII);
        assertTrue(pdfHeader.startsWith("%PDF"), "Expected valid PDF binary header");

        mockMvc.perform(get("/api/dashboard/ops/team").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.members").isArray());

        mockMvc.perform(get("/api/dashboard/ops/contracts").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contracts").isArray());

        mockMvc.perform(get("/api/dashboard/ops/expenses").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expenses").isArray())
                .andExpect(jsonPath("$.summary").exists());

        // 5. Verify Project CRUD lifecycle (rolled back cleanly by @Transactional)
        MvcResult createProjectRes = mockMvc.perform(multipart("/api/dashboard/projects")
                        .session(session)
                        .param("projectTitle", "Integration Verification Call")
                        .param("projectType", "Feature Film")
                        .param("productionHouseName", "Test Banner Productions")
                        .param("castingCompanyName", company.getCompanyName())
                        .param("projectDetails", "Automated endpoint verification call")
                        .param("projectLanguage", "Hindi")
                        .param("projectStage", "Casting Open")
                        .param("targetCategory", "Actor"))
                .andExpect(status().isCreated())
                .andReturn();
        long createdProjectId = extractFirstId(createProjectRes.getResponse().getContentAsString());

        mockMvc.perform(put("/api/dashboard/projects/" + createdProjectId)
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"projectTitle\":\"Updated Verification Call\",\"budget\":\"Rs. 25,000/day\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.project.projectTitle").value("Updated Verification Call"));

        mockMvc.perform(patch("/api/dashboard/projects/" + createdProjectId + "/status")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PAUSED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.project.status").value("PAUSED"));

        // Verify audition schedule + team CRUD + expense + verification roundtrips against temporary project
        long sampleArtistId = testArtist.getId();

        MvcResult audCreateRes = mockMvc.perform(post("/api/dashboard/ops/auditions")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"projectId\":" + createdProjectId + ",\"artistId\":" + sampleArtistId
                                + ",\"auditionMode\":\"Online\",\"auditionTime\":\"02:30 PM\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long audId = extractFirstId(audCreateRes.getResponse().getContentAsString());

        mockMvc.perform(delete("/api/dashboard/ops/auditions/" + audId).session(session))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/dashboard/projects/" + createdProjectId).session(session))
                .andExpect(status().isOk());

        MvcResult teamCreateRes = mockMvc.perform(post("/api/dashboard/ops/team")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Test Coordinator\",\"email\":\"coord-test@example.in\",\"password\":\"TeamPass123!\",\"roleTitle\":\"Casting Coordinator\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long teamId = extractFirstId(teamCreateRes.getResponse().getContentAsString());

        mockMvc.perform(put("/api/dashboard/ops/team/" + teamId)
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        mockMvc.perform(delete("/api/dashboard/ops/team/" + teamId).session(session))
                .andExpect(status().isOk());
    }

    @Test
    @Transactional
    void verifyActorAndInfluencerFiltersAcrossCastingDashboard() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        CastingCompany company = new CastingCompany();
        company.setRepresentativeName("Dir " + suffix);
        company.setCompanyName("Filter Studio " + suffix);
        company.setCompanyLogoPath("/assets/images/hero-spotlight.jpg");
        company.setCompanyEmail("filter-cast-" + suffix + "@example.org");
        company.setContactNumber("+91 9820001111");
        company.setPasswordHash(passwordService.hash("Test@1234"));
        company.setCompanyAddress("Mumbai");
        company.setCity("Mumbai");
        company.setState("Maharashtra");
        company.setCountry("India");
        company.setCompanyDescription("Filter test studio");
        company.setAccountStatus("Approved");
        company.setAccountSuspension("Active");
        company.setVerifiedBadge(true);
        company.setActivePassCode("PASS_3_SUBSCRIPTION");
        company.setActivePassName("Subscription Pass");
        company.setSubscriptionActive(true);
        company.setSubscriptionExpiry(LocalDate.now().plusMonths(3));
        company.setContactViewsTotal(500);
        company.setPortfolioViewsTotal(1000);
        company.setAuditionInvitesTotal(500);
        company = companyRepo.save(company);
        seedService.createDefaultFolders(company.getId());

        UserAccount actorAcc = new UserAccount("Actor Filter " + suffix, "act-f-" + suffix + "@example.org", "Secret123!", UserRole.ACTOR);
        userAccountRepo.save(actorAcc);
        UserAccount infAcc = new UserAccount("Inf Filter " + suffix, "inf-f-" + suffix + "@example.org", "Secret123!", UserRole.INFLUENCER);
        userAccountRepo.save(infAcc);

        ArtistProfile actorProf = new ArtistProfile();
        actorProf.setFullName("Actor Filter " + suffix);
        actorProf.setCategory("Actor");
        actorProf.setGender("Male");
        actorProf.setAge(27);
        actorProf.setCity("Mumbai");
        actorProf.setAgencyName("Independent");
        actorProf.setExpertise("Professional");
        actorProf.setLanguages("Hindi, English");
        actorProf.setEmail(actorAcc.getEmail());
        actorProf.setPhone("+91 9820002221");
        actorProf.setAvatarUrl("");
        actorProf.setPlatinumTier(true);
        actorProf = artistRepo.save(actorProf);

        ArtistProfile infProf = new ArtistProfile();
        infProf.setFullName("Inf Filter " + suffix);
        infProf.setCategory("Influencer");
        infProf.setGender("Female");
        infProf.setAge(24);
        infProf.setCity("Mumbai");
        infProf.setAgencyName("Independent");
        infProf.setExpertise("Professional");
        infProf.setLanguages("Hindi, English");
        infProf.setEmail(infAcc.getEmail());
        infProf.setPhone("+91 9820002222");
        infProf.setAvatarUrl("");
        infProf.setPlatinumTier(true);
        infProf = artistRepo.save(infProf);

        CastingProject proj = new CastingProject();
        proj.setCompanyId(company.getId());
        proj.setProjectTitle("Filter Movie " + suffix);
        proj.setProjectType("Feature Film");
        proj.setProductionHouseName(company.getCompanyName());
        proj.setCastingCompanyName(company.getCompanyName());
        proj.setProjectDetails("Details");
        proj.setProjectLanguage("Hindi");
        proj.setProjectStage("Casting Open");
        proj.setTargetCategory("Actor");
        proj.setStatus("ACTIVE");
        proj = projectRepo.save(proj);

        ProjectApplication actorApp = new ProjectApplication();
        actorApp.setProjectId(proj.getId());
        actorApp.setArtistId(actorProf.getId());
        actorApp.setRoleName("Lead");
        actorApp.setStatus("SHORTLISTED");
        appRepo.save(actorApp);

        ProjectApplication infApp = new ProjectApplication();
        infApp.setProjectId(proj.getId());
        infApp.setArtistId(infProf.getId());
        infApp.setRoleName("Promo Face");
        infApp.setStatus("SHORTLISTED");
        appRepo.save(infApp);

        MvcResult loginRes = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + company.getCompanyEmail() + "\",\"password\":\"Test@1234\",\"portal\":\"COMPANY\"}"))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession session = (MockHttpSession) loginRes.getRequest().getSession(false);

        // Save both into folders
        mockMvc.perform(post("/api/dashboard/folders/toggle/" + actorProf.getId()).session(session)).andExpect(status().isOk());
        mockMvc.perform(post("/api/dashboard/folders/toggle/" + infProf.getId()).session(session)).andExpect(status().isOk());

        // Search Artists filter
        mockMvc.perform(post("/api/dashboard/artists/search").session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"professionalType\":\"INFLUENCER\",\"keyword\":\"" + suffix + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.artists.length()").value(1))
                .andExpect(jsonPath("$.artists[0].id").value(infProf.getId()))
                .andExpect(jsonPath("$.artists[0].professionalType").value("INFLUENCER"));

        mockMvc.perform(post("/api/dashboard/artists/search").session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"professionalType\":\"ACTOR\",\"keyword\":\"" + suffix + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.artists.length()").value(1))
                .andExpect(jsonPath("$.artists[0].id").value(actorProf.getId()))
                .andExpect(jsonPath("$.artists[0].professionalType").value("ACTOR"));

        // Applications filter
        mockMvc.perform(get("/api/dashboard/applications").session(session)
                        .param("projectId", String.valueOf(proj.getId()))
                        .param("professionalType", "INFLUENCER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applications.length()").value(1))
                .andExpect(jsonPath("$.applications[0].artist.id").value(infProf.getId()));

        // Folders (Saved Artists) filter
        mockMvc.perform(get("/api/dashboard/folders").session(session)
                        .param("professionalType", "ACTOR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.artists[?(@.id==" + actorProf.getId() + ")]").isNotEmpty())
                .andExpect(jsonPath("$.artists[?(@.id==" + infProf.getId() + ")]").isEmpty());

        // Recommended filter
        mockMvc.perform(get("/api/dashboard/artists/recommended").session(session)
                        .param("tier", "PLATINUM")
                        .param("professionalType", "INFLUENCER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.artists[?(@.id==" + infProf.getId() + ")]").isNotEmpty())
                .andExpect(jsonPath("$.artists[?(@.id==" + actorProf.getId() + ")]").isEmpty());

        // Selection / Shortlisted summary filter
        mockMvc.perform(get("/api/dashboard/ops/selection/summary").session(session)
                        .param("projectId", String.valueOf(proj.getId()))
                        .param("professionalType", "INFLUENCER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shortlisted.length()").value(1))
                .andExpect(jsonPath("$.shortlisted[0].artistId").value(infProf.getId()));

        // Cast Actors Hub filter
        mockMvc.perform(get("/api/dashboard/ops/cast-actors-hub").session(session)
                        .param("projectId", String.valueOf(proj.getId()))
                        .param("professionalType", "ACTOR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.actors.length()").value(1))
                .andExpect(jsonPath("$.actors[0].artistId").value(actorProf.getId()));

        // Auditions filter
        mockMvc.perform(post("/api/dashboard/ops/auditions").session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"projectId\":" + proj.getId() + ",\"artistId\":" + infProf.getId() + ",\"auditionMode\":\"Online\"}"))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/dashboard/ops/auditions").session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"projectId\":" + proj.getId() + ",\"artistId\":" + actorProf.getId() + ",\"auditionMode\":\"Online\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/dashboard/ops/auditions").session(session)
                        .param("projectId", String.valueOf(proj.getId()))
                        .param("professionalType", "INFLUENCER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.auditions.length()").value(1))
                .andExpect(jsonPath("$.auditions[0].artistId").value(infProf.getId()));

        // History endpoint: Portfolio view + Contact unlock logged cleanly with viewCounts & searchHistory
        mockMvc.perform(post("/api/dashboard/artists/" + infProf.getId() + "/view-portfolio").session(session))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/dashboard/artists/" + actorProf.getId() + "/unlock-contact").session(session))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/dashboard/transactions").session(session)
                        .param("viewType", "ALL")
                        .param("tier", "ALL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.viewCounts.portfolioViews").value(1))
                .andExpect(jsonPath("$.viewCounts.contactViews").value(1))
                .andExpect(jsonPath("$.viewedItems.length()").value(2))
                .andExpect(jsonPath("$.searchHistory").isArray())
                .andExpect(jsonPath("$.expensePayments").isArray());
    }

    @Test
    @Transactional
    void verifyMarketDiscountedPassesAndTierGating() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        CastingCompany company = new CastingCompany();
        company.setRepresentativeName("Tier Guard " + suffix);
        company.setCompanyName("Tier Studio " + suffix);
        company.setCompanyLogoPath("/assets/images/hero-spotlight.jpg");
        company.setCompanyEmail("tier-" + suffix + "@example.org");
        company.setContactNumber("+91 9820000011");
        company.setPasswordHash(passwordService.hash("Test@1234"));
        company.setCompanyAddress("Bandra");
        company.setCity("Mumbai");
        company.setState("Maharashtra");
        company.setCountry("India");
        company.setCompanyDescription("Subscription tier test studio");
        company.setAccountStatus("Approved");
        company.setAccountSuspension("Active");
        company.setVerifiedBadge(true);
        company.setActivePassCode("PASS_1_CONTACT");
        company.setActivePassName("Contact View Pass");
        company.setSubscriptionActive(true);
        company.setSubscriptionExpiry(LocalDate.now().plusMonths(1));
        company.setContactViewsTotal(65);
        company.setPortfolioViewsTotal(200);
        company.setAuditionInvitesTotal(75);
        company.setProjectPromotionsRemaining(0);
        company = companyRepo.save(company);

        CastingProject proj = new CastingProject();
        proj.setCompanyId(company.getId());
        proj.setProjectTitle("Tier Gate Feature " + suffix);
        proj.setProjectType("Feature Film");
        proj.setProductionHouseName(company.getCompanyName());
        proj.setCastingCompanyName(company.getCompanyName());
        proj.setProjectDetails("Subscription gating test project");
        proj.setProjectLanguage("Hindi");
        proj.setProjectStage("Pre-production");
        proj.setTargetCategory("Actor");
        proj.setPostedDate(LocalDate.now());
        proj.setStatus("ACTIVE");
        proj = projectRepo.save(proj);

        MockHttpSession session = new MockHttpSession();
        session.setAttribute(SessionAuthHelper.SESSION_ROLE, SessionAuthHelper.ROLE_COMPANY);
        session.setAttribute(SessionAuthHelper.SESSION_USER_ID, company.getId());

        // 1. Verify market-benchmarked (-10% reduced) pricing & quotas
        mockMvc.perform(get("/api/subscription/passes").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.passes[0].passCode").value("PASS_1_CONTACT"))
                .andExpect(jsonPath("$.passes[0].basePriceInr").value(3150))
                .andExpect(jsonPath("$.passes[0].contactViewsLimit").value(65))
                .andExpect(jsonPath("$.passes[1].passCode").value("PASS_2_PROMOTION"))
                .andExpect(jsonPath("$.passes[1].basePriceInr").value(4050))
                .andExpect(jsonPath("$.passes[1].projectPromotionQuota").value(1))
                .andExpect(jsonPath("$.passes[2].passCode").value("PASS_3_SUBSCRIPTION"))
                .andExpect(jsonPath("$.passes[2].basePriceInr").value(13500))
                .andExpect(jsonPath("$.passes[2].projectPromotionQuota").value(2));

        // 2. Pass 1 capabilities & 402 gating on Pass 2/3 features
        mockMvc.perform(get("/api/dashboard/overview").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.company.planCapabilities.tierLevel").value(1))
                .andExpect(jsonPath("$.company.planCapabilities.canPromoteProject").value(false))
                .andExpect(jsonPath("$.company.planCapabilities.canExportExcel").value(false))
                .andExpect(jsonPath("$.company.planCapabilities.canUseRecommended").value(false));

        mockMvc.perform(get("/api/dashboard/artists/recommended").session(session))
                .andExpect(status().isPaymentRequired());
        mockMvc.perform(get("/api/dashboard/artists/export-excel").session(session))
                .andExpect(status().isPaymentRequired());
        mockMvc.perform(post("/api/dashboard/projects/" + proj.getId() + "/promote").session(session))
                .andExpect(status().isPaymentRequired());

        // 3. Upgrade to Pass 2 unlocks Recommended (Featured), Excel & Project Promotion, but keeps AI_MATCH gated to Pass 3
        company.setActivePassCode("PASS_2_PROMOTION");
        company.setActivePassName("Project Promotion Pass");
        company.setProjectPromotionsRemaining(1);
        companyRepo.save(company);

        mockMvc.perform(get("/api/dashboard/artists/recommended").param("tier", "FEATURED").session(session))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/dashboard/artists/export-excel").session(session))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/dashboard/projects/" + proj.getId() + "/promote").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.project.promoted").value(true));
        mockMvc.perform(get("/api/dashboard/artists/recommended").param("tier", "AI_MATCH").session(session))
                .andExpect(status().isPaymentRequired());

        // 4. Expired subscription automatically returns 402 Payment Required
        company.setSubscriptionExpiry(LocalDate.now().minusDays(1));
        companyRepo.save(company);
        mockMvc.perform(get("/api/dashboard/overview").session(session))
                .andExpect(status().isPaymentRequired());
    }

    private long extractFirstId(String json) {
        Matcher m = Pattern.compile("\"id\"\\s*:\\s*(\\d+)").matcher(json);
        assertTrue(m.find(), "Expected numeric id in response JSON: " + json);
        return Long.parseLong(m.group(1));
    }
}
