package com.example.demo;

import com.example.demo.model.*;
import com.example.demo.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = EntertainmentWorldApplication.class)
@Transactional
class MultiCategoryVendorIntegrationTest {

    @Autowired private WebApplicationContext webApplicationContext;
    @Autowired private UserAccountRepository userAccountRepository;
    @Autowired private VendorProfileRepository vendorProfileRepository;
    @Autowired private VendorCategoryRepository vendorCategoryRepository;
    @Autowired private EmailOtpVerificationRepository emailOtpVerificationRepository;
    @Autowired private SubscriptionPlanRepository subscriptionPlanRepository;

    private MockMvc mockMvc() {
        return MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    private void markOtpVerified(String email, UserRole role) {
        EmailOtpVerification otp = new EmailOtpVerification();
        otp.setEmail(email.toLowerCase());
        otp.setRole(role);
        otp.setOtpHash("test-hash");
        otp.setExpiresAt(LocalDateTime.now().plusMinutes(5));
        otp.setResendAvailableAt(LocalDateTime.now().plusSeconds(60));
        otp.setVerified(true);
        otp.setVerifiedAt(LocalDateTime.now());
        otp.setCreatedAt(LocalDateTime.now());
        emailOtpVerificationRepository.save(otp);
    }

    private MockHttpSession registerApproveAndLoginVendor(MockMvc mvc, String email, String selectedCategories) throws Exception {
        markOtpVerified(email, UserRole.VENDOR);
        MockMultipartFile docFile = new MockMultipartFile(
                "documentFile", "license.pdf", "application/pdf", "%PDF-1.4\n1 0 obj\n<<>>\nendobj\ntrailer\n<<>>\n%%EOF".getBytes(StandardCharsets.UTF_8));

        mvc.perform(multipart("/api/auth/vendors/register")
                        .file(docFile)
                        .param("fullName", "Ramesh Kumar")
                        .param("email", email)
                        .param("password", "Secret@123")
                        .param("organizationName", "Royal Events & Entertainment")
                        .param("documentType", "Business License")
                        .param("documentNumber", "LIC-" + UUID.randomUUID().toString().substring(0, 8))
                        .param("city", "Hyderabad")
                        .param("area", "Madhapur")
                        .param("address", "Plot 42, Jubilee Hills")
                        .param("aboutUs", "Multi-service event vendor")
                        .param("acceptedTerms", "true")
                        .param("acceptedPrivacyPolicy", "true"))
                .andExpect(status().isCreated());

        UserAccount vendor = userAccountRepository.findByEmailAndRole(email, UserRole.VENDOR).orElseThrow();
        vendor.setVerificationStatus(VerificationStatus.APPROVED);
        userAccountRepository.save(vendor);

        MvcResult loginRes = mvc.perform(post("/api/auth/vendors/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"Secret@123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.redirectUrl").value("/dashboards/vendors.html"))
                .andReturn();
        MockHttpSession session = (MockHttpSession) loginRes.getRequest().getSession(false);

        if (selectedCategories != null && !selectedCategories.isBlank()) {
            for (String key : selectedCategories.split(",")) {
                mvc.perform(post("/api/vendor/multi/categories")
                                .session(session)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"categoryKey\":\"" + key.trim() + "\"}"))
                        .andExpect(status().isCreated());
            }
        }
        return session;
    }

    @Test
    void obsoleteCategoryVendorRegistrationReturnsGone() throws Exception {
        MockMvc mvc = mockMvc();
        mvc.perform(multipart("/api/category-vendors/register"))
                .andExpect(status().isGone());
    }

    @Test
    void commonRegistrationStartsWithZeroCategoriesAndOnboardingAddsCategoriesPostLogin() throws Exception {
        MockMvc mvc = mockMvc();
        String email = "onboard-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
        MockHttpSession vendorSession = registerApproveAndLoginVendor(mvc, email, null);

        mvc.perform(get("/api/vendor/multi/overview").session(vendorSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categories.length()").value(0));

        // Add categories post-login
        for (String key : List.of("STUDIO", "DECORATION")) {
            mvc.perform(post("/api/vendor/multi/categories")
                            .session(vendorSession)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"categoryKey\":\"" + key + "\",\"businessSubName\":\"Royal " + key + "\"}"))
                    .andExpect(status().isCreated());
        }

        mvc.perform(get("/api/vendor/multi/overview").session(vendorSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categories.length()").value(2));
    }

    @Test
    void multiCategoryVendorRegistrationListingsInventoryAndOrganizerDiscovery() throws Exception {
        MockMvc mvc = mockMvc();
        String email = "multi-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
        MockHttpSession vendorSession = registerApproveAndLoginVendor(
                mvc, email, "VENUE,PHOTOGRAPHY,MAKEUP,CATERING");

        UserAccount vendor = userAccountRepository.findByEmailAndRole(email, UserRole.VENDOR).orElseThrow();
        VendorProfile profile = vendorProfileRepository.findByUserAccount(vendor).orElseThrow();
        assertNotNull(profile.getVendorCode());
        assertTrue(profile.getVendorCode().startsWith("VND"));

        List<VendorCategory> cats = vendorCategoryRepository.findByUserAccountOrderByIdAsc(vendor);
        assertEquals(4, cats.size());

        // Create listings under PHOTOGRAPHY, MAKEUP, and CATERING
        for (String[] spec : List.of(
                new String[]{"PHOTOGRAPHY", "Candid Wedding Shoot", "45000"},
                new String[]{"MAKEUP", "Bridal Airbrush Team", "28000"},
                new String[]{"CATERING", "Royal South Indian Feast", "750"}
        )) {
            mvc.perform(post("/api/vendor/multi/listings")
                            .session(vendorSession)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"categoryKey\":\"" + spec[0] + "\",\"title\":\"" + spec[1] + "\",\"price\":" + spec[2] + ",\"city\":\"Hyderabad\"}"))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.categoryKey").value(spec[0]));
        }

        // Duplicate category should be rejected
        mvc.perform(post("/api/vendor/multi/categories")
                        .session(vendorSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"categoryKey\":\"MAKEUP\"}"))
                .andExpect(status().isConflict());

        // Toggle MAKEUP category paused & back active without losing listings
        VendorCategory makeupCat = cats.stream().filter(c -> "MAKEUP".equals(c.getCategoryKey())).findFirst().orElseThrow();
        mvc.perform(patch("/api/vendor/multi/categories/" + makeupCat.getId() + "/toggle").session(vendorSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
        mvc.perform(patch("/api/vendor/multi/categories/" + makeupCat.getId() + "/toggle").session(vendorSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));

        // Add Private Inventory with sensitive purchaseCost & damageNotes
        mvc.perform(post("/api/vendor/multi/inventory")
                        .session(vendorSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"categoryKey\":\"PHOTOGRAPHY\",\"itemName\":\"Sony A7S III Body\",\"totalQuantity\":3,\"reservedQuantity\":1,\"purchaseCost\":285000,\"damageNotes\":\"PRIVATE_INTERNAL_REPAIR_NOTE\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.availableQuantity").value(2));

        // Overview returns all 4 categories + real listing counts
        mvc.perform(get("/api/vendor/multi/overview").session(vendorSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vendorCode").value(profile.getVendorCode()))
                .andExpect(jsonPath("$.categories.length()").value(4));

        // Organizer search discovers Catering listing, and NEVER exposes private inventory/purchaseCost/damageNotes
        String orgEmail = "org-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
        UserAccount org = new UserAccount("Event Organizer", orgEmail, "x", UserRole.EVENT_MANAGEMENT);
        userAccountRepository.save(org);
        MockHttpSession orgSession = new MockHttpSession();
        orgSession.setAttribute(com.example.demo.service.SessionAuthService.SESSION_USER_ID, org.getId());
        orgSession.setAttribute(com.example.demo.service.SessionAuthService.SESSION_USER_ROLE, UserRole.EVENT_MANAGEMENT.name());
        orgSession.setAttribute(com.example.demo.service.SessionAuthService.SESSION_ROLE_PREFIX + UserRole.EVENT_MANAGEMENT.name(), org.getId());

        MvcResult orgSearch = mvc.perform(get("/api/organizer/service-vendors/search")
                        .session(orgSession)
                        .param("category", "Catering"))
                .andExpect(status().isOk())
                .andReturn();
        String orgJson = orgSearch.getResponse().getContentAsString();
        assertTrue(orgJson.contains("Royal South Indian Feast"));
        assertFalse(orgJson.contains("PRIVATE_INTERNAL_REPAIR_NOTE"));
        assertFalse(orgJson.contains("285000"));

        // Cross-vendor isolation: a second vendor cannot toggle or delete vendor 1's category
        String email2 = "other-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
        MockHttpSession vendor2Session = registerApproveAndLoginVendor(mvc, email2, "VENUE");
        mvc.perform(patch("/api/vendor/multi/categories/" + makeupCat.getId() + "/toggle").session(vendor2Session))
                .andExpect(status().isNotFound());
    }
}
