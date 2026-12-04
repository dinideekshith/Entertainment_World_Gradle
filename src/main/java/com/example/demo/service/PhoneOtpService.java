package com.example.demo.service;

import com.example.demo.model.EmailOtpVerification;
import com.example.demo.model.UserRole;
import com.example.demo.repository.EmailOtpVerificationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class PhoneOtpService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int OTP_EXPIRY_MINUTES = 5;
    private static final int RESEND_COOLDOWN_SECONDS = 60;
    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int RATE_LIMIT_WINDOW_MINUTES = 15;
    private static final int RATE_LIMIT_MAX_REQUESTS = 5;

    private final EmailOtpVerificationRepository otpRepository;
    private final SmsWhatsAppNotificationService smsWhatsAppService;

    public PhoneOtpService(
            EmailOtpVerificationRepository otpRepository,
            SmsWhatsAppNotificationService smsWhatsAppService
    ) {
        this.otpRepository = otpRepository;
        this.smsWhatsAppService = smsWhatsAppService;
    }

    @Transactional
    public Map<String, Object> sendPhoneOtp(String phoneRaw, String roleRaw) {
        String e164 = SmsWhatsAppNotificationService.normalizePhoneE164(phoneRaw);
        if (e164 == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please enter a valid 10-digit or E.164 mobile number.");
        }
        UserRole role = parseRole(roleRaw);
        String key = phoneKey(e164);
        LocalDateTime now = LocalDateTime.now();

        long recentCount = otpRepository.countByEmailAndRoleAndCreatedAtAfter(
                key, role, now.minusMinutes(RATE_LIMIT_WINDOW_MINUTES));
        if (recentCount >= RATE_LIMIT_MAX_REQUESTS) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many OTP requests for this number. Please try again after 15 minutes.");
        }

        otpRepository.findFirstByEmailAndRoleAndInvalidatedFalseAndUsedFalseOrderByIdDesc(key, role)
                .ifPresent(latest -> {
                    if (latest.getResendAvailableAt() != null && latest.getResendAvailableAt().isAfter(now)) {
                        long wait = Math.max(1, Duration.between(now, latest.getResendAvailableAt()).getSeconds());
                        throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                                "Please wait " + wait + " seconds before requesting another mobile OTP.");
                    }
                });

        List<EmailOtpVerification> active = otpRepository.findByEmailAndRoleAndInvalidatedFalseAndUsedFalse(key, role);
        for (EmailOtpVerification row : active) {
            row.setInvalidated(true);
        }
        if (!active.isEmpty()) {
            otpRepository.saveAll(active);
        }

        String otp = String.format("%06d", SECURE_RANDOM.nextInt(1_000_000));
        EmailOtpVerification entity = new EmailOtpVerification();
        entity.setEmail(key);
        entity.setRole(role);
        entity.setOtpHash(sha256(otp));
        entity.setExpiresAt(now.plusMinutes(OTP_EXPIRY_MINUTES));
        entity.setResendAvailableAt(now.plusSeconds(RESEND_COOLDOWN_SECONDS));
        entity.setCreatedAt(now);
        otpRepository.save(entity);

        String message = String.format(
                "Entertainment World: Your %s signup verification OTP is %s. Valid for %d minutes. Do not share it.",
                role.getDisplayName(), otp, OTP_EXPIRY_MINUTES
        );
        Map<String, Object> dispatch = smsWhatsAppService.dispatchSync(e164, message);
        boolean smsOk = Boolean.TRUE.equals(dispatch.get("smsOk"));
        boolean waOk = Boolean.TRUE.equals(dispatch.get("whatsappOk"));
        if (!smsOk && !waOk) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Could not deliver OTP via SMS or WhatsApp. SMS: " + dispatch.get("smsDetail")
                            + " | WhatsApp: " + dispatch.get("whatsappDetail")
            );
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("sent", true);
        out.put("phone", e164);
        out.put("smsStatus", dispatch.get("smsDetail"));
        out.put("whatsappStatus", dispatch.get("whatsappDetail"));
        out.put("message", "OTP sent to " + e164 + " (" + (smsOk && waOk ? "SMS & WhatsApp" : (smsOk ? "SMS" : "WhatsApp")) + ").");
        out.put("resendCooldownSeconds", RESEND_COOLDOWN_SECONDS);
        return out;
    }

    @Transactional
    public Map<String, Object> verifyPhoneOtp(String phoneRaw, String roleRaw, String otpRaw) {
        String e164 = SmsWhatsAppNotificationService.normalizePhoneE164(phoneRaw);
        if (e164 == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Valid mobile number is required.");
        }
        UserRole role = parseRole(roleRaw);
        String otp = otpRaw == null ? "" : otpRaw.trim();
        if (!otp.matches("\\d{6}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please enter a valid 6-digit mobile OTP.");
        }

        String key = phoneKey(e164);
        EmailOtpVerification latest = otpRepository
                .findFirstByEmailAndRoleAndInvalidatedFalseAndUsedFalseOrderByIdDesc(key, role)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "No active mobile OTP found. Please request a new OTP."));

        LocalDateTime now = LocalDateTime.now();
        if (latest.getExpiresAt().isBefore(now)) {
            latest.setInvalidated(true);
            otpRepository.save(latest);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mobile OTP has expired. Please request a new OTP.");
        }
        if (latest.getFailedAttempts() >= MAX_FAILED_ATTEMPTS) {
            latest.setInvalidated(true);
            otpRepository.save(latest);
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many invalid mobile OTP attempts. Please request a new OTP.");
        }

        if (!latest.getOtpHash().equals(sha256(otp))) {
            latest.setFailedAttempts(latest.getFailedAttempts() + 1);
            if (latest.getFailedAttempts() >= MAX_FAILED_ATTEMPTS) {
                latest.setInvalidated(true);
            }
            otpRepository.save(latest);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid mobile OTP.");
        }

        latest.setVerified(true);
        latest.setVerifiedAt(now);
        otpRepository.save(latest);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("verified", true);
        out.put("phone", e164);
        out.put("message", "Mobile number verified successfully.");
        return out;
    }

    @Transactional
    public void consumeVerifiedPhoneOtp(String phoneRaw, UserRole role) {
        String e164 = SmsWhatsAppNotificationService.normalizePhoneE164(phoneRaw);
        if (e164 == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please enter a valid mobile number.");
        }
        String key = phoneKey(e164);
        EmailOtpVerification latest = otpRepository
                .findFirstByEmailAndRoleAndInvalidatedFalseAndUsedFalseOrderByIdDesc(key, role)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Please verify your mobile number with OTP before registering."));

        LocalDateTime now = LocalDateTime.now();
        if (!latest.isVerified()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Mobile number is not verified yet. Please verify the mobile OTP first.");
        }
        if (latest.getExpiresAt().isBefore(now.minusMinutes(10))) {
            latest.setInvalidated(true);
            otpRepository.save(latest);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Mobile verification expired. Please verify a fresh OTP.");
        }
        latest.setUsed(true);
        latest.setUsedAt(now);
        otpRepository.save(latest);
    }

    private static String phoneKey(String e164) {
        return "PHONE:" + e164;
    }

    private static UserRole parseRole(String roleRaw) {
        try {
            return UserRole.valueOf(roleRaw == null ? "" : roleRaw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid account role.");
        }
    }

    private static String sha256(String value) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
