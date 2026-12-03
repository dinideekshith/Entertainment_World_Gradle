package com.talentplatform.brand.controller;

import com.example.demo.model.UserAccount;
import com.example.demo.model.UserRole;
import com.example.demo.service.SessionAuthService;
import com.talentplatform.brand.enums.HireRequestStatus;
import com.talentplatform.brand.model.*;
import com.talentplatform.brand.repository.*;
import com.talentplatform.brand.service.SubscriptionGuardService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/brand")
public class BrandAiController {

    private final SubscriptionGuardService guard;
    private final SessionAuthService sessionAuthService;
    private final CampaignRepository campaigns;
    private final BrandCampaignPitchRepository pitches;
    private final HireRequestRepository requests;
    private final NotificationRepository notifications;
    private final TeamMemberRepository members;
    private final PaymentInvoiceRepository invoices;
    private final WishlistItemRepository wishlists;
    private final BrandPromotionalVideoRepository videos;

    @Value("${gemini.api.key:${GEMINI_API_KEY:}}")
    private String geminiApiKey;

    public BrandAiController(SubscriptionGuardService guard,
                             SessionAuthService sessionAuthService,
                             CampaignRepository campaigns,
                             BrandCampaignPitchRepository pitches,
                             HireRequestRepository requests,
                             NotificationRepository notifications,
                             TeamMemberRepository members,
                             PaymentInvoiceRepository invoices,
                             WishlistItemRepository wishlists,
                             BrandPromotionalVideoRepository videos) {
        this.guard = guard;
        this.sessionAuthService = sessionAuthService;
        this.campaigns = campaigns;
        this.pitches = pitches;
        this.requests = requests;
        this.notifications = notifications;
        this.members = members;
        this.invoices = invoices;
        this.wishlists = wishlists;
        this.videos = videos;
    }

    @PostMapping("/{brandId}/ai-assistant")
    public Map<String, Object> askAssistant(@PathVariable Long brandId,
                                            @RequestBody Map<String, String> body,
                                            HttpServletRequest httpRequest) {
        UserAccount user = sessionAuthService.requireUser(httpRequest, UserRole.BRAND);
        BrandProfile profile = guard.profile(brandId);
        if (profile.getAccountEmail() == null || !profile.getAccountEmail().equalsIgnoreCase(user.getEmail())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have access to this brand workspace.");
        }

        String prompt = body == null ? "" : body.getOrDefault("prompt", body.getOrDefault("question", "")).trim();
        String mode = body == null ? "support" : body.getOrDefault("mode", "support").trim();
        if (prompt.isEmpty()) {
            return Map.of("reply", "Please enter a question or prompt about your Brand workspace.", "provider", "live-context");
        }

        List<Campaign> brandCampaigns = campaigns.findByBrandId(brandId);
        List<BrandCampaignPitch> brandPitches = pitches.findByBrandIdOrderByCreatedAtDesc(brandId);
        List<Notification> brandNotifications = notifications.findByBrandIdOrderByCreatedAtDesc(brandId);
        long unreadNotifs = brandNotifications.stream().filter(n -> !n.isRead()).count();
        int wishlistCount = wishlists.findByBrandId(brandId).size();
        int teamCount = members.findByBrandId(brandId).size() + 1;
        long pendingRequests = requests.countByBrandIdAndStatus(brandId, HireRequestStatus.PENDING_RESPONSE);
        List<PaymentInvoice> brandInvoices = invoices.findByBrandIdOrderByCreatedAtDesc(brandId);
        List<BrandPromotionalVideo> brandVideos = videos.findByBrandIdOrderByCreatedAtDescIdDesc(brandId);

        String brandName = profile.getBrandName() != null && !profile.getBrandName().isBlank()
                ? profile.getBrandName() : "Your Brand";
        String industry = profile.getIndustryCategory() != null ? profile.getIndustryCategory() : "General";
        String planName = profile.getSubscriptionTier() != null
                ? profile.getSubscriptionTier().name()
                : (profile.getPlanType() != null ? profile.getPlanType().name() : "FREE");

        String campaignSummary = brandCampaigns.isEmpty()
                ? "None yet"
                : brandCampaigns.stream().limit(5)
                .map(c -> c.getTitle() + " (" + c.getStatus() + ", ₹" + c.getBudgetPerTalent() + ")")
                .collect(Collectors.joining("; "));

        String contextSnapshot = String.format(
                "Brand: %s | Industry: %s | Plan: %s (%s) | Campaigns: %d (%s) | Pending Pitches: %d | Total Pitches: %d | Wishlist: %d | Unread Notifications: %d | Pending Hire Requests: %d | Team Seats Used: %d | Invoices: %d | Promotional Videos: %d",
                brandName, industry, planName, profile.getBillingCycle(),
                brandCampaigns.size(), campaignSummary,
                brandPitches.stream().filter(p -> "PENDING".equalsIgnoreCase(p.getStatus())).count(),
                brandPitches.size(), wishlistCount, unreadNotifs, pendingRequests, teamCount, brandInvoices.size(), brandVideos.size()
        );

        String geminiReply = tryCallGemini(prompt, mode, contextSnapshot, profile);
        if (geminiReply != null && !geminiReply.isBlank()) {
            return Map.of("reply", geminiReply, "provider", "gemini", "contextSummary", contextSnapshot);
        }

        String smartReply = buildContextualReply(prompt, mode, brandName, industry, planName,
                brandCampaigns, brandPitches, unreadNotifs, wishlistCount, teamCount, pendingRequests, brandInvoices, brandVideos);
        return Map.of("reply", smartReply, "provider", "live-context", "contextSummary", contextSnapshot);
    }

    @SuppressWarnings("unchecked")
    private String tryCallGemini(String prompt, String mode, String contextSnapshot, BrandProfile profile) {
        if (geminiApiKey == null || geminiApiKey.isBlank()) {
            return null;
        }
        try {
            String systemInstruction = "You are the Entertainment World Brand Workspace AI Assistant. "
                    + "Answer concisely, clearly, and actionably using ONLY the live brand dashboard data below. "
                    + "Mode: " + mode + ". "
                    + "Live Dashboard Context: " + contextSnapshot + ". "
                    + "About Company: " + (profile.getAboutCompany() != null ? profile.getAboutCompany() : "N/A") + ".";

            Map<String, Object> payload = Map.of(
                    "contents", List.of(Map.of(
                            "parts", List.of(Map.of("text", systemInstruction + "\n\nUser Prompt: " + prompt))
                    ))
            );
            Map<String, Object> resp = RestClient.create()
                    .post()
                    .uri("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=" + geminiApiKey.trim())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(Map.class);
            if (resp != null && resp.get("candidates") instanceof List<?> candidates && !candidates.isEmpty()) {
                Object first = candidates.get(0);
                if (first instanceof Map<?, ?> candMap && candMap.get("content") instanceof Map<?, ?> contentMap
                        && contentMap.get("parts") instanceof List<?> parts && !parts.isEmpty()
                        && parts.get(0) instanceof Map<?, ?> partMap) {
                    Object text = partMap.get("text");
                    if (text != null && !String.valueOf(text).isBlank()) {
                        return String.valueOf(text).trim();
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private String buildContextualReply(String prompt, String mode, String brandName, String industry, String planName,
                                        List<Campaign> brandCampaigns, List<BrandCampaignPitch> brandPitches,
                                        long unreadNotifs, int wishlistCount, int teamCount, long pendingRequests,
                                        List<PaymentInvoice> brandInvoices, List<BrandPromotionalVideo> brandVideos) {
        String lower = prompt.toLowerCase(Locale.ROOT);
        long pendingPitches = brandPitches.stream().filter(p -> "PENDING".equalsIgnoreCase(p.getStatus())).count();

        if ("brandboard".equalsIgnoreCase(mode)) {
            if (lower.contains("copy") || lower.contains("tagline") || lower.contains("bio") || lower.contains("about")) {
                return String.format(
                        "Brand Copy for %s (%s):\n\n"
                                + "• Tagline: \"%s — Crafting unforgettable %s moments with India's top creators.\"\n"
                                + "• Short Bio: \"%s partners with verified models, actors, and creators for high-impact %s campaigns across digital and live experiences.\"\n"
                                + "• CTA: \"Pitch your portfolio to %s's %d active campaign(s) today.\"",
                        brandName, industry, brandName, industry.toLowerCase(Locale.ROOT), brandName,
                        industry.toLowerCase(Locale.ROOT), brandName, brandCampaigns.size());
            }
            if (lower.contains("campaign") || lower.contains("brief") || lower.contains("idea") || lower.contains("shoot")) {
                return String.format(
                        "Campaign Brief Idea for %s (%s):\n\n"
                                + "• Title: \"%s Creator Spotlight Series\"\n"
                                + "• Target Talent: Models & Lifestyle Influencers\n"
                                + "• Deliverables: 2 Reels (30–45s) + 5 High-Res Stills + 1 Promotional Video cut\n"
                                + "• Tip: You currently have %d campaign post(s) and %d promotional video(s). Publish a promotional video in Company Profile so creators and end users see your brand story!",
                        brandName, industry, brandName, brandCampaigns.size(), brandVideos.size());
            }
            if (lower.contains("insight") || lower.contains("summary") || lower.contains("metric") || lower.contains("status") || lower.contains("report")) {
                return String.format(
                        "Live Brandboard Insights for %s:\n"
                                + "• Plan: %s | Team Seats Used: %d\n"
                                + "• Active Campaigns: %d | Incoming Pitches: %d (%d pending)\n"
                                + "• Wishlisted Creators: %d | Promotional Videos: %d\n"
                                + "• Unread Notifications: %d | Pending Hire Requests: %d | Invoices: %d",
                        brandName, planName, teamCount, brandCampaigns.size(), brandPitches.size(), pendingPitches,
                        wishlistCount, brandVideos.size(), unreadNotifs, pendingRequests, brandInvoices.size());
            }
            return String.format(
                    "Brandboard AI Suggestion for %s (%s):\n"
                            + "Based on your %s workspace (%d campaigns, %d pitches, %d promotional videos), here is an actionable response for \"%s\":\n"
                            + "1. Highlight %s's %s identity with a short 30s promotional video.\n"
                            + "2. Review your %d pending applicant pitch(es) in Brand Direct Hire.\n"
                            + "3. Re-engage your %d wishlisted creator(s) with a clear deliverable brief.",
                    brandName, industry, planName, brandCampaigns.size(), brandPitches.size(), brandVideos.size(),
                    prompt, brandName, industry, pendingPitches, wishlistCount);
        }

        if (lower.contains("notif") || lower.contains("alert") || lower.contains("unread")) {
            return String.format("%s currently has %d unread notification(s) and %d pending hire request(s). Opening the Notifications tab automatically marks your unread alerts as read.",
                    brandName, unreadNotifs, pendingRequests);
        }
        if (lower.contains("pitch") || lower.contains("inbox") || lower.contains("applic")) {
            return String.format("%s has %d total incoming pitch(es) (%d pending review) across %d campaign(s). Open Brand Direct Hire → Applicant Inbox to shortlist or accept pitches.",
                    brandName, brandPitches.size(), pendingPitches, brandCampaigns.size());
        }
        if (lower.contains("video") || lower.contains("promo")) {
            return String.format("%s has %d promotional video(s) published. You can upload a video file or paste a YouTube/Vimeo/MP4 link under My Profile / Company → Promotional Videos, and it appears automatically on User & Professional dashboards.",
                    brandName, brandVideos.size());
        }
        if (lower.contains("plan") || lower.contains("subscri") || lower.contains("pric") || lower.contains("tier")) {
            return String.format("%s is currently on the %s plan with %d team seat(s) in use. You can upgrade or switch between Monthly and Annual billing (2 months free) in the Subscription tab.",
                    brandName, planName, teamCount);
        }
        if (lower.contains("campaign") || lower.contains("post") || lower.contains("project")) {
            String list = brandCampaigns.isEmpty() ? "No campaigns posted yet."
                    : "Latest: " + brandCampaigns.stream().limit(3).map(Campaign::getTitle).collect(Collectors.joining(", ")) + ".";
            return String.format("%s has %d campaign post(s). %s You can create or edit campaigns in Brand Direct Hire or Campaign Post.",
                    brandName, brandCampaigns.size(), list);
        }
        if (lower.contains("seat") || lower.contains("team")) {
            return String.format("%s is currently using %d workspace seat(s) on the %s plan. Manage teammates in the Teams tab.",
                    brandName, teamCount, planName);
        }
        if (lower.contains("invoice") || lower.contains("bill") || lower.contains("pay")) {
            return String.format("%s has %d recorded invoice(s). Open Billing / Invoices to create or mark payments received.",
                    brandName, brandInvoices.size());
        }

        return String.format(
                "Live Snapshot for %s (%s • %s):\n"
                        + "• Campaigns: %d | Incoming Pitches: %d (%d pending)\n"
                        + "• Wishlisted Creators: %d | Promo Videos: %d\n"
                        + "• Unread Notifications: %d | Team Seats Used: %d\n"
                        + "Ask me about your campaigns, pitches, promotional videos, notifications, invoices, or subscription plan!",
                brandName, industry, planName, brandCampaigns.size(), brandPitches.size(), pendingPitches,
                wishlistCount, brandVideos.size(), unreadNotifs, teamCount);
    }
}
