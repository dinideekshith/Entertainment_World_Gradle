package com.example.demo;

import com.example.demo.model.EmailOtpVerification;
import com.example.demo.model.UserAccount;
import com.example.demo.model.UserRole;
import com.example.demo.model.VerificationStatus;
import com.example.demo.repository.EmailOtpVerificationRepository;
import com.example.demo.repository.UserAccountRepository;
import com.talentplatform.brand.enums.PlanType;
import com.talentplatform.brand.model.BrandProfile;
import com.talentplatform.brand.repository.BrandProfileRepository;
import in.sp.main.repository.ArtistProfileRepository;
import in.sp.main.repository.CastingCompanyRepository;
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

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class ConnectedModulesReflectionTest {

    @Autowired
    private WebApplicationContext wac;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private EmailOtpVerificationRepository emailOtpVerificationRepository;

    private void markOtpVerified(String email, UserRole role) {
        EmailOtpVerification otp = new EmailOtpVerification();
        otp.setEmail(email.toLowerCase());
        otp.setRole(role);
        otp.setOtpHash("test-hash");
        otp.setExpiresAt(java.time.LocalDateTime.now().plusMinutes(5));
        otp.setResendAvailableAt(java.time.LocalDateTime.now().plusSeconds(60));
        otp.setVerified(true);
        otp.setVerifiedAt(java.time.LocalDateTime.now());
        otp.setCreatedAt(java.time.LocalDateTime.now());
        emailOtpVerificationRepository.save(otp);
    }

    @Autowired
    private ArtistProfileRepository artistProfileRepository;

    @Autowired
    private BrandProfileRepository brandProfileRepository;

    @Autowired
    private CastingCompanyRepository castingCompanyRepository;

    @Autowired
    private EmailOtpVerificationRepository emailOtpRepository;

    private void markOtpVerified(String email, UserRole role) {
        EmailOtpVerification otp = new EmailOtpVerification();
        otp.setEmail(email);
        otp.setRole(role);
        otp.setOtpHash("test-hash");
        otp.setExpiresAt(java.time.LocalDateTime.now().plusMinutes(10));
        otp.setResendAvailableAt(java.time.LocalDateTime.now());
        otp.setVerified(true);
        otp.setVerifiedAt(java.time.LocalDateTime.now());
        otp.setCreatedAt(java.time.LocalDateTime.now());
        emailOtpRepository.save(otp);
    }

    private void ensureApprovedUser(String name, String email, String password, UserRole role) {
        if (userAccountRepository.findByEmailAndRole(email, role).isEmpty()) {
            UserAccount u = new UserAccount(name, email, password, role);
            u.setVerificationStatus(VerificationStatus.APPROVED);
            userAccountRepository.save(u);
        }
    }

    private MockHttpSession loginAs(MockMvc mockMvc, String loginUrl, String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post(loginUrl)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    @Test
    void newActorSignupReflectsAcrossDirectoryEventsBrandsAndCasting() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(wac).build();
        ensureApprovedUser("Reflect User", "reflect.user@ew.com", "user123", UserRole.USER);
        ensureApprovedUser("Reflect Events", "reflect.events@ew.com", "events123", UserRole.EVENT_MANAGEMENT);
        ensureApprovedUser("Reflect Brand", "reflect.brand@ew.com", "brand123", UserRole.BRAND);

        BrandProfile bp = new BrandProfile();
        bp.setBrandName("Reflect Brand");
        bp.setLegalEntityName("Reflect Brand Pvt Ltd");
        bp.setIndustryCategory("Media");
        bp.setAccountEmail("reflect.brand@ew.com");
        bp.setPlanType(PlanType.PREMIUM_1499);
        bp = brandProfileRepository.save(bp);

        String actorName = "Aarav Kapoor Test";
        String actorEmail = "aarav.reflect@test-ew.com";
        markOtpVerified(actorEmail, UserRole.ACTOR);

        MockMultipartFile photo = new MockMultipartFile(
                "photoFile", "headshot.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3, 4});

        mockMvc.perform(multipart("/api/auth/actors/register")
                        .file(photo)
                        .param("fullName", actorName)
                        .param("email", actorEmail)
                        .param("password", "actor123")
                        .param("professionalCategory", "Actor")
                        .param("actingStartAge", "23")
                        .param("dateOfBirth", "2001-05-12")
                        .param("experienceCategory", "Intermediate")
                        .param("gender", "Male")
                        .param("phone", "+91 98111 22334")
                        .param("city", "Mumbai")
                        .param("portfolioOrBio", "Theatre and OTT actor"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true));

        UserAccount pendingActor = userAccountRepository.findByEmailAndRole(actorEmail, UserRole.ACTOR).orElseThrow();
        MockHttpSession adminSession = loginAs(mockMvc, "/api/auth/admin/login", "admin@entertainmentworld.com", "admin123");
        mockMvc.perform(post("/api/admin/verifications/" + pendingActor.getId() + "/approve").session(adminSession))
                .andExpect(status().isOk());

        assertTrue(artistProfileRepository.findByEmailIgnoreCase(actorEmail).isPresent());

        MockHttpSession userSession = loginAs(mockMvc, "/api/auth/users/login", "reflect.user@ew.com", "user123");
        MockHttpSession adminSession = loginAs(mockMvc, "/api/auth/admin/login", "admin@entertainmentworld.com", "admin123");
        UserAccount createdActor = userAccountRepository.findByEmailAndRole(actorEmail, UserRole.ACTOR).orElseThrow();
        mockMvc.perform(post("/api/admin/verifications/" + createdActor.getId() + "/approve").session(adminSession))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/platform/directory").session(userSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].fullName", hasItem(actorName)));

        MockHttpSession eventSession = loginAs(mockMvc, "/api/auth/events/login", "reflect.events@ew.com", "events123");
        mockMvc.perform(get("/api/organizer/professionals").session(eventSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].fullName", hasItem(actorName)));

        MockHttpSession brandSession = loginAs(mockMvc, "/api/auth/brands/login", "reflect.brand@ew.com", "brand123");
        mockMvc.perform(get("/api/v1/brand/" + bp.getId() + "/talents").session(brandSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].fullName", hasItem(actorName)));
    }

    @Test
    void newPartnerAppearsInDirectoryOnlyAfterAdminApproval() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(wac).build();
        ensureApprovedUser("Reflect User", "reflect.user@ew.com", "user123", UserRole.USER);

        String suffix = String.valueOf(System.currentTimeMillis());
        String studioEmail = "nova.studio." + suffix + "@test-ew.com";
        String studioOrg = "Nova Casting Studio " + suffix;
        markOtpVerified(studioEmail, UserRole.CASTING);

        MockMultipartFile doc = new MockMultipartFile(
                "documentFile", "studio-kyc.pdf", MediaType.APPLICATION_PDF_VALUE, "%PDF-1.4".getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/api/auth/casting/register")
                        .file(doc)
                        .param("fullName", "Nova Director")
                        .param("email", studioEmail)
                        .param("password", "studio123")
                        .param("organizationName", studioOrg)
                        .param("documentType", "Production Registration")
                        .param("documentNumber", "NOVA-2026-1"))
                .andExpect(status().isCreated());

        UserAccount pending = userAccountRepository.findByEmailAndRole(studioEmail, UserRole.CASTING).orElseThrow();
        MockHttpSession userSession = loginAs(mockMvc, "/api/auth/users/login", "reflect.user@ew.com", "user123");
        MockHttpSession adminSession = loginAs(mockMvc, "/api/auth/admin/login", "admin@entertainmentworld.com", "admin123");

        mockMvc.perform(get("/api/admin/verifications").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].email", hasItem(studioEmail)));

        mockMvc.perform(get("/api/platform/directory").session(userSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].organizationName", not(hasItem(studioOrg))));

        mockMvc.perform(post("/api/admin/verifications/" + pending.getId() + "/approve").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(get("/api/platform/directory").session(userSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].organizationName", hasItem(studioOrg)));

        MockHttpSession studioSession = loginAs(mockMvc, "/api/auth/casting/login", studioEmail, "studio123");
        castingCompanyRepository.findByCompanyEmailIgnoreCase(studioEmail).ifPresent(c -> {
            c.setSubscriptionActive(true);
            castingCompanyRepository.save(c);
        });
        mockMvc.perform(get("/api/dashboard/overview").session(studioSession))
                .andExpect(status().isOk());
    }

    @Test
    void adminSeesEveryModuleSignupAndCanBlockOrUnblock() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(wac).build();

        String userEmail = "new.user.block." + System.currentTimeMillis() + "@test-ew.com";
        mockMvc.perform(post("/api/auth/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Block Test User\",\"email\":\"" + userEmail + "\",\"password\":\"user123\",\"phone\":\"+91 90000 11111\",\"city\":\"Delhi\",\"preferredLanguages\":\"Hindi\"}"))
                .andExpect(status().isCreated());

        UserAccount createdUser = userAccountRepository.findByEmailAndRole(userEmail, UserRole.USER).orElseThrow();
        MockHttpSession adminSession = loginAs(mockMvc, "/api/auth/admin/login", "admin@entertainmentworld.com", "admin123");

        mockMvc.perform(get("/api/admin/users").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].email", hasItem(userEmail)));

        mockMvc.perform(post("/api/admin/users/" + createdUser.getId() + "/suspend").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.suspended").value(true));

        mockMvc.perform(post("/api/auth/users/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + userEmail + "\",\"password\":\"user123\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/admin/users/" + createdUser.getId() + "/reactivate").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.suspended").value(false));

        mockMvc.perform(post("/api/auth/users/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + userEmail + "\",\"password\":\"user123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }
}
