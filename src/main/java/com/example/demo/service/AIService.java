package com.example.demo.service;

import com.example.demo.dto.AIChatRequest;
import com.example.demo.dto.AIChatResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.*;

@Service
public class AIService {

    private static final String GEMINI_API_BASE = "https://generativelanguage.googleapis.com/v1beta/models/";
    private static final String VERCEL_AI_GATEWAY_URL = "https://ai-gateway.vercel.sh/v1/chat/completions";
    private static final String GROQ_API_URL = "https://api.groq.com/openai/v1/chat/completions";
    private static final String SYSTEM_PROMPT =
            "You are the Entertainment World AI Assistant — a helpful, concise, and friendly guide for "
            + "India's casting, talent, brand promotions, event management, venue vendor, and film investment marketplace. "
            + "Help users navigate the portals (Admin, Professionals, Vendors Management, Service Vendors, Event Management, "
            + "Casting Productions, Brand Promotions, Influencers, Users, and Investors), subscription plans, Razorpay escrow payments, "
            + "team group chats, and general questions. "
            + "Always tailor your answer to the user's current dashboard when page context is provided. "
            + "Keep answers clear, structured, and accurate.";

    @Value("${gemini.api.key:${GEMINI_API_KEY:}}")
    private String apiKey;

    @Value("${gemini.api.model:${GEMINI_MODEL:google/gemini-2.0-flash}}")
    private String model;

    public boolean isConfigured() {
        return apiKey != null && !apiKey.trim().isEmpty();
    }

    private boolean isVercelGatewayKey() {
        return isConfigured() && apiKey.trim().startsWith("vck_");
    }

    private boolean isGroqKey() {
        return isConfigured() && apiKey.trim().startsWith("gsk_");
    }

    public String getModel() {
        String defaultModel = isGroqKey() ? "openai/gpt-oss-20b" : "google/gemini-2.0-flash";
        String configured = (model == null || model.trim().isEmpty()) ? defaultModel : model.trim();
        if (isVercelGatewayKey() && !configured.contains("/")) {
            return "google/" + configured;
        }
        return configured;
    }

    @SuppressWarnings("unchecked")
    public AIChatResponse chat(AIChatRequest request) {
        if (request == null || request.getMessage() == null || request.getMessage().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please enter a message before sending.");
        }

        String userMessage = request.getMessage().trim();
        if (userMessage.length() > 4000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message is too long (maximum 4000 characters).");
        }

        String activeModel = getModel();
        if (!isConfigured()) {
            String fallback = buildSmartFallbackReply(userMessage, request.getPageContext());
            return new AIChatResponse(fallback, "entertainment-world-assistant", Instant.now().toString(), false);
        }

        String systemText = buildDashboardSystemPrompt(request.getPageContext());

        if (isVercelGatewayKey() || isGroqKey()) {
            String endpointUrl = isGroqKey() ? GROQ_API_URL : VERCEL_AI_GATEWAY_URL;
            try {
                String gatewayReply = callOpenAiCompatibleGateway(endpointUrl, activeModel, systemText, request.getHistory(), userMessage);
                if (gatewayReply != null && !gatewayReply.isBlank()) {
                    return new AIChatResponse(gatewayReply, activeModel, Instant.now().toString(), true);
                }
            } catch (HttpClientErrorException | ResourceAccessException ignored) {
                // Fall back to dashboard-aware contextual assistant if provider credit/verification or network is unavailable
            }
            String fallback = buildSmartFallbackReply(userMessage, request.getPageContext());
            return new AIChatResponse(fallback, activeModel + " (assistant-fallback)", Instant.now().toString(), true);
        }

        List<Map<String, Object>> contents = new ArrayList<>();
        if (request.getHistory() != null) {
            int start = Math.max(0, request.getHistory().size() - 12);
            for (int i = start; i < request.getHistory().size(); i++) {
                AIChatRequest.AIChatTurn turn = request.getHistory().get(i);
                if (turn == null || turn.getText() == null || turn.getText().trim().isEmpty()) continue;
                String role = "model".equalsIgnoreCase(turn.getRole()) ? "model" : "user";
                contents.add(Map.of(
                        "role", role,
                        "parts", List.of(Map.of("text", turn.getText().trim()))
                ));
            }
        }
        contents.add(Map.of(
                "role", "user",
                "parts", List.of(Map.of("text", userMessage))
        ));

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("system_instruction", Map.of("parts", List.of(Map.of("text", systemText))));
        payload.put("contents", contents);
        payload.put("generationConfig", Map.of(
                "temperature", 0.7,
                "maxOutputTokens", 1024
        ));

        String geminiDirectModel = activeModel.startsWith("google/")
                ? activeModel.substring("google/".length())
                : activeModel;
        if (!geminiDirectModel.startsWith("gemini-")) {
            geminiDirectModel = "gemini-2.0-flash";
        }

        String endpoint = GEMINI_API_BASE + geminiDirectModel + ":generateContent?key=" + apiKey.trim();
        try {
            Map<String, Object> responseBody = RestClient.create()
                    .post()
                    .uri(endpoint)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(Map.class);

            String reply = extractReplyText(responseBody);
            if (!reply.isBlank()) {
                return new AIChatResponse(reply, geminiDirectModel, Instant.now().toString(), true);
            }
        } catch (HttpClientErrorException | ResourceAccessException ignored) {
            // Fall back to dashboard-aware contextual assistant if Gemini endpoint/key is unavailable
        }
        String fallback = buildSmartFallbackReply(userMessage, request.getPageContext());
        return new AIChatResponse(fallback, geminiDirectModel + " (assistant-fallback)", Instant.now().toString(), true);
    }

    @SuppressWarnings("unchecked")
    private String callOpenAiCompatibleGateway(String endpointUrl,
                                               String activeModel,
                                               String systemText,
                                               List<AIChatRequest.AIChatTurn> history,
                                               String userMessage) {
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", systemText));
        if (history != null) {
            int start = Math.max(0, history.size() - 12);
            for (int i = start; i < history.size(); i++) {
                AIChatRequest.AIChatTurn turn = history.get(i);
                if (turn == null || turn.getText() == null || turn.getText().trim().isEmpty()) continue;
                String role = "model".equalsIgnoreCase(turn.getRole()) ? "assistant" : "user";
                messages.add(Map.of("role", role, "content", turn.getText().trim()));
            }
        }
        messages.add(Map.of("role", "user", "content", userMessage));

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("model", activeModel);
        payload.put("messages", messages);
        payload.put("temperature", 0.7);
        payload.put("max_tokens", 2048);

        Map<String, Object> responseBody = RestClient.create()
                .post()
                .uri(endpointUrl)
                .header("Authorization", "Bearer " + apiKey.trim())
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(Map.class);

        if (responseBody == null) return "";
        Object choicesObj = responseBody.get("choices");
        if (!(choicesObj instanceof List<?> choices) || choices.isEmpty()) return "";
        Object first = choices.get(0);
        if (!(first instanceof Map<?, ?> choiceMap)) return "";
        Object msgObj = choiceMap.get("message");
        if (!(msgObj instanceof Map<?, ?> msgMap)) return "";
        Object content = msgMap.get("content");
        return content == null ? "" : String.valueOf(content).trim();
    }

    private String detectDashboardRole(String pageContext) {
        if (pageContext == null) return "HOME";
        String lower = pageContext.toLowerCase(Locale.ROOT);
        if (lower.contains("actors.html")) return "ACTOR";
        if (lower.contains("brands.html")) return "BRAND";
        if (lower.contains("events.html")) return "EVENT_MANAGEMENT";
        if (lower.contains("service-vendor.html")) return "SERVICE_VENDOR";
        if (lower.contains("vendors.html")) return "VENDOR";
        if (lower.contains("investor.html")) return "INVESTOR";
        if (lower.contains("influencer.html")) return "INFLUENCER";
        if (lower.contains("users.html")) return "USER";
        if (lower.contains("admin.html") || lower.contains("/admin/dashboard.html")) return "ADMIN";
        if (lower.contains("casting.html") || lower.contains("dashboard.html")) return "CASTING";
        return "HOME";
    }

    private String buildDashboardSystemPrompt(String pageContext) {
        String role = detectDashboardRole(pageContext);
        String roleGuidance = switch (role) {
            case "ACTOR" -> "Active Dashboard: Professionals / Actors (/dashboards/actors.html). "
                    + "Help with My Profile & photo/showreel uploads, Casting Calls & Brand Collaborations, Audition & Brand Invitations, "
                    + "My Network connections, Movie Contracts, and Plans & Billing (Basic Free ₹0/mo, Premium ₹199/mo, Pro Elite ₹399/mo).";
            case "BRAND" -> "Active Dashboard: Brand Promotions (/dashboards/brands.html). "
                    + "Help with Brand Direct Hire, Campaign Posts, Applicant Inbox pitches, Promotional Videos, Influencer Team squads, "
                    + "Razorpay Escrow payouts, and Brand Starter/Growth/Agency plans.";
            case "EVENT_MANAGEMENT" -> "Active Dashboard: Event Management (/dashboards/events.html). "
                    + "Help with creating & managing live events, Razorpay audience pass sales, booking venues & talent, and pitching sponsorships to Brands.";
            case "VENDOR" -> "Active Dashboard: Vendors Management (/dashboards/vendors.html). "
                    + "Help with listing shooting venues, studios, lighting, sound & production gear, managing bookings & quotations, and pitching to Brand & Event shoots.";
            case "SERVICE_VENDOR" -> "Active Dashboard: Service Vendor (/dashboards/service-vendor.html). "
                    + "Help with listing production & event services, responding to service bookings, quotations, and Razorpay payouts.";
            case "INVESTOR" -> "Active Dashboard: Investors (/dashboards/investor.html). "
                    + "Help with browsing funding-open film slates, reviewing studio pitches & ROI projections, and managing Deal Rooms with Casting Studios.";
            case "INFLUENCER" -> "Active Dashboard: Influencer (/dashboards/influencer.html). "
                    + "Help with creator profile & social metrics, Brand campaign pitches, Influencer Team squads, deliverables, and Razorpay payouts.";
            case "USER" -> "Active Dashboard: Users / Audience (/dashboards/users.html). "
                    + "Help with streaming movies & trailers, watching Brand Promotional Videos, booking live event passes, following stars & brands, and managing wishlists.";
            case "ADMIN" -> "Active Dashboard: Admin (/dashboards/admin.html). "
                    + "Help with verifying documents, approving or suspending accounts across all portals, publishing platform announcements, and reviewing enquiries & support tickets.";
            case "CASTING" -> "Active Dashboard: Casting Productions (/dashboard.html / /dashboards/casting.html). "
                    + "Help with Movie Projects, Casting Calls, Talent Applications, Auditions & Screen Tests, Shortlisted Artists, Artist Agreements, and Investor Pitching.";
            default -> "Active Page: Public Portal. Help users explore all role dashboards, plans, and sign-in/registration.";
        };
        StringBuilder sb = new StringBuilder(SYSTEM_PROMPT).append(" ").append(roleGuidance);
        if (pageContext != null && !pageContext.isBlank()) {
            sb.append(" Current page context: ").append(pageContext.trim()).append(".");
        }
        return sb.toString();
    }

    private String extractReplyText(Map<String, Object> responseBody) {
        if (responseBody == null) return "";
        Object candidatesObj = responseBody.get("candidates");
        if (!(candidatesObj instanceof List<?> candidates) || candidates.isEmpty()) return "";
        Object first = candidates.get(0);
        if (!(first instanceof Map<?, ?> candMap)) return "";
        Object contentObj = candMap.get("content");
        if (!(contentObj instanceof Map<?, ?> contentMap)) return "";
        Object partsObj = contentMap.get("parts");
        if (!(partsObj instanceof List<?> parts) || parts.isEmpty()) return "";

        StringBuilder sb = new StringBuilder();
        for (Object part : parts) {
            if (part instanceof Map<?, ?> partMap && partMap.get("text") != null) {
                if (sb.length() > 0) sb.append("\n");
                sb.append(partMap.get("text"));
            }
        }
        return sb.toString().trim();
    }

    private String buildSmartFallbackReply(String userMessage, String pageContext) {
        String lower = userMessage.toLowerCase(Locale.ROOT).trim();
        String role = detectDashboardRole(pageContext);
        if (lower.matches("^(hi|hello|hey|hii|namaste|good morning|good evening|good afternoon)[!., ]*$")) {
            return switch (role) {
                case "ACTOR" -> "Hello! Welcome to your **Professionals Dashboard** assistant. Ask me about uploading photos/reels, applying to casting calls or brand collaborations, connecting with actors, movie contracts, or Plans & Billing.";
                case "BRAND" -> "Hello! Welcome to your **Brand Promotions Dashboard** assistant. Ask me about creating campaigns, Brand Direct Hire, reviewing Applicant Inbox pitches, Razorpay escrow, or Influencer Team squads.";
                case "EVENT_MANAGEMENT" -> "Hello! Welcome to your **Event Management Dashboard** assistant. Ask me about organizing live events, selling Razorpay passes, booking venues/talent, or pitching sponsorships to Brands.";
                case "VENDOR" -> "Hello! Welcome to your **Vendors Management Dashboard** assistant. Ask me about listing venues/gear, managing bookings & quotations, or pitching to Brand & Event shoots.";
                case "SERVICE_VENDOR" -> "Hello! Welcome to your **Service Vendor Dashboard** assistant. Ask me about listing your services, managing bookings & quotations, or tracking payouts.";
                case "INVESTOR" -> "Hello! Welcome to your **Investors Dashboard** assistant. Ask me about funding-open film slates, studio pitches & ROI projections, or active Deal Rooms.";
                case "INFLUENCER" -> "Hello! Welcome to your **Influencer Dashboard** assistant. Ask me about brand campaign pitches, Influencer Team squads, deliverables, or Razorpay payouts.";
                case "USER" -> "Hello! Welcome to your **Users Dashboard** assistant. Ask me about streaming movies & trailers, Brand Promotional Videos, booking event passes, or your wishlist.";
                case "ADMIN" -> "Hello! Welcome to your **Admin Dashboard** assistant. Ask me about verifying documents, approving/suspending accounts, platform announcements, or reviewing enquiries & support tickets.";
                case "CASTING" -> "Hello! Welcome to your **Casting Productions Dashboard** assistant. Ask me about Movie Projects, Talent Applications, Auditions & Screen Tests, Shortlisted Artists, Artist Agreements, or Investor Pitching.";
                default -> "Hello! Welcome to **Entertainment World**. I can help you with:\n"
                        + "• **Services**: Explore all 8 role workspaces (Admin, Professionals, Vendors, Events, Casting, Brands, Users, Investors)\n"
                        + "• **Plans**: Compare Free, Growth & Enterprise INR (₹) subscription plans\n"
                        + "• **Sign Up**: Register or sign in to your workspace\n\n"
                        + "Choose an option below or ask me anything!";
            };
        }
        if (lower.contains("plan") || lower.contains("pric") || lower.contains("subscri") || lower.contains("compare")) {
            if (pageContext != null && pageContext.toLowerCase(Locale.ROOT).contains("actors.html")) {
                return "**Professional Dashboard Subscription Plans:**\n\n"
                        + "• **Basic (Free)** — `₹0/mo`: Standard profile, up to `5 videos`, and `5 applications/mo`.\n"
                        + "• **Premium** — `₹199/mo`: Enhanced analytics, up to `20 videos`, and `25 applications/mo`.\n"
                        + "• **Pro Elite** — `₹399/mo`: Priority verified badge, up to `50 videos`, `unlimited applications`, and unlimited AI Audition Practice.\n\n"
                        + "Open **Plans & Billing** in the sidebar to upgrade via Razorpay or download past **Invoice PDFs**.";
            }
            return "**Subscription Plans on Entertainment World:**\n\n"
                    + "• **Brand Promotions**: Brand Starter (`₹1,999/mo`), Brand Growth (`₹4,999/mo`), Agency / Enterprise (`₹9,999/mo`) — 2 months free on annual billing.\n"
                    + "• **Professionals (Actors / Models / Creators)**: Basic (`Free`), Premium (`₹199/mo`), and Pro Elite (`₹399/mo`) with up to 50 videos and unlimited audition & brand campaign pitches.\n"
                    + "• **Vendors / Event Management / Casting / Investors / Users**: Tailored Free, Growth, and Enterprise/VIP plans in INR (`₹`) under the **Plans** section on the homepage.";
        }
        if (lower.contains("razorpay") || lower.contains("escrow") || lower.contains("payout") || lower.contains("pay")) {
            return "**Razorpay Escrow & Payout Flow:**\n"
                    + "1. Brands & Event Organizers fund bookings/campaigns securely via **Razorpay Checkout** (UPI, Cards, NetBanking, Wallets).\n"
                    + "2. Funds are held safely in **Escrow** while deliverables or events are completed.\n"
                    + "3. Once the Brand approves a deliverable, payouts (net of platform fee & applicable GST/TDS) are released to the Professional or Vendor payout queue with an automatic GST invoice.";
        }
        if (lower.contains("pitch") || lower.contains("portfolio") || lower.contains("apply")) {
            return "**How to Pitch Your Portfolio to Brands & Studios:**\n"
                    + "1. Sign in to the **Professionals**, **Vendors Management**, or **Event Management** dashboard.\n"
                    + "2. Complete your profile & upload showreels/portfolio photos.\n"
                    + "3. Open **Brand Campaigns** (or **Casting Calls**) and click **Apply / Pitch** — your quote and portfolio go directly into the Brand's **Applicant Inbox**.";
        }
        if (lower.contains("post") || lower.contains("casting") || lower.contains("campaign")) {
            return "**How to Post a Casting Call or Brand Campaign:**\n"
                    + "• **For Brands**: Sign in at `/brands-login.html`, open **Campaign Post** or **Brand Direct Hire → + New Multi-Slot Campaign**, set roles, budget, deliverables & dates, and publish.\n"
                    + "• **For Casting Studios**: Sign in at `/login.html`, create a project or casting call, and shortlist applicants or invite talent directly.";
        }
        if (lower.contains("admin") || lower.contains("contact") || lower.contains("enquir") || lower.contains("support")) {
            return "**Contacting Admin & Support:**\n"
                    + "Use the **Contact Us** form on the homepage (`index.html`) to send enquiries directly to the **Admin Dashboard → Enquiries & Support**, or sign in at `/admin-login.html` to review verifications, announcements, and enquiries.";
        }
        return "**Entertainment World Guide:**\n"
                + "You can explore all 8 role workspaces from **Services ▾** (`Admin`, `Professionals`, `Vendors Management`, `Event Management`, `Casting Productions`, `Brand Promotions`, `Users`, and `Investors`).\n\n"
                + "Ask me about **subscription plans**, **posting campaigns/casting calls**, **pitching portfolios**, **Razorpay escrow**, or **team group chats**! *(Tip: Add a free `GEMINI_API_KEY` from Google AI Studio in `.env.local` for full open-ended Gemini AI answers.)*";
    }
}
