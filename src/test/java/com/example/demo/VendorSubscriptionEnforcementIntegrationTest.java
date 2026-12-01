package com.example.demo;

import com.example.demo.model.RazorpayPaymentTransaction;
import com.example.demo.model.SubscriptionPlan;
import com.example.demo.model.UserAccount;
import com.example.demo.model.UserRole;
import com.example.demo.model.VerificationStatus;
import com.example.demo.repository.RazorpayPaymentTransactionRepository;
import com.example.demo.repository.SubscriptionPlanRepository;
import com.example.demo.repository.UserAccountRepository;
import org.junit.jupiter.api.BeforeEach;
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

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = EntertainmentWorldApplication.class)
@Transactional
class VendorSubscriptionEnforcementIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private SubscriptionPlanRepository planRepository;

    @Autowired
    private RazorpayPaymentTransactionRepository razorpayTransactionRepository;

    private String seedPaidPaymentRef(UserAccount payer, BigDecimal amount) {
        String payId = "pay_test_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        RazorpayPaymentTransaction tx = new RazorpayPaymentTransaction();
        tx.setInternalTxnRef("RZP-TEST-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12));
        tx.setModuleType("ROLE_SUBSCRIPTION");
        tx.setPayerUserId(payer.getId());
        tx.setAmountInr(amount);
        tx.setCurrency("INR");
        tx.setRazorpayOrderId("order_test_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12));
        tx.setRazorpayPaymentId(payId);
        tx.setStatus("PAID");
        razorpayTransactionRepository.save(tx);
        return payId;
    }

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @Test
    void testVendorSubscriptionPlanConditionsEnforcedForFreePremiumAndPro() throws Exception {
        String email = "sub-vendor-" + UUID.randomUUID().toString().substring(0, 8) + "@example.org";
        UserAccount vendor = new UserAccount("Sub Vendor", email, "Secret123!", UserRole.VENDOR);
        vendor.setVerificationStatus(VerificationStatus.APPROVED);
        vendor.setEmailVerified(true);
        userAccountRepository.save(vendor);

        MvcResult loginRes = mockMvc.perform(post("/api/auth/vendors/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"Secret123!\"}"))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession session = (MockHttpSession) loginRes.getRequest().getSession(false);

        SubscriptionPlan premiumPlan = planRepository.findAll().stream()
                .filter(p -> p.getDashboardRole() == UserRole.VENDOR && "PREMIUM".equalsIgnoreCase(p.getTier()) && p.isActive())
                .findFirst().orElseThrow();
        SubscriptionPlan proPlan = planRepository.findAll().stream()
                .filter(p -> p.getDashboardRole() == UserRole.VENDOR && "PRO".equalsIgnoreCase(p.getTier()) && p.isActive())
                .findFirst().orElseThrow();

        // 1. FREE plan: 1 venue, 5 photos, 1 team account, no 360 tour, no multi-location, basic analytics, no export
        String v1Body = "{\"venueName\":\"Hall One\",\"venueType\":\"Banquet Hall\",\"description\":\"Grand banquet hall\",\"country\":\"India\",\"state\":\"Telangana\",\"city\":\"Hyderabad\",\"areaLocality\":\"Madhapur\",\"address\":\"Road 1\",\"pincode\":\"500081\",\"mapLink\":\"https://maps.google.com/?q=Madhapur\",\"contactCountryCode\":\"+91\",\"contactNumber\":\"9876543210\",\"venueCategory\":\"Indoor\",\"pricePerDay\":25000}";
        MvcResult v1Res = mockMvc.perform(post("/api/vendor/venues")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(v1Body))
                .andExpect(status().isCreated())
                .andReturn();
        java.util.regex.Matcher idM = java.util.regex.Pattern.compile("\"id\"\\s*:\\s*(\\d+)").matcher(v1Res.getResponse().getContentAsString());
        if (!idM.find()) throw new IllegalStateException("Missing venue id");
        long v1Id = Long.parseLong(idM.group(1));

        // 2nd venue blocked on FREE (403)
        mockMvc.perform(post("/api/vendor/venues")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(v1Body.replace("Hall One", "Hall Two")))
                .andExpect(status().isForbidden());

        // 360 tour upload blocked on FREE (403)
        MockMultipartFile tourFile = new MockMultipartFile("file", "tour.jpg", "image/jpeg", "JPG".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/vendor/venues/" + v1Id + "/media")
                        .file(tourFile)
                        .session(session)
                        .param("mediaType", "TOUR_360")
                        .param("title", "360 View"))
                .andExpect(status().isForbidden());

        // Multiple location blocked on FREE (403)
        mockMvc.perform(post("/api/vendor/locations")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"locationName\":\"Branch 1\",\"city\":\"Hyderabad\"}"))
                .andExpect(status().isForbidden());

        // Analytics BASIC + export blocked (403) on FREE
        mockMvc.perform(get("/api/vendor/analytics").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.analyticsLevel").value("BASIC"))
                .andExpect(jsonPath("$.allowReportExport").value(false))
                .andExpect(jsonPath("$.monthlyTrends", hasSize(0)));

        mockMvc.perform(get("/api/vendor/analytics/export").session(session))
                .andExpect(status().isForbidden());

        // 2. Activate PREMIUM: 3 venues, 360 tour, multi-location, detailed analytics, export still blocked
        String premPayId = seedPaidPaymentRef(vendor, new BigDecimal("50000"));
        mockMvc.perform(post("/api/subscriptions/subscribe")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"planId\":" + premiumPlan.getId() + ",\"billingCycle\":\"ANNUAL\",\"paymentReference\":\"" + premPayId + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tier").value("PREMIUM"));

        mockMvc.perform(post("/api/vendor/venues")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(v1Body.replace("Hall One", "Hall Two")))
                .andExpect(status().isCreated());

        mockMvc.perform(multipart("/api/vendor/venues/" + v1Id + "/media")
                        .file(tourFile)
                        .session(session)
                        .param("mediaType", "TOUR_360")
                        .param("title", "360 View"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/vendor/locations")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"locationName\":\"Branch 1\",\"city\":\"Hyderabad\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/vendor/analytics").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.analyticsLevel").value("DETAILED"))
                .andExpect(jsonPath("$.allowReportExport").value(false));

        mockMvc.perform(get("/api/vendor/analytics/export").session(session))
                .andExpect(status().isForbidden());

        // 3. Activate PRO: Report Export unlocked (200 CSV)
        String proPayId = seedPaidPaymentRef(vendor, new BigDecimal("100000"));
        mockMvc.perform(post("/api/subscriptions/subscribe")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"planId\":" + proPlan.getId() + ",\"billingCycle\":\"ANNUAL\",\"paymentReference\":\"" + proPayId + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tier").value("PRO"));

        mockMvc.perform(get("/api/vendor/analytics").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.allowReportExport").value(true));

        mockMvc.perform(get("/api/vendor/analytics/export").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Vendors Pro")));
    }
}
