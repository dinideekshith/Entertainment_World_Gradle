package com.example.demo;

import com.example.demo.model.UserAccount;
import com.example.demo.model.UserRole;
import com.example.demo.model.Venue;
import com.example.demo.model.VenueEnquiry;
import com.example.demo.model.VerificationStatus;
import com.example.demo.repository.UserAccountRepository;
import com.example.demo.repository.VenueEnquiryRepository;
import com.example.demo.repository.VenueRepository;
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
import java.time.LocalDate;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = EntertainmentWorldApplication.class)
@Transactional
class WorkflowChatAccessIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private VenueRepository venueRepository;

    @Autowired
    private VenueEnquiryRepository venueEnquiryRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    private UserAccount createApprovedUser(String prefix, UserRole role) {
        String email = prefix + "-" + UUID.randomUUID().toString().substring(0, 8) + "@example.org";
        UserAccount user = new UserAccount(prefix + " User", email, "Secret123!", role);
        user.setVerificationStatus(VerificationStatus.APPROVED);
        user.setEmailVerified(true);
        return userAccountRepository.save(user);
    }

    private MockHttpSession login(String email, String loginPath) throws Exception {
        MvcResult res = mockMvc.perform(post(loginPath)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"Secret123!\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) res.getRequest().getSession(false);
    }

    @Test
    void testChatOnlyAllowedForWorkflowConnectedUsersAndLoggedInSender() throws Exception {
        UserAccount organizer = createApprovedUser("org", UserRole.EVENT_MANAGEMENT);
        UserAccount connectedVendor = createApprovedUser("vendor-conn", UserRole.VENDOR);
        UserAccount unrelatedVendor = createApprovedUser("vendor-other", UserRole.VENDOR);

        MockHttpSession orgSession = login(organizer.getEmail(), "/api/auth/events/login");
        MockHttpSession vendorSession = login(connectedVendor.getEmail(), "/api/auth/vendors/login");

        // Before workflow connection: contacts empty, direct chat blocked (403)
        mockMvc.perform(get("/api/platform/messages/contacts").session(orgSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(post("/api/platform/messages/with/" + connectedVendor.getId())
                        .session(orgSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"messageText\":\"Hello\"}"))
                .andExpect(status().isForbidden());

        // Create workflow connection: Venue + VenueEnquiry from organizer -> connectedVendor
        Venue venue = new Venue();
        venue.setVendor(connectedVendor);
        venue.setVenueName("Lotus Convention");
        venue.setVenueType("Convention Hall");
        venue.setCity("Hyderabad");
        venue.setPricePerDay(new BigDecimal("50000"));
        venue = venueRepository.save(venue);

        VenueEnquiry enquiry = new VenueEnquiry();
        enquiry.setEnquiryCode("ENQ-" + UUID.randomUUID().toString().substring(0, 6));
        enquiry.setVenue(venue);
        enquiry.setVendor(connectedVendor);
        enquiry.setRequester(organizer);
        enquiry.setCustomerName(organizer.getFullName());
        enquiry.setCustomerEmail(organizer.getEmail());
        enquiry.setEventDate(LocalDate.now().plusDays(15));
        enquiry.setGuestCount(300);
        enquiry.setStatus("PENDING");
        venueEnquiryRepository.save(enquiry);

        // Connected organizer sees ONLY connectedVendor (not unrelatedVendor)
        mockMvc.perform(get("/api/platform/messages/contacts").session(orgSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(connectedVendor.getId()));

        // Connected vendor sees ONLY organizer
        mockMvc.perform(get("/api/platform/messages/contacts").session(vendorSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(organizer.getId()));

        // Spoofed senderId in body is rejected (403)
        mockMvc.perform(post("/api/platform/messages/with/" + connectedVendor.getId())
                        .session(orgSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"senderId\":" + unrelatedVendor.getId() + ",\"messageText\":\"Spoof\"}"))
                .andExpect(status().isForbidden());

        // Legitimate message from logged-in organizer succeeds
        mockMvc.perform(post("/api/platform/messages/with/" + connectedVendor.getId())
                        .session(orgSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"messageText\":\"Confirming venue dates\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.senderId").value(organizer.getId()))
                .andExpect(jsonPath("$.mine").value(true));

        // Unrelated vendor is still blocked (403)
        mockMvc.perform(post("/api/platform/messages/with/" + unrelatedVendor.getId())
                        .session(orgSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"messageText\":\"Should fail\"}"))
                .andExpect(status().isForbidden());

        // Emoji message
        mockMvc.perform(post("/api/platform/messages/with/" + connectedVendor.getId())
                        .session(orgSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"messageText\":\"Confirmed! 🎉🔥\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.messageText").value("Confirmed! 🎉🔥"));

        // Image attachment
        MockMultipartFile imgFile = new MockMultipartFile("file", "venue.png", "image/png", "PNG-DATA".getBytes(StandardCharsets.UTF_8));
        MvcResult imgRes = mockMvc.perform(multipart("/api/platform/messages/with/" + connectedVendor.getId() + "/attachment")
                        .file(imgFile)
                        .session(orgSession)
                        .param("messageText", "Stage photo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attachmentType").value("IMAGE"))
                .andExpect(jsonPath("$.attachmentName").value("venue.png"))
                .andReturn();
        java.util.regex.Matcher m1 = java.util.regex.Pattern.compile("\"id\"\\s*:\\s*(\\d+)").matcher(imgRes.getResponse().getContentAsString());
        if (!m1.find()) throw new IllegalStateException("Missing image message id");
        long imgMsgId = Long.parseLong(m1.group(1));

        // PDF attachment
        MockMultipartFile pdfFile = new MockMultipartFile("file", "quote.pdf", "application/pdf", "PDF-DATA".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/platform/messages/with/" + organizer.getId() + "/attachment")
                        .file(pdfFile)
                        .session(vendorSession)
                        .param("messageText", ""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attachmentType").value("PDF"))
                .andExpect(jsonPath("$.attachmentName").value("quote.pdf"));

        // Connected recipient can download attachment; unrelated user gets 403
        mockMvc.perform(get("/api/platform/messages/attachment/" + imgMsgId).session(vendorSession))
                .andExpect(status().isOk());

        MockHttpSession otherSession = login(unrelatedVendor.getEmail(), "/api/auth/vendors/login");
        mockMvc.perform(get("/api/platform/messages/attachment/" + imgMsgId).session(otherSession))
                .andExpect(status().isForbidden());

        // Unsupported file type rejected (400)
        MockMultipartFile badFile = new MockMultipartFile("file", "script.exe", "application/octet-stream", "BAD".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/platform/messages/with/" + connectedVendor.getId() + "/attachment")
                        .file(badFile)
                        .session(orgSession))
                .andExpect(status().isBadRequest());
    }
}
