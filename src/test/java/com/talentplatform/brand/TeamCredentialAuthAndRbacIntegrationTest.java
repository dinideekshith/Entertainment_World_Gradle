package com.talentplatform.brand;

import com.example.demo.EntertainmentWorldApplication;
import com.example.demo.model.UserAccount;
import com.example.demo.model.UserRole;
import com.example.demo.model.VerificationStatus;
import com.example.demo.repository.UserAccountRepository;
import com.example.demo.service.SessionAuthService;
import com.talentplatform.brand.enums.PlanType;
import com.talentplatform.brand.model.BrandProfile;
import com.talentplatform.brand.repository.BrandProfileRepository;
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

import java.math.BigDecimal;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = EntertainmentWorldApplication.class)
@Transactional
class TeamCredentialAuthAndRbacIntegrationTest {

    @Autowired private WebApplicationContext wac;
    @Autowired private UserAccountRepository userRepo;
    @Autowired private BrandProfileRepository brandRepo;
    @Autowired private PasswordService passwordService;
    @Autowired private ObjectMapper objectMapper;

    private MockHttpSession sessionFor(UserAccount user) {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(SessionAuthService.SESSION_USER_ID, user.getId());
        session.setAttribute(SessionAuthService.SESSION_USER_ROLE, user.getRole().name());
        session.setAttribute(SessionAuthService.SESSION_ROLE_PREFIX + user.getRole().name(), user.getId());
        return session;
    }

    @Test
    void adminCreatesCredentials_teamMembersSignInWithJwt_andRbacRestrictionsEnforced() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(wac).build();
        long ts = System.nanoTime();
        String adminEmail = "cred-admin-" + ts + "@test.com";
        String cmEmail = "cm-cred-" + ts + "@test.com";
        String fmEmail = "fm-cred-" + ts + "@test.com";

        UserAccount adminUser = new UserAccount("Workspace Admin", adminEmail, passwordService.hash("AdminPass#1"), UserRole.BRAND);
        adminUser.setVerificationStatus(VerificationStatus.APPROVED);
        adminUser.setEmailVerified(true);
        adminUser = userRepo.save(adminUser);

        BrandProfile brand = new BrandProfile();
        brand.setBrandName("CredBrand Co");
        brand.setAccountEmail(adminEmail);
        brand.setPlanType(PlanType.BRAND_AGENCY);
        brand.setSubscriptionTier(PlanType.BRAND_AGENCY);
        brand = brandRepo.save(brand);

        MockHttpSession adminSession = sessionFor(adminUser);
        mvc.perform(get("/api/v1/brand/me").session(adminSession)).andExpect(status().isOk());

        // 1. Admin creates Campaign Manager with explicit password
        MvcResult cmCredRes = mvc.perform(post("/api/v1/brand/" + brand.getId() + "/team-credentials")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "fullName": "Priya Campaign",
                                  "role": "CAMPAIGN_MANAGER",
                                  "password": "CmSecret@2026",
                                  "campaignScope": "ALL"
                                }
                                """.formatted(cmEmail)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(cmEmail))
                .andExpect(jsonPath("$.workspaceRole").value("CAMPAIGN_MANAGER"))
                .andReturn();
        long cmMemberId = objectMapper.readTree(cmCredRes.getResponse().getContentAsString()).path("member").path("id").asLong();

        // Password must be securely hashed in DB
        UserAccount cmUser = userRepo.findByEmailAndRole(cmEmail, UserRole.BRAND).orElseThrow();
        assertNotEquals("CmSecret@2026", cmUser.getPassword());
        assertTrue(passwordService.matches("CmSecret@2026", cmUser.getPassword()));

        // 2. Admin creates Finance Manager with auto-generated password
        MvcResult fmCredRes = mvc.perform(post("/api/v1/brand/" + brand.getId() + "/team-credentials")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "fullName": "Rohan Finance",
                                  "role": "FINANCE_MANAGER",
                                  "generatePassword": true
                                }
                                """.formatted(fmEmail)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.workspaceRole").value("FINANCE_MANAGER"))
                .andExpect(jsonPath("$.generatedPassword", not(blankOrNullString())))
                .andReturn();
        String fmPassword = objectMapper.readTree(fmCredRes.getResponse().getContentAsString()).path("generatedPassword").asString();

        // 3. Invalid password, role mismatch, or team name mismatch rejected with 401
        mvc.perform(post("/api/v1/brand/auth/sign-in")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + cmEmail + "\",\"password\":\"WrongPassword!\"}"))
                .andExpect(status().isUnauthorized());

        mvc.perform(post("/api/v1/brand/auth/sign-in")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + cmEmail + "\",\"password\":\"CmSecret@2026\",\"teamName\":\"Priya Campaign\",\"role\":\"FINANCE_MANAGER\"}"))
                .andExpect(status().isUnauthorized());

        mvc.perform(post("/api/v1/brand/auth/sign-in")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + cmEmail + "\",\"password\":\"CmSecret@2026\",\"teamName\":\"Wrong Team\",\"role\":\"CAMPAIGN_MANAGER\"}"))
                .andExpect(status().isUnauthorized());

        // 4. Valid sign-in with teamName + role issues JWT token for Campaign Manager
        MvcResult cmSignIn = mvc.perform(post("/api/v1/brand/auth/sign-in")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + cmEmail + "\",\"password\":\"CmSecret@2026\",\"teamName\":\"Priya Campaign\",\"role\":\"CAMPAIGN_MANAGER\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workspaceRole").value("CAMPAIGN_MANAGER"))
                .andExpect(jsonPath("$.token", not(blankOrNullString())))
                .andReturn();
        String cmJwt = objectMapper.readTree(cmSignIn.getResponse().getContentAsString()).path("token").asString();

        // 5. Valid sign-in issues JWT token for Finance Manager
        MvcResult fmSignIn = mvc.perform(post("/api/v1/brand/auth/sign-in")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + fmEmail + "\",\"password\":\"" + fmPassword + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workspaceRole").value("FINANCE_MANAGER"))
                .andExpect(jsonPath("$.token", not(blankOrNullString())))
                .andReturn();
        String fmJwt = objectMapper.readTree(fmSignIn.getResponse().getContentAsString()).path("token").asString();

        // 6. Campaign Manager via JWT: allowed to create campaign & upload promo video; blocked from billing & admin settings
        mvc.perform(post("/api/v1/brand/" + brand.getId() + "/campaigns")
                        .header("Authorization", "Bearer " + cmJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Summer Reel\",\"category\":\"Beauty\",\"budgetPerTalent\":20000}"))
                .andExpect(status().is2xxSuccessful())
                .andExpect(jsonPath("$.title").value("Summer Reel"));

        MvcResult vidRes = mvc.perform(post("/api/v1/brand/" + brand.getId() + "/videos")
                        .header("Authorization", "Bearer " + cmJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Brand Teaser\",\"videoUrl\":\"https://example.com/teaser.mp4\"}"))
                .andExpect(status().is2xxSuccessful())
                .andReturn();
        JsonNode vidNode = objectMapper.readTree(vidRes.getResponse().getContentAsString());
        long videoId = vidNode.has("id") ? vidNode.path("id").asLong() : vidNode.path("video").path("id").asLong();

        assertEquals(6, PlanType.BRAND_AGENCY.getTeamSeatsLimit());

        // Admin sees all teams (3), while non-Admin sees only their own team (1)
        mvc.perform(get("/api/v1/brand/" + brand.getId() + "/team-members")
                        .session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(3))));

        mvc.perform(get("/api/v1/brand/" + brand.getId() + "/team-members")
                        .header("Authorization", "Bearer " + cmJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].email").value(cmEmail));

        mvc.perform(get("/api/v1/brand/" + brand.getId() + "/team-members")
                        .header("Authorization", "Bearer " + fmJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].email").value(fmEmail));

        mvc.perform(get("/api/v1/brand/" + brand.getId() + "/overview")
                        .header("Authorization", "Bearer " + cmJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.walletBalanceInr").doesNotExist());

        mvc.perform(get("/api/v1/brand/" + brand.getId() + "/invoices")
                        .header("Authorization", "Bearer " + cmJwt))
                .andExpect(status().isForbidden());

        mvc.perform(put("/api/v1/brand/" + brand.getId() + "/sop-rules")
                        .header("Authorization", "Bearer " + cmJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requireFinancialApproval\":false}"))
                .andExpect(status().isForbidden());

        // 7. Finance Manager via JWT: allowed to view & create invoices; blocked from campaigns, deleting assets, and role changes
        mvc.perform(get("/api/v1/brand/" + brand.getId() + "/invoices")
                        .header("Authorization", "Bearer " + fmJwt))
                .andExpect(status().isOk());

        mvc.perform(post("/api/v1/brand/" + brand.getId() + "/invoices")
                        .header("Authorization", "Bearer " + fmJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subtotal\":10000}"))
                .andExpect(status().is2xxSuccessful());

        mvc.perform(post("/api/v1/brand/" + brand.getId() + "/campaigns")
                        .header("Authorization", "Bearer " + fmJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Blocked Camp\",\"category\":\"Tech\",\"budgetPerTalent\":15000}"))
                .andExpect(status().isForbidden());

        mvc.perform(delete("/api/v1/brand/" + brand.getId() + "/videos/" + videoId)
                        .header("Authorization", "Bearer " + fmJwt))
                .andExpect(status().isForbidden());

        mvc.perform(patch("/api/v1/brand/" + brand.getId() + "/team-members/" + cmMemberId + "/role")
                        .header("Authorization", "Bearer " + fmJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"ADMIN\"}"))
                .andExpect(status().isForbidden());
    }
}
