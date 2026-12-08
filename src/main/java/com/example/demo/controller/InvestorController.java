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
            @PathVariable("id") Long id,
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
            @RequestParam(required = false) BigDecimal minRoi,
            HttpServletRequest request
    ) {
        UserAccount investor = sessionAuthService.requireUser(request, UserRole.INVESTOR);
        return investorWorkspaceService.listOpenProjects(investor, q, genre, minTicket, maxTicket, productionStage, minRoi);
    }

    @GetMapping("/projects/{projectId}/pitch-deck")
    public Map<String, Object> projectPitchDeck(@PathVariable("projectId") Long projectId, HttpServletRequest request) {
        UserAccount investor = sessionAuthService.requireUser(request, UserRole.INVESTOR);
        return investorWorkspaceService.getProjectPitchAndFinancials(investor, projectId);
    }

    @PostMapping("/projects/{projectId}/sign-nda")
    public Map<String, Object> signProjectNda(
            @PathVariable("projectId") Long projectId,
            @RequestBody(required = false) Map<String, Object> body,
            HttpServletRequest request
    ) {
        UserAccount investor = sessionAuthService.requireUser(request, UserRole.INVESTOR);
        boolean accepted = body == null || !body.containsKey("accepted")
                || Boolean.TRUE.equals(body.get("accepted"))
                || "true".equalsIgnoreCase(String.valueOf(body.get("accepted")));
        return investorWorkspaceService.signProjectNda(investor, projectId, accepted);
    }

    @PostMapping({"/marketplace/{projectId}/express-interest", "/marketplace/{projectId}/request"})
    public Map<String, Object> expressInterestOrCommit(
            @PathVariable("projectId") Long projectId,
            @RequestBody(required = false) Map<String, Object> body,
            HttpServletRequest request
    ) {
        UserAccount investor = sessionAuthService.requireUser(request, UserRole.INVESTOR);
        return investorWorkspaceService.expressInterestOrCommit(investor, projectId, body != null ? body : Map.of());
    }

    @GetMapping("/deals/{dealId}/tranches")
    public List<Map<String, Object>> getDealTranches(@PathVariable("dealId") Long dealId, HttpServletRequest request) {
        UserAccount investor = sessionAuthService.requireUser(request, UserRole.INVESTOR);
        return investorWorkspaceService.getDealTranches(investor, dealId);
    }

    @PatchMapping("/deals/{dealId}/tranches")
    public Map<String, Object> updateDealTranches(
            @PathVariable("dealId") Long dealId,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        UserAccount investor = sessionAuthService.requireUser(request, UserRole.INVESTOR);
        return investorWorkspaceService.updateDealTranches(investor, dealId, body);
    }

    @GetMapping("/team")
    public List<Map<String, Object>> getTeamMembers(HttpServletRequest request) {
        UserAccount investor = sessionAuthService.requireUser(request, UserRole.INVESTOR);
        return investorWorkspaceService.getTeamMembers(investor);
    }

    @PostMapping("/team")
    public List<Map<String, Object>> addTeamMember(
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        UserAccount investor = sessionAuthService.requireUser(request, UserRole.INVESTOR);
        return investorWorkspaceService.addTeamMember(investor, body);
    }

    @DeleteMapping("/team/{memberId}")
    public List<Map<String, Object>> removeTeamMember(
            @PathVariable("memberId") String memberId,
            HttpServletRequest request
    ) {
        UserAccount investor = sessionAuthService.requireUser(request, UserRole.INVESTOR);
        return investorWorkspaceService.removeTeamMember(investor, memberId);
    }

    @GetMapping("/deals")
    public List<Map<String, Object>> deals(HttpServletRequest request) {
        UserAccount investor = sessionAuthService.requireUser(request, UserRole.INVESTOR);
        return investorWorkspaceService.listInvestorDeals(investor);
    }

    @PatchMapping("/deals/{dealId}/stage")
    public Map<String, Object> updateDealStage(
            @PathVariable("dealId") Long dealId,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        UserAccount investor = sessionAuthService.requireUser(request, UserRole.INVESTOR);
        return investorWorkspaceService.updateDealStage(investor, dealId, body);
    }

    @GetMapping("/deals/{dealId}/messages")
    public List<Map<String, Object>> dealMessages(@PathVariable("dealId") Long dealId, HttpServletRequest request) {
        UserAccount investor = sessionAuthService.requireUser(request, UserRole.INVESTOR);
        return investorWorkspaceService.listDealMessagesForInvestor(investor, dealId);
    }

    @PostMapping("/deals/{dealId}/messages")
    public Map<String, Object> postDealMessage(
            @PathVariable("dealId") Long dealId,
            @RequestBody Map<String, String> body,
            HttpServletRequest request
    ) {
        UserAccount investor = sessionAuthService.requireUser(request, UserRole.INVESTOR);
        return investorWorkspaceService.postDealMessageAsInvestor(investor, dealId, body.get("messageText"));
    }

    @PostMapping("/deals/{dealId}/sign-term-sheet")
    public Map<String, Object> signTermSheet(
            @PathVariable("dealId") Long dealId,
            @RequestBody(required = false) Map<String, Object> body,
            HttpServletRequest request
    ) {
        UserAccount investor = sessionAuthService.requireUser(request, UserRole.INVESTOR);
        return investorWorkspaceService.signTermSheetAsInvestor(investor, dealId, body != null ? body : Map.of());
    }

    @GetMapping("/payouts")
    public List<Map<String, Object>> listPayouts(HttpServletRequest request) {
        UserAccount investor = sessionAuthService.requireUser(request, UserRole.INVESTOR);
        return investorWorkspaceService.listInvestorPayouts(investor);
    }

    @PostMapping("/notifications/{id}/read")
    public ResponseEntity<Map<String, Boolean>> markNotifRead(@PathVariable("id") Long id, HttpServletRequest request) {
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
