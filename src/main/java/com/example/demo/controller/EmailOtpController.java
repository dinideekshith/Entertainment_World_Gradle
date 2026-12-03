package com.example.demo.controller;

import com.example.demo.service.EmailOtpService;
import com.example.demo.service.PhoneOtpService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth/otp")
public class EmailOtpController {

    private final EmailOtpService emailOtpService;

    @Autowired(required = false)
    private PhoneOtpService phoneOtpService;

    public EmailOtpController(EmailOtpService emailOtpService) {
        this.emailOtpService = emailOtpService;
    }

    @PostMapping("/send")
    public Map<String, Object> sendOtp(@RequestBody Map<String, Object> body) {
        String email = body == null || body.get("email") == null ? "" : String.valueOf(body.get("email"));
        String role = body == null || body.get("role") == null ? "" : String.valueOf(body.get("role"));
        return emailOtpService.sendOtp(email, role);
    }

    @PostMapping("/verify")
    public Map<String, Object> verifyOtp(@RequestBody Map<String, Object> body) {
        String email = body == null || body.get("email") == null ? "" : String.valueOf(body.get("email"));
        String role = body == null || body.get("role") == null ? "" : String.valueOf(body.get("role"));
        String otp = body == null || body.get("otp") == null ? "" : String.valueOf(body.get("otp"));
        return emailOtpService.verifyOtp(email, role, otp);
    }

    @PostMapping("/phone/send")
    public Map<String, Object> sendPhoneOtp(@RequestBody Map<String, Object> body) {
        String phone = body == null || body.get("phone") == null ? "" : String.valueOf(body.get("phone"));
        String role = body == null || body.get("role") == null ? "" : String.valueOf(body.get("role"));
        return phoneOtpService.sendPhoneOtp(phone, role);
    }

    @PostMapping("/phone/verify")
    public Map<String, Object> verifyPhoneOtp(@RequestBody Map<String, Object> body) {
        String phone = body == null || body.get("phone") == null ? "" : String.valueOf(body.get("phone"));
        String role = body == null || body.get("role") == null ? "" : String.valueOf(body.get("role"));
        String otp = body == null || body.get("otp") == null ? "" : String.valueOf(body.get("otp"));
        return phoneOtpService.verifyPhoneOtp(phone, role, otp);
    }

    @PostMapping("/forgot/send")
    public Map<String, Object> sendForgotPasswordOtp(@RequestBody Map<String, Object> body) {
        String email = body == null || body.get("email") == null ? "" : String.valueOf(body.get("email"));
        String role = body == null || body.get("role") == null ? "" : String.valueOf(body.get("role"));
        return emailOtpService.sendPasswordResetOtp(email, role);
    }

    @PostMapping("/forgot/verify")
    public Map<String, Object> verifyForgotPasswordOtp(@RequestBody Map<String, Object> body) {
        String email = body == null || body.get("email") == null ? "" : String.valueOf(body.get("email"));
        String role = body == null || body.get("role") == null ? "" : String.valueOf(body.get("role"));
        String otp = body == null || body.get("otp") == null ? "" : String.valueOf(body.get("otp"));
        return emailOtpService.verifyPasswordResetOtp(email, role, otp);
    }

    @PostMapping("/forgot/reset")
    public Map<String, Object> resetPasswordWithOtp(@RequestBody Map<String, Object> body) {
        String email = body == null || body.get("email") == null ? "" : String.valueOf(body.get("email"));
        String role = body == null || body.get("role") == null ? "" : String.valueOf(body.get("role"));
        String newPassword = body == null || body.get("newPassword") == null ? "" : String.valueOf(body.get("newPassword"));
        String confirmPassword = body == null || body.get("confirmPassword") == null ? "" : String.valueOf(body.get("confirmPassword"));
        return emailOtpService.resetPasswordWithOtp(email, role, newPassword, confirmPassword);
    }
}
