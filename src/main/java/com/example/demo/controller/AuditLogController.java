package com.example.demo.controller;

import com.example.demo.model.UserRole;
import com.example.demo.service.AuditLogService;
import com.example.demo.service.SessionAuthService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/audit-logs")
public class AuditLogController {

    private final AuditLogService auditLogService;
    private final SessionAuthService sessionAuthService;

    public AuditLogController(AuditLogService auditLogService, SessionAuthService sessionAuthService) {
        this.auditLogService = auditLogService;
        this.sessionAuthService = sessionAuthService;
    }

    @GetMapping
    public List<Map<String, Object>> listAuditLogs(
            @RequestParam(required = false) String moduleName,
            @RequestParam(required = false) Long userId,
            HttpServletRequest request
    ) {
        sessionAuthService.requireUser(request, UserRole.ADMIN);
        return auditLogService.listLogs(moduleName, userId);
    }
}
