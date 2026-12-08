package com.example.demo.controller;

import com.example.demo.model.UserAccount;
import com.example.demo.service.PlatformPaymentService;
import com.example.demo.service.SessionAuthService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/platform/payments")
public class PlatformPaymentController {

    private final PlatformPaymentService paymentService;
    private final SessionAuthService sessionAuthService;

    public PlatformPaymentController(PlatformPaymentService paymentService, SessionAuthService sessionAuthService) {
        this.paymentService = paymentService;
        this.sessionAuthService = sessionAuthService;
    }

    @GetMapping
    public List<Map<String, Object>> list(
            @RequestParam(required = false) String relatedModule,
            @RequestParam(required = false) Long relatedRecordId,
            HttpServletRequest request
    ) {
        UserAccount actor = sessionAuthService.requireUser(request);
        return paymentService.listForUser(actor, relatedModule, relatedRecordId);
    }

    @GetMapping("/{id}")
    public Map<String, Object> getOne(@PathVariable("id") Long id, HttpServletRequest request) {
        return paymentService.getOne(sessionAuthService.requireUser(request), id);
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(paymentService.createRecord(sessionAuthService.requireUser(request), body));
    }

    @PatchMapping("/{id}/status")
    public Map<String, Object> updateStatus(
            @PathVariable("id") Long id,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        return paymentService.updatePaymentStatus(sessionAuthService.requireUser(request), id, body);
    }
}
