package com.example.demo.controller;

import com.example.demo.service.PlatformValidationService;
import com.example.demo.service.SessionAuthService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/platform/validation")
public class PlatformValidationController {

    private final PlatformValidationService validationService;
    private final SessionAuthService sessionAuthService;

    public PlatformValidationController(PlatformValidationService validationService, SessionAuthService sessionAuthService) {
        this.validationService = validationService;
        this.sessionAuthService = sessionAuthService;
    }

    @GetMapping("/transitions")
    public Map<String, ?> transitions(HttpServletRequest request) {
        sessionAuthService.requireUser(request);
        return validationService.getAllTransitions();
    }

    @PostMapping("/check-transition")
    public Map<String, Object> checkTransition(@RequestBody Map<String, String> body, HttpServletRequest request) {
        sessionAuthService.requireUser(request);
        String validated = validationService.validateTransition(
                body.get("domain"),
                body.get("currentStatus"),
                body.get("nextStatus")
        );
        return Map.of("valid", true, "nextStatus", validated);
    }
}
