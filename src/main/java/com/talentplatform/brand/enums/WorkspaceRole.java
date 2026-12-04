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
        if ("OWNER".equals(normalized) || "SUPER_ADMIN".equals(normalized)) {
            return ADMIN;
        }
        if ("MEMBER".equals(normalized)) {
            return EDITOR;
        }
        return WorkspaceRole.valueOf(normalized);
    }
}
