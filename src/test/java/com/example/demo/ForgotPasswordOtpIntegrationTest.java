package com.example.demo;

import com.example.demo.model.UserAccount;
import com.example.demo.model.UserRole;
import com.example.demo.model.VerificationStatus;
import com.example.demo.repository.UserAccountRepository;
import jakarta.mail.BodyPart;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.util.Properties;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = EntertainmentWorldApplication.class)
@TestPropertySource(properties = {
        "app.mail.enabled=true",
        "spring.mail.username=test@example.com",
        "spring.mail.password=test-app-pass"
})
@Transactional
class ForgotPasswordOtpIntegrationTest {

    @Autowired private WebApplicationContext webApplicationContext;
    @Autowired private UserAccountRepository userAccountRepository;
    @MockitoBean private JavaMailSender mailSender;

    private MockMvc mvc;

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        when(mailSender.createMimeMessage()).thenAnswer(inv -> new MimeMessage(Session.getDefaultInstance(new Properties())));
    }

    private String extractOtpFromMessage(MimeMessage msg) throws Exception {
        Object content = msg.getContent();
        String text = content instanceof MimeMultipart mp
                ? extractMultipartText(mp)
                : String.valueOf(content);
        Matcher m = Pattern.compile(">(\\d{6})<").matcher(text);
        assertTrue(m.find(), "Expected 6-digit OTP in email body");
        return m.group(1);
    }

    private String extractMultipartText(MimeMultipart mp) throws Exception {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < mp.getCount(); i++) {
            BodyPart part = mp.getBodyPart(i);
            Object c = part.getContent();
            if (c instanceof MimeMultipart inner) sb.append(extractMultipartText(inner));
            else sb.append(c);
        }
        return sb.toString();
    }

    @Test
    void forgotPasswordRejectsAdminAndResetsNonAdminPasswordSoOnlyNewPasswordWorks() throws Exception {
        // 1. Admin is rejected
        mvc.perform(post("/api/auth/otp/forgot/send")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@entertainmentworld.com\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isBadRequest());

        // 2. Non-admin account (e.g. VENDOR)
        String email = "fp-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
        UserAccount user = new UserAccount("Reset Test Vendor", email, "OldPass@123", UserRole.VENDOR);
        user.setVerificationStatus(VerificationStatus.APPROVED);
        userAccountRepository.save(user);

        // Send OTP
        mvc.perform(post("/api/auth/otp/forgot/send")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"role\":\"VENDOR\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender, times(1)).send(captor.capture());
        String otp = extractOtpFromMessage(captor.getValue());

        // Verify OTP
        mvc.perform(post("/api/auth/otp/forgot/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"role\":\"VENDOR\",\"otp\":\"" + otp + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verified").value(true));

        // Reset Password
        mvc.perform(post("/api/auth/otp/forgot/reset")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"role\":\"VENDOR\",\"newPassword\":\"NewPass@456\",\"confirmPassword\":\"NewPass@456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        // Old password MUST fail (401)
        mvc.perform(post("/api/auth/vendors/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"OldPass@123\"}"))
                .andExpect(status().isUnauthorized());

        // New password MUST succeed (200)
        mvc.perform(post("/api/auth/vendors/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"NewPass@456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }
}
