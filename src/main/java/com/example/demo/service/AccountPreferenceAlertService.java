package com.example.demo.service;

import com.example.demo.model.UserAccount;
import com.example.demo.model.UserRole;
import com.example.demo.model.VendorNotification;
import com.example.demo.repository.UserAccountRepository;
import com.example.demo.repository.VendorNotificationRepository;
import in.sp.main.entity.ArtistProfile;
import in.sp.main.entity.AuditionSchedule;
import in.sp.main.entity.CastingProject;
import in.sp.main.repository.ArtistProfileRepository;
import in.sp.main.repository.AuditionScheduleRepository;
import in.sp.main.repository.CastingProjectRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationContext;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AccountPreferenceAlertService {

    private static final Logger log = LoggerFactory.getLogger(AccountPreferenceAlertService.class);

    private final UserAccountRepository userAccountRepository;
    private final CastingProjectRepository castingProjectRepository;
    private final AuditionScheduleRepository auditionScheduleRepository;
    private final ArtistProfileRepository artistProfileRepository;
    private final VendorNotificationRepository notificationRepository;
    private final ApplicationContext applicationContext;

    @Value("${app.mail.enabled:false}")
    private boolean mailEnabled;

    public AccountPreferenceAlertService(
            UserAccountRepository userAccountRepository,
            CastingProjectRepository castingProjectRepository,
            AuditionScheduleRepository auditionScheduleRepository,
            ArtistProfileRepository artistProfileRepository,
            VendorNotificationRepository notificationRepository,
            ApplicationContext applicationContext
    ) {
        this.userAccountRepository = userAccountRepository;
        this.castingProjectRepository = castingProjectRepository;
        this.auditionScheduleRepository = auditionScheduleRepository;
        this.artistProfileRepository = artistProfileRepository;
        this.notificationRepository = notificationRepository;
        this.applicationContext = applicationContext;
    }

    @Scheduled(cron = "0 0 9 * * *")
    public void sendDailyOpportunityDigests() {
        List<UserAccount> pros = userAccountRepository.findByRoleInOrderByIdDesc(List.of(UserRole.ACTOR, UserRole.INFLUENCER));
        for (UserAccount u : pros) {
            if (!u.isSuspended() && u.isEmailAlerts()) {
                try {
                    sendOpportunityDigestForUser(u, false);
                } catch (Exception ex) {
                    log.warn("Digest skipped for {}: {}", u.getEmail(), ex.getMessage());
                }
            }
        }
    }

    @Scheduled(cron = "0 0 * * * *")
    public void sendUpcomingAuditionReminders() {
        List<UserAccount> pros = userAccountRepository.findByRoleInOrderByIdDesc(List.of(UserRole.ACTOR, UserRole.INFLUENCER));
        for (UserAccount u : pros) {
            if (!u.isSuspended() && u.isAuditionReminders()) {
                try {
                    checkAuditionRemindersForUser(u);
                } catch (Exception ex) {
                    log.warn("Audition reminder skipped for {}: {}", u.getEmail(), ex.getMessage());
                }
            }
        }
    }

    public Map<String, Object> sendOpportunityDigestForUser(UserAccount user, boolean manualTrigger) {
        if (user == null || !user.isEmailAlerts()) {
            return Map.of("sent", false, "matchingCount", 0, "message", "Email Opportunity Alerts are turned off.");
        }
        LocalDate today = LocalDate.now();
        List<CastingProject> activeProjects = castingProjectRepository.findAll().stream()
                .filter(p -> "ACTIVE".equalsIgnoreCase(p.getStatus()))
                .filter(p -> p.getExpiryDate() == null || !p.getExpiryDate().isBefore(today))
                .sorted(Comparator.comparing(CastingProject::getPostedDate, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        String myCat = safeLower(user.getProfessionalCategory());
        String myCity = safeLower(user.getCity());

        List<CastingProject> matched = activeProjects.stream()
                .filter(p -> {
                    boolean catOk = myCat.isEmpty() || safeLower(p.getTargetCategory()).contains(myCat)
                            || safeLower(p.getProjectType()).contains(myCat)
                            || safeLower(p.getTags()).contains(myCat);
                    boolean cityOk = myCity.isEmpty() || safeLower(p.getLocation()).contains(myCity)
                            || safeLower(p.getLocation()).contains("india")
                            || safeLower(p.getLocation()).contains("pan");
                    return catOk || cityOk;
                })
                .limit(5)
                .toList();

        if (matched.isEmpty()) {
            matched = activeProjects.stream().limit(5).toList();
        }

        if (matched.isEmpty()) {
            return Map.of("sent", false, "matchingCount", 0, "message", "Email Opportunity Alerts enabled. No open casting calls right now.");
        }

        String summary = matched.stream()
                .limit(3)
                .map(p -> p.getProjectTitle() + " (" + (p.getCastingCompanyName() != null ? p.getCastingCompanyName() : "Casting Studio") + ")")
                .collect(Collectors.joining(", "));
        String title = "Opportunity Alert Digest: " + matched.size() + " matching casting call" + (matched.size() == 1 ? "" : "s");
        String body = "Matching calls for you: " + summary + (matched.size() > 3 ? " and more in Opportunities." : ".");

        if (manualTrigger || !hasRecentNotification(user, "OPPORTUNITY_DIGEST", today)) {
            notificationRepository.save(new VendorNotification(user, truncate(title, 145), truncate(body, 490), "OPPORTUNITY_DIGEST", null));
        }

        boolean emailSent = sendOptionalEmail(user.getEmail(), title, body);
        return Map.of(
                "sent", true,
                "matchingCount", matched.size(),
                "emailDispatched", emailSent,
                "message", title + (emailSent ? " (Email + notification sent)" : " (In-app digest notification created)")
        );
    }

    public Map<String, Object> checkAuditionRemindersForUser(UserAccount user) {
        if (user == null || !user.isAuditionReminders()) {
            return Map.of("checked", false, "upcomingCount", 0, "remindersSent", 0, "message", "Audition Reminders are turned off.");
        }
        Optional<ArtistProfile> artistOpt = user.getEmail() == null ? Optional.empty()
                : artistProfileRepository.findByEmailIgnoreCase(user.getEmail());
        if (artistOpt.isEmpty()) {
            return Map.of("checked", true, "upcomingCount", 0, "remindersSent", 0, "message", "Audition Reminders enabled. No scheduled auditions in the next 24h.");
        }

        LocalDate today = LocalDate.now();
        LocalDate tomorrow = today.plusDays(1);
        List<AuditionSchedule> upcoming = auditionScheduleRepository.findByArtistIdOrderByAuditionDateAscIdDesc(artistOpt.get().getId())
                .stream()
                .filter(a -> a.getAuditionDate() != null && !a.getAuditionDate().isBefore(today) && !a.getAuditionDate().isAfter(tomorrow))
                .filter(a -> {
                    String st = a.getStatus() == null ? "SCHEDULED" : a.getStatus().toUpperCase(Locale.ROOT);
                    return !"CANCELLED".equals(st) && !"COMPLETED".equals(st);
                })
                .toList();

        Set<Long> alreadyReminded = notificationRepository.findByRecipientOrderByCreatedAtDesc(user).stream()
                .filter(n -> "AUDITION_REMINDER".equalsIgnoreCase(n.getType()) && n.getReferenceId() != null)
                .map(VendorNotification::getReferenceId)
                .collect(Collectors.toSet());

        int sentCount = 0;
        for (AuditionSchedule a : upcoming) {
            if (alreadyReminded.contains(a.getId())) continue;
            String title = "Audition Reminder (24h): " + (a.getRoleName() != null ? a.getRoleName() : "Scheduled Audition");
            String msg = "Scheduled for " + a.getAuditionDate()
                    + (a.getAuditionTime() != null && !a.getAuditionTime().isBlank() ? " at " + a.getAuditionTime() : "")
                    + (a.getLocationOrLink() != null && !a.getLocationOrLink().isBlank() ? " (" + a.getLocationOrLink() + ")" : "");
            notificationRepository.save(new VendorNotification(user, truncate(title, 145), truncate(msg, 490), "AUDITION_REMINDER", a.getId()));
            sendOptionalEmail(user.getEmail(), title, msg);
            sentCount++;
        }

        return Map.of(
                "checked", true,
                "upcomingCount", upcoming.size(),
                "remindersSent", sentCount,
                "message", upcoming.isEmpty()
                        ? "Audition Reminders enabled. No auditions scheduled in the next 24 hours."
                        : "Audition Reminders active: " + upcoming.size() + " upcoming audition(s) within 24 hours."
        );
    }

    private boolean hasRecentNotification(UserAccount user, String type, LocalDate date) {
        return notificationRepository.findByRecipientOrderByCreatedAtDesc(user).stream()
                .anyMatch(n -> type.equalsIgnoreCase(n.getType()) && n.getCreatedAt() != null && n.getCreatedAt().toLocalDate().equals(date));
    }

    private boolean sendOptionalEmail(String recipientEmail, String subject, String body) {
        if (!mailEnabled || recipientEmail == null || recipientEmail.isBlank()) return false;
        java.util.concurrent.CompletableFuture.runAsync(() -> {
            try {
                Class<?> senderClass = Class.forName("org.springframework.mail.javamail.JavaMailSender");
                Object mailSender = applicationContext.getBeanProvider(senderClass).getIfAvailable();
                if (mailSender == null) return;
                Class<?> msgClass = Class.forName("org.springframework.mail.SimpleMailMessage");
                Object msg = msgClass.getDeclaredConstructor().newInstance();
                msgClass.getMethod("setTo", String.class).invoke(msg, recipientEmail);
                msgClass.getMethod("setSubject", String.class).invoke(msg, "Entertainment World - " + subject);
                msgClass.getMethod("setText", String.class).invoke(msg, body);
                senderClass.getMethod("send", msgClass).invoke(mailSender, msg);
            } catch (Exception ex) {
                log.warn("Optional email dispatch skipped for {}: {}", recipientEmail, ex.getMessage());
            }
        });
        return true;
    }

    private String safeLower(String val) {
        return val == null ? "" : val.trim().toLowerCase(Locale.ROOT);
    }

    private String truncate(String val, int max) {
        if (val == null) return "";
        return val.length() <= max ? val : val.substring(0, max);
    }
}
