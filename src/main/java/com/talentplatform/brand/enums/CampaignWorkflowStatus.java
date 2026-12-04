package com.talentplatform.brand.enums;

public enum CampaignWorkflowStatus {
    DRAFT,
    IN_REVIEW,
    CHANGES_REQUESTED,
    APPROVED,
    LIVE,
    COMPLETED_PAID;

    public static CampaignWorkflowStatus fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            return DRAFT;
        }
        String normalized = raw.trim().toUpperCase();
        return switch (normalized) {
            case "ACCEPTING_APPLICATIONS", "ACTIVE", "IN_PROGRESS", "READY_FOR_ESCROW" -> LIVE;
            case "COMPLETED" -> COMPLETED_PAID;
            default -> CampaignWorkflowStatus.valueOf(normalized);
        };
    }
}
