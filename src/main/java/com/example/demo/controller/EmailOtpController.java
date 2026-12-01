package com.example.demo.controller;

import com.example.demo.service.EmailOtpService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth/otp")
public class EmailOtpController {

    private final EmailOtpService emailOtpService;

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
}
