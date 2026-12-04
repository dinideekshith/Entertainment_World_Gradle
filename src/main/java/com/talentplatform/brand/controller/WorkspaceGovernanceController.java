package com.talentplatform.brand.controller;

import com.example.demo.model.UserAccount;
import com.example.demo.model.UserRole;
import com.example.demo.model.VerificationStatus;
import com.example.demo.repository.UserAccountRepository;
import com.example.demo.service.EmailOtpService;
import com.example.demo.service.PortalBridgeService;
import com.example.demo.service.SessionAuthService;
import com.talentplatform.brand.enums.WorkspaceRole;
import com.talentplatform.brand.model.BrandProfile;
import com.talentplatform.brand.model.Campaign;
import com.talentplatform.brand.model.TeamMember;
import com.talentplatform.brand.model.WorkspaceAuditLog;
import com.talentplatform.brand.repository.BrandProfileRepository;
import com.talentplatform.brand.repository.TeamMemberRepository;
import com.talentplatform.brand.service.CampaignWorkflowService;
import com.talentplatform.brand.service.SubscriptionGuardService;
import com.talentplatform.brand.service.WorkspaceAccessService;
import com.talentplatform.brand.service.WorkspaceAuditService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/v1/brand")
public class WorkspaceGovernanceController {

    private final WorkspaceAccessService accessService;
    private final WorkspaceAuditService auditService;
    private final CampaignWorkflowService workflowService;
    private final SubscriptionGuardService guard;
    private final TeamMemberRepository members;
    private final BrandProfileRepository brands;
    private final UserAccountRepository userAccounts;
    private final SessionAuthService sessionAuthService;
    private final PortalBridgeService portalBridgeService;
    private final EmailOtpService emailOtpService;

    public WorkspaceGovernanceController(WorkspaceAccessService accessService,
                                       WorkspaceAuditService auditService,
                                       CampaignWorkflowService workflowService,
                                       SubscriptionGuardService guard,
                                       TeamMemberRepository members,
                                       BrandProfileRepository brands,
                                       UserAccountRepository userAccounts,
                                       SessionAuthService sessionAuthService,
                                       PortalBridgeService portalBridgeService,
                                       EmailOtpService emailOtpService) {
        this.accessService = accessService;
        this.auditService = auditService;
        this.workflowService = workflowService;
        this.guard = guard;
        this.members = members;
        this.brands = brands;
        this.userAccounts = userAccounts;
        this.sessionAuthService = sessionAuthService;
        this.portalBridgeService = portalBridgeService;
        this.emailOtpService = emailOtpService;
    }

    @PostMapping("/{brandId}/team-invites")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> inviteMember(@PathVariable("brandId") Long brandId,
                                            @RequestBody Map<String, String> body,
                                            HttpServletRequest request) {
        var membership = accessService.requireAccess(request, brandId, WorkspaceRole.ADMIN);
        guard.requireTeamSeat(brandId);

        String email = body == null ? "" : body.getOrDefault("email", "").trim().toLowerCase(Locale.ROOT);
        String fullName = body == null ? "" : body.getOrDefault("fullName", "").trim();
        String designation = body == null ? "" : body.getOrDefault("designation", "").trim();
        String rawRole = body == null ? "VIEWER" : body.getOrDefault("role", "VIEWER").trim();

        if (email.isBlank() || !email.contains("@")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A valid team member email is required.");
        }

        WorkspaceRole targetRole;
        try {
            targetRole = WorkspaceRole.fromString(rawRole);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Role must be ADMIN, EDITOR, APPROVER, VIEWER, CAMPAIGN_MANAGER, FINANCE_MANAGER, TALENT_SCOUT, or CONTENT_REVIEWER.");
        }

        accessService.enforceAdminSeatLimit(brandId, targetRole, null);

        Optional<TeamMember> existing = members.findFirstByBrandIdAndEmailIgnoreCase(brandId, email);
        if (existing.isPresent() && !"REVOKED".equalsIgnoreCase(existing.get().getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This email is already in your workspace team.");
        }

        TeamMember member = existing.orElseGet(TeamMember::new);
        member.setBrandId(brandId);
        member.setEmail(email);
        member.setFullName(fullName.isBlank() ? email.split("@")[0] : fullName);
        member.setDesignation(designation.isBlank() ? targetRole.name() : designation);
        member.setRole(targetRole.name());
        member.setStatus("PENDING");
        member.setInviteToken(UUID.randomUUID().toString());
        member.setInviteExpiresAt(LocalDateTime.now().plusDays(7));
        member.setInvitedByUserId(membership.user().getId());
        member.setCreatedAt(LocalDateTime.now());
        member.setUserId(null);
        member.setAcceptedAt(null);
        TeamMember saved = members.save(member);

        String invitePath = "/brands-login.html?inviteToken=" + saved.getInviteToken();
        try {
            String workspaceName = membership.brand().getBrandName() != null ? membership.brand().getBrandName() : "Brand Workspace";
            emailOtpService.sendPlainEmail(
                    email,
                    "You're invited to " + workspaceName + " on Entertainment World",
                    "Hello " + saved.getFullName() + ",\n\n"
                            + membership.user().getFullName() + " has invited you to join " + workspaceName
                            + " with the role: " + targetRole.name() + ".\n\n"
                            + "Accept your invite and set your password here:\n"
                            + "http://localhost:8008" + invitePath + "\n\n"
                            + "This invite expires in 7 days."
            );
        } catch (Exception ignored) {
            // Invite link is also returned in the API response for Admin UI copy/sharing
        }

        auditService.record(brandId, membership.user(), membership.role(), "MEMBER_INVITED", "TEAM_MEMBER", saved.getId(),
                "Invited " + email + " as " + targetRole.name());

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("member", saved);
        resp.put("inviteUrl", invitePath);
        resp.put("adminSeatsUsed", accessService.countAdminSeats(brandId));
        resp.put("maxAdminSeats", WorkspaceAccessService.MAX_ADMIN_SEATS);
        return resp;
    }

    @PatchMapping("/{brandId}/team-members/{memberId}/role")
    public TeamMember updateMemberRole(@PathVariable("brandId") Long brandId,
                                       @PathVariable("memberId") Long memberId,
                                       @RequestBody Map<String, String> body,
                                       HttpServletRequest request) {
        var membership = accessService.requireAccess(request, brandId, WorkspaceRole.ADMIN);
        TeamMember target = members.findById(memberId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Team member not found."));
        if (!brandId.equals(target.getBrandId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Team member does not belong to this workspace.");
        }

        WorkspaceRole newRole;
        try {
            newRole = WorkspaceRole.fromString(body == null ? "" : body.get("role"));
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Role must be ADMIN, EDITOR, APPROVER, VIEWER, CAMPAIGN_MANAGER, FINANCE_MANAGER, TALENT_SCOUT, or CONTENT_REVIEWER.");
        }

        WorkspaceRole oldRole = WorkspaceRole.fromString(target.getRole());
        if (oldRole == WorkspaceRole.ADMIN && newRole != WorkspaceRole.ADMIN && accessService.countAdminSeats(brandId) <= 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Workspace must retain at least 1 Admin seat.");
        }
        accessService.enforceAdminSeatLimit(brandId, newRole, target.getId());

        target.setRole(newRole.name());
        TeamMember saved = members.save(target);
        auditService.record(brandId, membership.user(), membership.role(), "ROLE_UPDATED", "TEAM_MEMBER", saved.getId(),
                "Updated " + saved.getEmail() + " role from " + oldRole.name() + " to " + newRole.name());
        return saved;
    }

    @DeleteMapping("/{brandId}/team-members/{memberId}")
    public Map<String, Object> revokeMember(@PathVariable("brandId") Long brandId,
                                            @PathVariable("memberId") Long memberId,
                                            HttpServletRequest request) {
        var membership = accessService.requireAccess(request, brandId, WorkspaceRole.ADMIN);
        TeamMember target = members.findById(memberId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Team member not found."));
        if (!brandId.equals(target.getBrandId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Team member does not belong to this workspace.");
        }
        if (Objects.equals(target.getUserId(), membership.user().getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You cannot revoke your own active Admin seat.");
        }
        if (WorkspaceRole.fromString(target.getRole()) == WorkspaceRole.ADMIN && accessService.countAdminSeats(brandId) <= 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Workspace must retain at least 1 Admin seat.");
        }

        target.setStatus("REVOKED");
        target.setInviteToken(null);
        members.save(target);
        auditService.record(brandId, membership.user(), membership.role(), "MEMBER_REVOKED", "TEAM_MEMBER", target.getId(),
                "Revoked workspace access for " + target.getEmail());
        return Map.of("revoked", true, "memberId", memberId);
    }

    @GetMapping("/invites/{token}")
    public Map<String, Object> inspectInvite(@PathVariable("token") String token) {
        TeamMember invite = members.findByInviteToken(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invite link is invalid or already used."));
        if (!"PENDING".equalsIgnoreCase(invite.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This invite is no longer pending.");
        }
        if (invite.getInviteExpiresAt() != null && invite.getInviteExpiresAt().isBefore(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.GONE, "This invite link has expired.");
        }
        BrandProfile brand = brands.findById(invite.getBrandId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Workspace not found."));
        return Map.of(
                "brandId", brand.getId(),
                "brandName", brand.getBrandName() != null ? brand.getBrandName() : "Brand Workspace",
                "email", invite.getEmail(),
                "fullName", invite.getFullName() != null ? invite.getFullName() : "",
                "role", WorkspaceRole.fromString(invite.getRole()).name()
        );
    }

    @PostMapping("/invites/{token}/accept")
    public Map<String, Object> acceptInvite(@PathVariable("token") String token,
                                            @RequestBody Map<String, String> body,
                                            HttpServletRequest httpRequest) {
        TeamMember invite = members.findByInviteToken(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invite link is invalid or already used."));
        if (!"PENDING".equalsIgnoreCase(invite.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This invite has already been accepted or revoked.");
        }
        if (invite.getInviteExpiresAt() != null && invite.getInviteExpiresAt().isBefore(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.GONE, "This invite link has expired.");
        }

        String password = body == null ? "" : body.getOrDefault("password", "").trim();
        String fullName = body == null ? "" : body.getOrDefault("fullName", "").trim();
        if (password.length() < 6) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be at least 6 characters.");
        }

        String email = invite.getEmail().trim().toLowerCase(Locale.ROOT);
        String resolvedName = !fullName.isBlank() ? fullName : (invite.getFullName() != null ? invite.getFullName() : email.split("@")[0]);
        UserAccount user = userAccounts.findByEmailAndRole(email, UserRole.BRAND)
                .orElseGet(() -> new UserAccount(resolvedName, email, password, UserRole.BRAND));
        user.setFullName(resolvedName);
        user.setPassword(password);
        user.setVerificationStatus(VerificationStatus.APPROVED);
        user.setSuspended(false);
        UserAccount savedUser = userAccounts.save(user);

        invite.setUserId(savedUser.getId());
        invite.setFullName(savedUser.getFullName());
        invite.setStatus("ACTIVE");
        invite.setInviteToken(null);
        invite.setAcceptedAt(LocalDateTime.now());
        members.save(invite);

        sessionAuthService.establishSession(httpRequest, savedUser);

        WorkspaceRole assignedRole = WorkspaceRole.fromString(invite.getRole());
        auditService.record(invite.getBrandId(), savedUser, assignedRole, "MEMBER_JOINED", "TEAM_MEMBER", invite.getId(),
                savedUser.getEmail() + " accepted workspace invite as " + assignedRole.name());

        return Map.of(
                "brandId", invite.getBrandId(),
                "workspaceRole", assignedRole.name(),
                "email", savedUser.getEmail(),
                "fullName", savedUser.getFullName()
        );
    }

    @PostMapping("/{brandId}/campaigns/{campaignId}/submit-review")
    public Campaign submitForReview(@PathVariable("brandId") Long brandId,
                                    @PathVariable("campaignId") Long campaignId,
                                    HttpServletRequest request) {
        var membership = accessService.requireAccess(request, brandId, WorkspaceRole.EDITOR, WorkspaceRole.ADMIN);
        return workflowService.submitForReview(brandId, campaignId, membership.user(), membership.role());
    }

    @PostMapping("/{brandId}/campaigns/{campaignId}/request-changes")
    public Campaign requestChanges(@PathVariable("brandId") Long brandId,
                                   @PathVariable("campaignId") Long campaignId,
                                   @RequestBody(required = false) Map<String, String> body,
                                   HttpServletRequest request) {
        var membership = accessService.requireAccess(request, brandId, WorkspaceRole.APPROVER, WorkspaceRole.ADMIN);
        String notes = body == null ? null : body.get("notes");
        return workflowService.requestChanges(brandId, campaignId, notes, membership.user(), membership.role());
    }

    @PostMapping("/{brandId}/campaigns/{campaignId}/approve")
    public Campaign approveCampaign(@PathVariable("brandId") Long brandId,
                                    @PathVariable("campaignId") Long campaignId,
                                    @RequestBody(required = false) Map<String, String> body,
                                    HttpServletRequest request) {
        var membership = accessService.requireAccess(request, brandId, WorkspaceRole.APPROVER, WorkspaceRole.ADMIN);
        String notes = body == null ? null : body.get("notes");
        return workflowService.approve(brandId, campaignId, notes, membership.user(), membership.role());
    }

    @PostMapping("/{brandId}/campaigns/{campaignId}/publish")
    public Campaign publishCampaign(@PathVariable("brandId") Long brandId,
                                    @PathVariable("campaignId") Long campaignId,
                                    HttpServletRequest request) {
        var membership = accessService.requireAccess(request, brandId, WorkspaceRole.ADMIN);
        guard.requireCampaignSlot(brandId);
        return workflowService.publishLive(brandId, campaignId, membership.user(), membership.role());
    }

    @PostMapping("/{brandId}/campaigns/{campaignId}/release-payout")
    public Campaign releasePayout(@PathVariable("brandId") Long brandId,
                                  @PathVariable("campaignId") Long campaignId,
                                  HttpServletRequest request) {
        var membership = accessService.requireAccess(request, brandId, WorkspaceRole.ADMIN);
        return workflowService.markCompletedPaid(brandId, campaignId, membership.user(), membership.role());
    }

    @GetMapping("/{brandId}/audit-logs")
    public List<WorkspaceAuditLog> auditLogs(@PathVariable("brandId") Long brandId, HttpServletRequest request) {
        accessService.requireAccess(request, brandId, WorkspaceRole.ADMIN, WorkspaceRole.APPROVER);
        return auditService.recentForBrand(brandId);
    }
}
