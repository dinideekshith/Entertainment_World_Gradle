package com.example.demo.controller;

import com.example.demo.model.UserAccount;
import com.example.demo.model.UserRole;
import com.example.demo.model.VendorNotification;
import com.example.demo.repository.VendorNotificationRepository;
import com.example.demo.service.InvestorWorkspaceService;
import com.example.demo.service.SessionAuthService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/api/investor")
public class InvestorController {

    private final SessionAuthService sessionAuthService;
    private final InvestorWorkspaceService investorWorkspaceService;
    private final VendorNotificationRepository vendorNotificationRepo;

    public InvestorController(
            SessionAuthService sessionAuthService,
            InvestorWorkspaceService investorWorkspaceService,
            VendorNotificationRepository vendorNotificationRepo
    ) {
        this.sessionAuthService = sessionAuthService;
        this.investorWorkspaceService = investorWorkspaceService;
        this.vendorNotificationRepo = vendorNotificationRepo;
    }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard(HttpServletRequest request) {
        UserAccount investor = sessionAuthService.requireUser(request, UserRole.INVESTOR);
        return investorWorkspaceService.getInvestorDashboard(investor);
    }

    @GetMapping("/profile")
    public Map<String, Object> profile(HttpServletRequest request) {
        UserAccount investor = sessionAuthService.requireUser(request, UserRole.INVESTOR);
        return investorWorkspaceService.getProfile(investor);
    }

    @PutMapping("/profile")
    public Map<String, Object> updateProfile(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        UserAccount investor = sessionAuthService.requireUser(request, UserRole.INVESTOR);
        return investorWorkspaceService.updateProfile(investor, body);
    }

    @GetMapping("/requests")
    public List<Map<String, Object>> requests(HttpServletRequest request) {
        UserAccount investor = sessionAuthService.requireUser(request, UserRole.INVESTOR);
        return investorWorkspaceService.listInvestorRequests(investor);
    }

    @PostMapping("/requests/{id}/respond")
    public Map<String, Object> respondToRequest(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            HttpServletRequest request
    ) {
        UserAccount investor = sessionAuthService.requireUser(request, UserRole.INVESTOR);
        return investorWorkspaceService.respondToRequest(investor, id, body.get("action"), body.get("note"));
    }

    @GetMapping("/marketplace")
    public List<Map<String, Object>> marketplace(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String genre,
            @RequestParam(required = false) BigDecimal minTicket,
            @RequestParam(required = false) BigDecimal maxTicket,
            @RequestParam(required = false) String productionStage,
            HttpServletRequest request
    ) {
        sessionAuthService.requireUser(request, UserRole.INVESTOR);
        return investorWorkspaceService.listOpenProjects(q, genre, minTicket, maxTicket, productionStage);
    }

    @PostMapping("/marketplace/{projectId}/express-interest")
    public Map<String, Object> expressInterestOrCommit(
            @PathVariable Long projectId,
            @RequestBody(required = false) Map<String, Object> body,
            HttpServletRequest request
    ) {
        UserAccount investor = sessionAuthService.requireUser(request, UserRole.INVESTOR);
        return investorWorkspaceService.expressInterestOrCommit(investor, projectId, body != null ? body : Map.of());
    }

    @GetMapping("/deals")
    public List<Map<String, Object>> deals(HttpServletRequest request) {
        UserAccount investor = sessionAuthService.requireUser(request, UserRole.INVESTOR);
        return investorWorkspaceService.listInvestorDeals(investor);
    }

    @PatchMapping("/deals/{dealId}/stage")
    public Map<String, Object> updateDealStage(
            @PathVariable Long dealId,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        UserAccount investor = sessionAuthService.requireUser(request, UserRole.INVESTOR);
        return investorWorkspaceService.updateDealStage(investor, dealId, body);
    }

    @GetMapping("/deals/{dealId}/messages")
    public List<Map<String, Object>> dealMessages(@PathVariable Long dealId, HttpServletRequest request) {
        UserAccount investor = sessionAuthService.requireUser(request, UserRole.INVESTOR);
        return investorWorkspaceService.listDealMessagesForInvestor(investor, dealId);
    }

    @PostMapping("/deals/{dealId}/messages")
    public Map<String, Object> postDealMessage(
            @PathVariable Long dealId,
            @RequestBody Map<String, String> body,
            HttpServletRequest request
    ) {
        UserAccount investor = sessionAuthService.requireUser(request, UserRole.INVESTOR);
        return investorWorkspaceService.postDealMessageAsInvestor(investor, dealId, body.get("messageText"));
    }

    @PostMapping("/notifications/{id}/read")
    public ResponseEntity<Map<String, Boolean>> markNotifRead(@PathVariable Long id, HttpServletRequest request) {
        UserAccount investor = sessionAuthService.requireUser(request, UserRole.INVESTOR);
        vendorNotificationRepo.findById(id)
                .filter(n -> Objects.equals(n.getRecipient().getId(), investor.getId()))
                .ifPresent(n -> {
                    n.setReadFlag(true);
                    vendorNotificationRepo.save(n);
                });
        return ResponseEntity.ok(Map.of("read", true));
    }

    @PostMapping("/notifications/read-all")
    public ResponseEntity<Map<String, Boolean>> markAllRead(HttpServletRequest request) {
        UserAccount investor = sessionAuthService.requireUser(request, UserRole.INVESTOR);
        List<VendorNotification> list = vendorNotificationRepo.findByRecipientOrderByCreatedAtDesc(investor);
        list.forEach(n -> n.setReadFlag(true));
        vendorNotificationRepo.saveAll(list);
        return ResponseEntity.ok(Map.of("readAll", true));
    }
}
