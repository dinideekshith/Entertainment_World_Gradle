package com.example.demo.service;

import com.example.demo.model.AuditLog;
import com.example.demo.model.UserAccount;
import com.example.demo.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public AuditLog record(
            UserAccount actor,
            String actionType,
            String moduleName,
            Long relatedRecordId,
            String previousStatus,
            String newStatus,
            String description
    ) {
        AuditLog log = new AuditLog();
        log.setUserId(actor != null ? actor.getId() : null);
        log.setUserRole(actor != null && actor.getRole() != null ? actor.getRole().name() : "SYSTEM");
        log.setActionType(actionType);
        log.setModuleName(moduleName);
        log.setRelatedRecordId(relatedRecordId);
        log.setPreviousStatus(previousStatus);
        log.setNewStatus(newStatus);
        log.setActionDescription(description != null && description.length() > 580 ? description.substring(0, 580) : description);
        log.setCreatedAt(LocalDateTime.now());
        return auditLogRepository.save(log);
    }

    public List<Map<String, Object>> listLogs(String moduleName, Long userId) {
        List<AuditLog> logs;
        if (moduleName != null && !moduleName.isBlank()) {
            logs = auditLogRepository.findByModuleNameOrderByCreatedAtDesc(moduleName.trim().toUpperCase());
        } else if (userId != null) {
            logs = auditLogRepository.findByUserIdOrderByCreatedAtDesc(userId);
        } else {
            logs = auditLogRepository.findTop200ByOrderByCreatedAtDesc();
        }
        return logs.stream().map(this::toMap).toList();
    }

    private Map<String, Object> toMap(AuditLog l) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", l.getId());
        m.put("userId", l.getUserId());
        m.put("userRole", l.getUserRole());
        m.put("actionType", l.getActionType());
        m.put("moduleName", l.getModuleName());
        m.put("relatedRecordId", l.getRelatedRecordId());
        m.put("previousStatus", l.getPreviousStatus());
        m.put("newStatus", l.getNewStatus());
        m.put("actionDescription", l.getActionDescription());
        m.put("timestamp", l.getCreatedAt() == null ? "" : l.getCreatedAt().toString());
        return m;
    }
}
