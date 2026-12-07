package com.talentplatform.brand.service;

import com.example.demo.model.UserAccount;
import com.talentplatform.brand.enums.CampaignWorkflowStatus;
import com.talentplatform.brand.enums.WorkspaceRole;
import com.talentplatform.brand.model.Campaign;
import com.talentplatform.brand.repository.CampaignRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

/**
 * Enforces the 6-state Campaign Workflow state machine:
 * DRAFT -> IN_REVIEW -> CHANGES_REQUESTED -> IN_REVIEW -> APPROVED -> LIVE -> COMPLETED_PAID
 */
@Service
public class CampaignWorkflowService {

    private final CampaignRepository campaigns;
    private final WorkspaceAuditService auditService;

    public CampaignWorkflowService(CampaignRepository campaigns, WorkspaceAuditService auditService) {
        this.campaigns = campaigns;
        this.auditService = auditService;
    }

    public Campaign requireCampaignInWorkspace(Long brandId, Long campaignId) {
        Campaign campaign = campaigns.findById(campaignId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Campaign not found."));
        if (!brandId.equals(campaign.getBrandId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Campaign does not belong to this workspace.");
        }
        return campaign;
    }

    public Campaign submitForReview(Long brandId, Long campaignId, UserAccount actor, WorkspaceRole role) {
        if (role != WorkspaceRole.EDITOR && role != WorkspaceRole.CAMPAIGN_MANAGER && role != WorkspaceRole.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only Editors, Campaign Managers, or Admins can submit a campaign for review.");
        }
        Campaign campaign = requireCampaignInWorkspace(brandId, campaignId);
        if (campaign.isDisputeFrozen()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Payout release is frozen until the active dispute is resolved.");
        }
        CampaignWorkflowStatus current = CampaignWorkflowStatus.fromString(campaign.getStatus());
        if (current != CampaignWorkflowStatus.DRAFT && current != CampaignWorkflowStatus.CHANGES_REQUESTED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only Draft or Changes Requested campaigns can be submitted for review.");
        }
        campaign.setStatus(CampaignWorkflowStatus.IN_REVIEW.name());
        Campaign saved = campaigns.save(campaign);
        auditService.record(brandId, actor, role, "SUBMITTED_FOR_REVIEW", "CAMPAIGN", saved.getId(),
                "Submitted campaign '" + saved.getTitle() + "' for Approver review.");
        return saved;
    }

    public Campaign requestChanges(Long brandId, Long campaignId, String notes, UserAccount actor, WorkspaceRole role) {
        if (role != WorkspaceRole.APPROVER && role != WorkspaceRole.CONTENT_REVIEWER && role != WorkspaceRole.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only Approvers, Content Reviewers, or Admins can request campaign changes.");
        }
        Campaign campaign = requireCampaignInWorkspace(brandId, campaignId);
        if (campaign.isDisputeFrozen()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Payout release is frozen until the active dispute is resolved.");
        }
        CampaignWorkflowStatus current = CampaignWorkflowStatus.fromString(campaign.getStatus());
        if (current != CampaignWorkflowStatus.IN_REVIEW) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Changes can only be requested on campaigns currently In Review.");
        }
        campaign.setStatus(CampaignWorkflowStatus.CHANGES_REQUESTED.name());
        campaign.setReviewNotes(notes != null ? notes.trim() : "Edits requested by Approver.");
        campaign.setLastReviewedByUserId(actor.getId());
        Campaign saved = campaigns.save(campaign);
        auditService.record(brandId, actor, role, "CHANGES_REQUESTED", "CAMPAIGN", saved.getId(),
                "Requested changes on '" + saved.getTitle() + "': " + campaign.getReviewNotes());
        return saved;
    }

    public Campaign approve(Long brandId, Long campaignId, String notes, UserAccount actor, WorkspaceRole role) {
        if (role != WorkspaceRole.APPROVER && role != WorkspaceRole.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only Approvers or Admins can approve campaigns.");
        }
        Campaign campaign = requireCampaignInWorkspace(brandId, campaignId);
        if (campaign.isDisputeFrozen()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Payout release is frozen until the active dispute is resolved.");
        }
        CampaignWorkflowStatus current = CampaignWorkflowStatus.fromString(campaign.getStatus());
        if (current != CampaignWorkflowStatus.IN_REVIEW) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only campaigns currently In Review can be approved.");
        }
        campaign.setStatus(CampaignWorkflowStatus.APPROVED.name());
        if (notes != null && !notes.isBlank()) {
            campaign.setReviewNotes(notes.trim());
        }
        campaign.setLastReviewedByUserId(actor.getId());
        campaign.setApprovedByUserId(actor.getId());
        campaign.setApprovedAt(LocalDateTime.now());
        Campaign saved = campaigns.save(campaign);
        auditService.record(brandId, actor, role, "CAMPAIGN_APPROVED", "CAMPAIGN", saved.getId(),
                "Approved campaign '" + saved.getTitle() + "' for Final Publish.");
        return saved;
    }

    public Campaign publishLive(Long brandId, Long campaignId, UserAccount actor, WorkspaceRole role) {
        if (role != WorkspaceRole.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only Admins can publish a campaign live.");
        }
        Campaign campaign = requireCampaignInWorkspace(brandId, campaignId);
        if (campaign.isDisputeFrozen()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Payout release is frozen until the active dispute is resolved.");
        }
        CampaignWorkflowStatus current = CampaignWorkflowStatus.fromString(campaign.getStatus());
        if (current != CampaignWorkflowStatus.APPROVED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Campaign must be Approved by an Approver before Final Publish.");
        }
        campaign.setStatus(CampaignWorkflowStatus.LIVE.name());
        campaign.setPublishedByUserId(actor.getId());
        campaign.setPublishedAt(LocalDateTime.now());
        Campaign saved = campaigns.save(campaign);
        auditService.record(brandId, actor, role, "CAMPAIGN_PUBLISHED", "CAMPAIGN", saved.getId(),
                "Published campaign '" + saved.getTitle() + "' LIVE.");
        return saved;
    }

    public Campaign markCompletedPaid(Long brandId, Long campaignId, UserAccount actor, WorkspaceRole role) {
        if (role != WorkspaceRole.ADMIN && role != WorkspaceRole.FINANCE_MANAGER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only Admins or Finance Managers can mark a campaign Completed / Paid.");
        }
        Campaign campaign = requireCampaignInWorkspace(brandId, campaignId);
        if (campaign.isDisputeFrozen()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Payout release is frozen until the active dispute is resolved.");
        }
        CampaignWorkflowStatus current = CampaignWorkflowStatus.fromString(campaign.getStatus());
        if (current != CampaignWorkflowStatus.LIVE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only Live campaigns can transition to Completed / Paid.");
        }
        campaign.setStatus(CampaignWorkflowStatus.COMPLETED_PAID.name());
        campaign.setPaidAt(LocalDateTime.now());
        Campaign saved = campaigns.save(campaign);
        auditService.record(brandId, actor, role, "PAYOUT_RELEASED", "CAMPAIGN", saved.getId(),
                "Released payouts and marked campaign '" + saved.getTitle() + "' COMPLETED_PAID.");
        return saved;
    }
}
