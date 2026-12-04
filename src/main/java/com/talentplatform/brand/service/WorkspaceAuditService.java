package com.talentplatform.brand.service;

import com.example.demo.model.UserAccount;
import com.talentplatform.brand.enums.WorkspaceRole;
import com.talentplatform.brand.model.WorkspaceAuditLog;
import com.talentplatform.brand.repository.WorkspaceAuditLogRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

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
}
