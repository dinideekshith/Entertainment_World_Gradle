package com.example.demo.service;

import com.example.demo.model.UserAccount;
import com.example.demo.model.UserAudienceBooking;
import com.example.demo.model.VendorNotification;
import com.example.demo.repository.VendorNotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

/**
 * Dispatches SMS and WhatsApp alerts for login and booking/enquiry events.
 * Supports free MOCK logging mode, Meta WhatsApp Cloud API (free dev tier),
 * Twilio SMS/WhatsApp Sandbox, and Fast2SMS.
 */
@Service
public class SmsWhatsAppNotificationService {

    private static final Logger log = LoggerFactory.getLogger(SmsWhatsAppNotificationService.class);
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

    private final VendorNotificationRepository notificationRepository;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @Value("${app.sms.enabled:true}")
    private boolean smsEnabled;

    @Value("${app.sms.provider:MOCK}")
    private String smsProvider;

    @Value("${app.whatsapp.enabled:true}")
    private boolean whatsappEnabled;

    @Value("${app.whatsapp.provider:MOCK}")
    private String whatsappProvider;

    @Value("${app.twilio.account-sid:}")
    private String twilioAccountSid;

    @Value("${app.twilio.auth-token:}")
    private String twilioAuthToken;

    @Value("${app.twilio.sms-from:}")
    private String twilioSmsFrom;

    @Value("${app.twilio.whatsapp-from:whatsapp:+14155238886}")
    private String twilioWhatsappFrom;

    @Value("${app.fast2sms.api-key:}")
    private String fast2smsApiKey;

    @Value("${app.whatsapp.meta.phone-number-id:}")
    private String metaPhoneNumberId;

    @Value("${app.whatsapp.meta.access-token:}")
    private String metaAccessToken;

    @Value("${app.infobip.base-url:}")
    private String infobipBaseUrl;

    @Value("${app.infobip.api-key:}")
    private String infobipApiKey;

    @Value("${app.infobip.sms-from:ServiceSMS}")
    private String infobipSmsFrom;

    @Value("${app.infobip.whatsapp-from:447860099299}")
    private String infobipWhatsappFrom;

    public SmsWhatsAppNotificationService(VendorNotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    public void sendLoginAlert(UserAccount user) {
        if (user == null) {
            return;
        }
        String roleName = user.getRole() != null ? user.getRole().getDisplayName() : "Account";
        String when = LocalDateTime.now().format(TIME_FMT);
        String msg = String.format(
                "Entertainment World Security Alert: New login to your %s account (%s) on %s.",
                roleName, user.getEmail(), when
        );
        saveInAppNotification(user, "Login Alert", msg, "LOGIN_ALERT", user.getId());
        dispatchAsync(user.getPhone(), msg);
    }

    public void sendBookingAlert(UserAccount user, UserAudienceBooking booking) {
        if (user == null || booking == null) {
            return;
        }
        boolean isEnquiry = "MANAGER_ENQUIRY".equalsIgnoreCase(booking.getBookingType());
        String msg = isEnquiry
                ? String.format(
                        "Entertainment World: Your enquiry (%s) for %s (%s) has been sent.",
                        booking.getBookingCode(), booking.getTitle(), safe(booking.getScheduledSlot()))
                : String.format(
                        "Entertainment World: Booking Confirmed! Pass %s for %s (%s). Code: %s.",
                        safe(booking.getTicketCode()), booking.getTitle(), safe(booking.getScheduledSlot()), booking.getBookingCode());
        dispatchAsync(user.getPhone(), msg);
    }

    public void sendBookingCancellationAlert(UserAccount user, UserAudienceBooking booking) {
        if (user == null || booking == null) {
            return;
        }
        String msg = String.format(
                "Entertainment World: Booking %s (%s) has been cancelled. Refund initiated per organizer terms.",
                booking.getBookingCode(), booking.getTitle()
        );
        saveInAppNotification(user, "Booking Cancelled: " + booking.getBookingCode(), msg, "USER_BOOKING", booking.getId());
        dispatchAsync(user.getPhone(), msg);
    }

    public void sendEnquiryAlertToOrganizer(UserAccount organizer, UserAccount user, UserAudienceBooking booking) {
        if (organizer == null || booking == null) {
            return;
        }
        String senderName = user != null ? user.getFullName() : "A user";
        String msg = String.format(
                "Entertainment World: New event enquiry (%s) from %s for %s on %s.",
                booking.getBookingCode(), senderName, booking.getTitle(), safe(booking.getScheduledSlot())
        );
        saveInAppNotification(organizer, "New Event Enquiry: " + booking.getBookingCode(), msg, "USER_BOOKING", booking.getId());
        dispatchAsync(organizer.getPhone(), msg);
    }

    public void dispatchAsync(String rawPhone, String message) {
        String e164 = normalizePhoneE164(rawPhone);
        if (e164 == null || message == null || message.isBlank()) {
            return;
        }
        CompletableFuture.runAsync(() -> dispatchSync(rawPhone, message));
    }

    public java.util.Map<String, Object> dispatchSync(String rawPhone, String message) {
        java.util.Map<String, Object> res = new java.util.LinkedHashMap<>();
        String e164 = normalizePhoneE164(rawPhone);
        if (e164 == null || message == null || message.isBlank()) {
            res.put("smsOk", false);
            res.put("whatsappOk", false);
            res.put("smsDetail", "Invalid or empty phone number");
            res.put("whatsappDetail", "Invalid or empty phone number");
            return res;
        }
        String smsDetail = smsEnabled ? sendSms(e164, message) : "SMS disabled";
        String waDetail = whatsappEnabled ? sendWhatsApp(e164, message) : "WhatsApp disabled";
        res.put("smsOk", smsDetail.startsWith("OK"));
        res.put("whatsappOk", waDetail.startsWith("OK"));
        res.put("smsDetail", smsDetail);
        res.put("whatsappDetail", waDetail);
        return res;
    }

    public static String buildWhatsAppClickToChatUrl(String rawPhone, String message) {
        String e164 = normalizePhoneE164(rawPhone);
        if (e164 == null) {
            return "";
        }
        String digits = e164.replace("+", "");
        String encoded = URLEncoder.encode(message == null ? "" : message, StandardCharsets.UTF_8);
        return "https://wa.me/" + digits + "?text=" + encoded;
    }

    private String sendSms(String e164Phone, String message) {
        String provider = smsProvider == null ? "MOCK" : smsProvider.trim().toUpperCase(Locale.ROOT);
        try {
            return switch (provider) {
                case "INFOBIP" -> sendViaInfobipSms(e164Phone, message);
                case "TWILIO" -> { sendViaTwilio(e164Phone, twilioSmsFrom, message, "SMS"); yield "OK (Twilio)"; }
                case "FAST2SMS" -> { sendViaFast2Sms(e164Phone, message); yield "OK (Fast2SMS)"; }
                default -> { log.info("[SMS-MOCK] To={} | {}", e164Phone, message); yield "OK (MOCK)"; }
            };
        } catch (Exception ex) {
            log.warn("SMS dispatch failed for {}: {}", e164Phone, ex.getMessage());
            return "ERROR: " + ex.getMessage();
        }
    }

    private String sendWhatsApp(String e164Phone, String message) {
        String provider = whatsappProvider == null ? "MOCK" : whatsappProvider.trim().toUpperCase(Locale.ROOT);
        try {
            return switch (provider) {
                case "INFOBIP" -> sendViaInfobipWhatsApp(e164Phone, message);
                case "META_CLOUD" -> { sendViaMetaWhatsApp(e164Phone, message); yield "OK (Meta)"; }
                case "TWILIO" -> { sendViaTwilio("whatsapp:" + e164Phone, twilioWhatsappFrom, message, "WHATSAPP"); yield "OK (Twilio)"; }
                default -> { log.info("[WHATSAPP-MOCK] To={} | {}", e164Phone, message); yield "OK (MOCK)"; }
            };
        } catch (Exception ex) {
            log.warn("WhatsApp dispatch failed for {}: {}", e164Phone, ex.getMessage());
            return "ERROR: " + ex.getMessage();
        }
    }

    private void sendViaTwilio(String to, String from, String body, String channel) throws Exception {
        if (isBlank(twilioAccountSid) || isBlank(twilioAuthToken) || isBlank(from)) {
            log.info("[{}-MOCK-FALLBACK] Twilio credentials not configured. To={} | {}", channel, to, body);
            return;
        }
        String form = "To=" + encode(to) + "&From=" + encode(from) + "&Body=" + encode(body);
        String basicAuth = Base64.getEncoder().encodeToString(
                (twilioAccountSid + ":" + twilioAuthToken).getBytes(StandardCharsets.UTF_8)
        );
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create("https://api.twilio.com/2010-04-01/Accounts/" + twilioAccountSid + "/Messages.json"))
                .header("Authorization", "Basic " + basicAuth)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .timeout(Duration.ofSeconds(12))
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();
        HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() >= 400) {
            log.warn("Twilio {} error ({}): {}", channel, resp.statusCode(), resp.body());
        } else {
            log.info("Twilio {} sent to {}", channel, to);
        }
    }

    private void sendViaFast2Sms(String e164Phone, String message) throws Exception {
        if (isBlank(fast2smsApiKey)) {
            log.info("[SMS-MOCK-FALLBACK] Fast2SMS key not configured. To={} | {}", e164Phone, message);
            return;
        }
        String digits = e164Phone.startsWith("+91") ? e164Phone.substring(3) : e164Phone.replace("+", "");
        String json = String.format(
                "{\"route\":\"q\",\"message\":\"%s\",\"language\":\"english\",\"flash\":0,\"numbers\":\"%s\"}",
                escapeJson(message), escapeJson(digits)
        );
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create("https://www.fast2sms.com/dev/bulkV2"))
                .header("authorization", fast2smsApiKey)
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(12))
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() >= 400) {
            log.warn("Fast2SMS error ({}): {}", resp.statusCode(), resp.body());
        } else {
            log.info("Fast2SMS sent to {}", digits);
        }
    }

    private void sendViaMetaWhatsApp(String e164Phone, String message) throws Exception {
        if (isBlank(metaPhoneNumberId) || isBlank(metaAccessToken)) {
            log.info("[WHATSAPP-MOCK-FALLBACK] Meta Cloud API credentials not configured. To={} | {}", e164Phone, message);
            return;
        }
        String digits = e164Phone.replace("+", "");
        String json = String.format(
                "{\"messaging_product\":\"whatsapp\",\"to\":\"%s\",\"type\":\"text\",\"text\":{\"body\":\"%s\"}}",
                escapeJson(digits), escapeJson(message)
        );
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create("https://graph.facebook.com/v21.0/" + metaPhoneNumberId + "/messages"))
                .header("Authorization", "Bearer " + metaAccessToken)
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(12))
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() >= 400) {
            log.warn("Meta WhatsApp Cloud API error ({}): {}", resp.statusCode(), resp.body());
        } else {
            log.info("Meta WhatsApp sent to {}", digits);
        }
    }

    private String sendViaInfobipSms(String e164Phone, String message) throws Exception {
        if (isBlank(infobipBaseUrl) || isBlank(infobipApiKey)) {
            log.info("[SMS-MOCK-FALLBACK] Infobip API key not configured. To={} | {}", e164Phone, message);
            return "OK (MOCK-FALLBACK)";
        }
        String base = normalizeInfobipBaseUrl(infobipBaseUrl);
        String digits = e164Phone.replace("+", "");
        String from = isBlank(infobipSmsFrom) ? "ServiceSMS" : infobipSmsFrom.trim();
        String json = String.format(
                "{\"messages\":[{\"destinations\":[{\"to\":\"%s\"}],\"from\":\"%s\",\"text\":\"%s\"}]}",
                escapeJson(digits), escapeJson(from), escapeJson(message)
        );
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(base + "/sms/2/text/advanced"))
                .header("Authorization", "App " + infobipApiKey.trim())
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .timeout(Duration.ofSeconds(12))
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() >= 400) {
            log.warn("Infobip SMS error ({}): {}", resp.statusCode(), resp.body());
            return "HTTP " + resp.statusCode() + ": " + resp.body();
        }
        log.info("Infobip SMS response ({}) for {}: {}", resp.statusCode(), digits, resp.body());
        return "OK (" + resp.statusCode() + ")";
    }

    private String sendViaInfobipWhatsApp(String e164Phone, String message) throws Exception {
        if (isBlank(infobipBaseUrl) || isBlank(infobipApiKey) || isBlank(infobipWhatsappFrom)) {
            log.info("[WHATSAPP-MOCK-FALLBACK] Infobip WhatsApp credentials not configured. To={} | {}", e164Phone, message);
            return "OK (MOCK-FALLBACK)";
        }
        String base = normalizeInfobipBaseUrl(infobipBaseUrl);
        String digits = e164Phone.replace("+", "");
        String fromDigits = infobipWhatsappFrom.trim().replace("+", "");
        String json = String.format(
                "{\"from\":\"%s\",\"to\":\"%s\",\"content\":{\"text\":\"%s\"}}",
                escapeJson(fromDigits), escapeJson(digits), escapeJson(message)
        );
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(base + "/whatsapp/1/message/text"))
                .header("Authorization", "App " + infobipApiKey.trim())
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .timeout(Duration.ofSeconds(12))
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() >= 400) {
            log.warn("Infobip WhatsApp error ({}): {}", resp.statusCode(), resp.body());
            return "HTTP " + resp.statusCode() + ": " + resp.body();
        }
        log.info("Infobip WhatsApp response ({}) for {}: {}", resp.statusCode(), digits, resp.body());
        return "OK (" + resp.statusCode() + ")";
    }

    private static String normalizeInfobipBaseUrl(String raw) {
        String s = raw.trim();
        if (!s.startsWith("http://") && !s.startsWith("https://")) {
            s = "https://" + s;
        }
        return s.endsWith("/") ? s.substring(0, s.length() - 1) : s;
    }

    private void saveInAppNotification(UserAccount user, String title, String msg, String refType, Long refId) {
        try {
            notificationRepository.save(new VendorNotification(user, title, msg, refType, refId));
        } catch (Exception ex) {
            log.debug("Could not persist in-app notification: {}", ex.getMessage());
        }
    }

    public static String normalizePhoneE164(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String cleaned = raw.trim().replaceAll("[\\s\\-()]", "");
        if (cleaned.startsWith("+") && cleaned.length() >= 10) {
            return cleaned;
        }
        String digits = cleaned.replaceAll("\\D", "");
        if (digits.length() == 10) {
            return "+91" + digits;
        }
        if (digits.length() >= 11 && digits.length() <= 15) {
            return "+" + digits;
        }
        return null;
    }

    private static String encode(String v) {
        return URLEncoder.encode(v == null ? "" : v, StandardCharsets.UTF_8);
    }

    private static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "");
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private static String safe(String s) {
        return s == null || s.isBlank() ? "N/A" : s;
    }
}
