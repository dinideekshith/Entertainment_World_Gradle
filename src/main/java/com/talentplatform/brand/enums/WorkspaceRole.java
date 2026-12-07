package com.talentplatform.brand.enums;

public enum WorkspaceRole {
    ADMIN,
    EDITOR,
    APPROVER,
    VIEWER,
    CAMPAIGN_MANAGER,
    FINANCE_MANAGER,
    TALENT_SCOUT,
    CONTENT_REVIEWER;

    public static WorkspaceRole fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            return VIEWER;
        }
        String normalized = raw.trim().toUpperCase();
        if ("OWNER".equals(normalized) || "OWNER_ADMIN".equals(normalized) || "SUPER_ADMIN".equals(normalized)) {
            return ADMIN;
        }
        if ("LEGAL_APPROVER".equals(normalized) || "LEGAL_CONTRACT_APPROVER".equals(normalized)) {
            return APPROVER;
        }
        if ("FINANCE_GST_MANAGER".equals(normalized)) {
            return FINANCE_MANAGER;
        }
        if ("CLIENT_VIEWER".equals(normalized) || "READ_ONLY_VIEWER".equals(normalized)) {
            return VIEWER;
        }
        if ("MEMBER".equals(normalized)) {
            return EDITOR;
        }
        return WorkspaceRole.valueOf(normalized);
    }
}
