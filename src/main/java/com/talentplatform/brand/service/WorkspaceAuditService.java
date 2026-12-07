package com.talentplatform.brand.service;

import com.example.demo.model.UserAccount;
import com.talentplatform.brand.enums.WorkspaceRole;
import com.talentplatform.brand.model.WorkspaceAuditLog;
import com.talentplatform.brand.repository.WorkspaceAuditLogRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class WorkspaceAuditService {

    private final WorkspaceAuditLogRepository auditLogs;

    public WorkspaceAuditService(WorkspaceAuditLogRepository auditLogs) {
        this.auditLogs = auditLogs;
    }

    public WorkspaceAuditLog record(Long brandId,
                                    UserAccount actor,
                                    WorkspaceRole role,
                                    String action,
                                    String entityType,
                                    Long entityId,
                                    String details) {
        WorkspaceAuditLog log = new WorkspaceAuditLog();
        log.setBrandId(brandId);
        log.setActorUserId(actor != null ? actor.getId() : null);
        log.setActorEmail(actor != null ? actor.getEmail() : "system");
        log.setActorRole(role != null ? role.name() : "SYSTEM");
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setDetails(details != null && details.length() > 980 ? details.substring(0, 980) : details);
        log.setCreatedAt(LocalDateTime.now());
        return auditLogs.save(log);
    }

    public List<WorkspaceAuditLog> recentForBrand(Long brandId) {
        return auditLogs.findTop100ByBrandIdOrderByCreatedAtDescIdDesc(brandId);
    }

    public List<WorkspaceAuditLog> searchForBrand(
            Long brandId,
            String q,
            String action,
            String actorEmail,
            LocalDate fromDate,
            LocalDate toDate
    ) {
        String qNorm = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        String actionNorm = action == null ? "" : action.trim().toUpperCase(Locale.ROOT);
        String actorNorm = actorEmail == null ? "" : actorEmail.trim().toLowerCase(Locale.ROOT);

        return auditLogs.findByBrandIdOrderByCreatedAtDescIdDesc(brandId).stream()
                .filter(l -> qNorm.isEmpty()
                        || (l.getAction() != null && l.getAction().toLowerCase(Locale.ROOT).contains(qNorm))
                        || (l.getActorEmail() != null && l.getActorEmail().toLowerCase(Locale.ROOT).contains(qNorm))
                        || (l.getDetails() != null && l.getDetails().toLowerCase(Locale.ROOT).contains(qNorm))
                        || (l.getEntityType() != null && l.getEntityType().toLowerCase(Locale.ROOT).contains(qNorm)))
                .filter(l -> actionNorm.isEmpty() || "ALL".equals(actionNorm)
                        || (l.getAction() != null && actionNorm.equals(l.getAction().toUpperCase(Locale.ROOT))))
                .filter(l -> actorNorm.isEmpty() || "ALL".equalsIgnoreCase(actorNorm)
                        || (l.getActorEmail() != null && l.getActorEmail().toLowerCase(Locale.ROOT).contains(actorNorm)))
                .filter(l -> fromDate == null || (l.getCreatedAt() != null && !l.getCreatedAt().toLocalDate().isBefore(fromDate)))
                .filter(l -> toDate == null || (l.getCreatedAt() != null && !l.getCreatedAt().toLocalDate().isAfter(toDate)))
                .limit(300)
                .toList();
    }

    public String toCsv(List<WorkspaceAuditLog> logs) {
        StringBuilder sb = new StringBuilder();
        sb.append("Timestamp,Action,ActorEmail,ActorRole,EntityType,EntityId,Details\n");
        for (WorkspaceAuditLog l : logs) {
            sb.append(csvCell(l.getCreatedAt() != null ? l.getCreatedAt().toString() : "")).append(',')
              .append(csvCell(l.getAction())).append(',')
              .append(csvCell(l.getActorEmail())).append(',')
              .append(csvCell(l.getActorRole())).append(',')
              .append(csvCell(l.getEntityType())).append(',')
              .append(csvCell(l.getEntityId() != null ? String.valueOf(l.getEntityId()) : "")).append(',')
              .append(csvCell(l.getDetails())).append('\n');
        }
        return sb.toString();
    }

    private static String csvCell(String val) {
        String s = val == null ? "" : val;
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }
}
