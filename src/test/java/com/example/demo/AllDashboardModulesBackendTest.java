package com.example.demo;

import com.example.demo.model.UserAccount;
import com.example.demo.model.UserRole;
import com.example.demo.model.VerificationStatus;
import com.example.demo.repository.UserAccountRepository;
import com.talentplatform.brand.enums.PlanType;
import com.talentplatform.brand.model.BrandProfile;
import com.talentplatform.brand.repository.BrandProfileRepository;
import in.sp.main.repository.CastingCompanyRepository;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class AllDashboardModulesBackendTest {

    @Autowired
    private WebApplicationContext wac;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private BrandProfileRepository brandProfileRepository;

    @Autowired
    private CastingCompanyRepository castingCompanyRepository;

    private UserAccount ensureApprovedUser(String name, String email, String password, UserRole role) {
        return userAccountRepository.findByEmailAndRole(email, role).orElseGet(() -> {
            UserAccount u = new UserAccount(name, email, password, role);
            u.setVerificationStatus(VerificationStatus.APPROVED);
            return userAccountRepository.save(u);
        });
    }

    private MockHttpSession loginAs(MockMvc mockMvc, String loginUrl, String email, String password, String expectedRole) throws Exception {
        MvcResult result = mockMvc.perform(post(loginUrl)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.role").value(expectedRole))
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    @Test
    void adminDashboardModuleWorks() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(wac).build();
        MockHttpSession session = loginAs(mockMvc, "/api/auth/admin/login", "admin@entertainmentworld.com", "admin123", "ADMIN");

        mockMvc.perform(get("/api/admin/verifications").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/users").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/vendors").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/subscriptions/plans").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/subscriptions/analytics").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/support-tickets").session(session)).andExpect(status().isOk());
    }

    @Test
    void professionalsDashboardModuleWorks() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(wac).build();
        ensureApprovedUser("Test Actor", "test.actor@ew.com", "actor123", UserRole.ACTOR);
        MockHttpSession session = loginAs(mockMvc, "/api/auth/actors/login", "test.actor@ew.com", "actor123", "ACTOR");

        mockMvc.perform(get("/api/workflow/opportunities").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/api/platform/directory").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/api/platform/wishlist").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/api/platform/support").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/api/subscriptions/plans").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/api/professional/notifications").session(session)).andExpect(status().isOk());
        mockMvc.perform(post("/api/professional/notifications/read-all").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.readAll").value(true));
        mockMvc.perform(get("/api/professional/movie-promotions").session(session)).andExpect(status().isOk());
    }

    @Test
    void vendorsDashboardModuleWorks() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(wac).build();
        ensureApprovedUser("Test Vendor", "test.vendor@ew.com", "vendor123", UserRole.VENDOR);
        MockHttpSession session = loginAs(mockMvc, "/api/auth/vendors/login", "test.vendor@ew.com", "vendor123", "VENDOR");

        mockMvc.perform(get("/api/vendors/dashboard").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/api/vendors/profile").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/api/public/venues").session(session)).andExpect(status().isOk());

        String freshVendorEmail = "test.vendor.inv." + System.currentTimeMillis() + "@ew.com";
        ensureApprovedUser("Test Venue Vendor", freshVendorEmail, "vendor123", UserRole.VENDOR);
        MockHttpSession freshVendorSession = loginAs(mockMvc, "/api/auth/vendors/login", freshVendorEmail, "vendor123", "VENDOR");

        MvcResult venueRes = mockMvc.perform(post("/api/vendor/venues")
                        .session(freshVendorSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"venueName\":\"Grand Hall Test\",\"venueType\":\"Banquet Hall\",\"description\":\"Spacious indoor banquet venue\",\"country\":\"India\",\"state\":\"Maharashtra\",\"city\":\"Mumbai\",\"areaLocality\":\"Andheri West\",\"address\":\"12 Link Road, Andheri West\",\"pincode\":\"400053\",\"mapLink\":\"https://maps.google.com/?q=19.136,72.829\",\"contactCountryCode\":\"+91\",\"contactNumber\":\"9876543210\",\"venueCategory\":\"Indoor\",\"seatingCapacity\":200,\"pricePerDay\":25000}"))
                .andExpect(status().isCreated())
                .andReturn();
        long venueId = new tools.jackson.databind.ObjectMapper().readTree(venueRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult bookingRes = mockMvc.perform(post("/api/vendor/bookings")
                        .session(freshVendorSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"venueId\":" + venueId + ",\"customerName\":\"Event Co\",\"customerEmail\":\"event@ew.com\",\"eventDate\":\"2027-02-15\",\"guestCount\":120,\"totalAmount\":25000}"))
                .andExpect(status().isCreated())
                .andReturn();
        long bookingId = new tools.jackson.databind.ObjectMapper().readTree(bookingRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/vendor/bookings/" + bookingId + "/invoice").session(freshVendorSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookingId").value(bookingId))
                .andExpect(jsonPath("$.totalAmount").value(25000))
                .andExpect(jsonPath("$.invoiceNumber").isNotEmpty());
    }

    @Test
    void eventManagementDashboardModuleWorks() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(wac).build();
        ensureApprovedUser("Test Events", "test.events@ew.com", "events123", UserRole.EVENT_MANAGEMENT);
        MockHttpSession session = loginAs(mockMvc, "/api/auth/events/login", "test.events@ew.com", "events123", "EVENT_MANAGEMENT");

        mockMvc.perform(get("/api/organizer/dashboard").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/api/organizer/profile").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/api/events").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/api/organizer/bookings").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/api/organizer/venues/search").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/api/organizer/notifications").session(session)).andExpect(status().isOk());
    }

    @Test
    void castingProductionsDashboardModuleWorks() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(wac).build();
        ensureApprovedUser("Test Casting", "test.casting@ew.com", "casting123", UserRole.CASTING);
        MockHttpSession session = loginAs(mockMvc, "/api/auth/casting/login", "test.casting@ew.com", "casting123", "CASTING");
        castingCompanyRepository.findByCompanyEmailIgnoreCase("test.casting@ew.com").ifPresent(c -> {
            c.setSubscriptionActive(true);
            castingCompanyRepository.save(c);
        });

        mockMvc.perform(get("/api/dashboard/overview").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/api/dashboard/movies-reels/reviews").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/api/dashboard/movies-reels/views").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.byMovieId").isMap())
                .andExpect(jsonPath("$.totalViews").isNumber());
        mockMvc.perform(get("/api/workflow/opportunities").session(session)).andExpect(status().isOk());
    }

    @Test
    void brandPromotionsDashboardModuleWorks() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(wac).build();
        ensureApprovedUser("Test Brand", "test.brand@ew.com", "brand123", UserRole.BRAND);
        BrandProfile bp = new BrandProfile();
        bp.setBrandName("Test Brand");
        bp.setLegalEntityName("Test Brand Pvt Ltd");
        bp.setIndustryCategory("Media");
        bp.setAccountEmail("test.brand@ew.com");
        bp.setPlanType(PlanType.PREMIUM_1499);
        bp = brandProfileRepository.save(bp);

        MockHttpSession session = loginAs(mockMvc, "/api/auth/brands/login", "test.brand@ew.com", "brand123", "BRAND");

        mockMvc.perform(get("/api/v1/brand/plans").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/brand/" + bp.getId() + "/overview").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/brand/" + bp.getId() + "/campaigns").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/brand/" + bp.getId() + "/talents").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/brand/" + bp.getId() + "/invoices").session(session)).andExpect(status().isOk());
    }

    @Test
    void usersDashboardModuleWorks() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(wac).build();
        ensureApprovedUser("Test User", "test.user@ew.com", "user123", UserRole.USER);
        MockHttpSession session = loginAs(mockMvc, "/api/auth/users/login", "test.user@ew.com", "user123", "USER");

        mockMvc.perform(get("/api/public/venues").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/api/platform/directory").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/api/workflow/opportunities").session(session)).andExpect(status().isOk());
    }

    @Test
    void roleAccessAndUnauthenticatedProtectionEnforced() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(wac).build();

        mockMvc.perform(get("/api/admin/vendors")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/vendors/dashboard")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/organizer/dashboard")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/dashboard/overview")).andExpect(status().isUnauthorized());

        ensureApprovedUser("Test User", "test.user@ew.com", "user123", UserRole.USER);
        MockHttpSession userSession = loginAs(mockMvc, "/api/auth/users/login", "test.user@ew.com", "user123", "USER");
        mockMvc.perform(get("/api/admin/vendors").session(userSession)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/events").session(userSession)).andExpect(status().isForbidden());
    }
}
