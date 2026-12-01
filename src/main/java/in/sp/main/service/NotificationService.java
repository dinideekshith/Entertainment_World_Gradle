package in.sp.main.service;

import in.sp.main.entity.CompanyNotification;
import in.sp.main.repository.CompanyNotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;

/**
 * Persists in-app notifications and optionally sends SMTP mail when configured.
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final CompanyNotificationRepository notificationRepo;
    private final ApplicationContext applicationContext;

    @Value("${app.mail.enabled:false}")
    private boolean mailEnabled;

    public NotificationService(CompanyNotificationRepository notificationRepo,
                               ApplicationContext applicationContext) {
        this.notificationRepo = notificationRepo;
        this.applicationContext = applicationContext;
    }

    public void notifyCompany(Long companyId, String recipientEmail, String title, String message) {
        CompanyNotification n = new CompanyNotification();
        n.setCompanyId(companyId);
        n.setTitle(title);
        n.setMessage(message);
        n.setReadFlag(false);
        notificationRepo.save(n);

        if (mailEnabled && recipientEmail != null && !recipientEmail.isBlank()) {
            try {
                Class<?> senderClass = Class.forName("org.springframework.mail.javamail.JavaMailSender");
                Object mailSender = applicationContext.getBeanProvider(senderClass).getIfAvailable();
                if (mailSender != null) {
                    Class<?> msgClass = Class.forName("org.springframework.mail.SimpleMailMessage");
                    Object msg = msgClass.getDeclaredConstructor().newInstance();
                    msgClass.getMethod("setTo", String.class).invoke(msg, recipientEmail);
                    msgClass.getMethod("setSubject", String.class).invoke(msg, "Entertainment World - " + title);
                    msgClass.getMethod("setText", String.class).invoke(msg, message);
                    senderClass.getMethod("send", msgClass).invoke(mailSender, msg);
                }
            } catch (Exception ex) {
                log.warn("Optional email dispatch skipped for {}: {}", recipientEmail, ex.getMessage());
            }
        }
    }
}
