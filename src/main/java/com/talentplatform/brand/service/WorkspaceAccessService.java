package com.talentplatform.brand.service;

import com.example.demo.model.UserAccount;
import com.example.demo.model.UserRole;
import com.example.demo.service.SessionAuthService;
import com.talentplatform.brand.enums.WorkspaceRole;
import com.talentplatform.brand.model.BrandProfile;
import com.talentplatform.brand.model.Campaign;
import com.talentplatform.brand.model.TeamMember;
import com.talentplatform.brand.repository.BrandProfileRepository;
import com.talentplatform.brand.repository.TeamMemberRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Central RBAC guard for Brand Company Workspaces.
 * Resolves the authenticated UserAccount's WorkspaceRole, granular module permissions,
 * access expiry, campaign-level scoping, and Admin seat limits.
 */
@Service
public class WorkspaceAccessService {

    public static final int MAX_ADMIN_SEATS = 2;

    public static final List<String> MODULE_KEYS = List.of(
            "CAMPAIGN_POST",
            "FIND_CREATORS",
            "CONTRACTS",
            "CONTENT_APPROVALS",
            "ANALYTICS",
            "BILLING_GST"
    );

    public record WorkspaceMembership(UserAccount user, BrandProfile brand, WorkspaceRole role, TeamMember member) {}

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final TypeReference<Map<String, Map<String, Boolean>>> PERM_MAP_TYPE = new TypeReference<>() {};

    private final SessionAuthService sessionAuthService;
    private final BrandProfileRepository brands;
    private final TeamMemberRepository members;

    public WorkspaceAccessService(SessionAuthService sessionAuthService,
                                  BrandProfileRepository brands,
                                  TeamMemberRepository members) {
        this.sessionAuthService = sessionAuthService;
        this.brands = brands;
        this.members = members;
    }

    public WorkspaceMembership requireAccess(HttpServletRequest request, Long brandId, WorkspaceRole... allowedRoles) {
        UserAccount user = sessionAuthService.requireUser(request, UserRole.BRAND);
        return requireAccessForUser(user, brandId, allowedRoles);
    }

    public WorkspaceMembership requireAccessForUser(UserAccount user, Long brandId, WorkspaceRole... allowedRoles) {
        BrandProfile profile = brands.findById(brandId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Brand workspace not found."));

        WorkspaceMembership membership = resolveMembership(user, profile);
        if (membership == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have access to this brand workspace.");
        }

        if (allowedRoles != null && allowedRoles.length > 0) {
            boolean permitted = Arrays.stream(allowedRoles).anyMatch(r -> r == membership.role());
            if (!permitted) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Your workspace role (" + membership.role().name() + ") is not permitted to perform this action."
                );
            }
        }
        return membership;
    }

    public WorkspaceMembership requireModulePermission(HttpServletRequest request, Long brandId, String moduleKey, String action) {
        WorkspaceMembership membership = requireAccess(request, brandId);
        if (!hasModulePermission(membership, moduleKey, action)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Missing '" + action + "' permission for module " + moduleKey + "."
            );
        }
        return membership;
    }

    public boolean hasModulePermission(WorkspaceMembership membership, String moduleKey, String action) {
        if (membership == null) return false;
        if (membership.role() == WorkspaceRole.ADMIN) return true;
        Map<String, Map<String, Boolean>> perms = resolveEffectivePermissions(membership.member(), membership.role());
        Map<String, Boolean> mod = perms.get(moduleKey);
        return mod != null && Boolean.TRUE.equals(mod.get(action));
    }

    public boolean canAccessCampaign(WorkspaceMembership membership, Long campaignId) {
        if (membership == null || campaignId == null) return true;
        if (membership.role() == WorkspaceRole.ADMIN) return true;
        TeamMember tm = membership.member();
        if (tm == null || !"ASSIGNED".equalsIgnoreCase(tm.getCampaignScope())) {
            return true;
        }
        return parseAssignedCampaignIds(tm.getAssignedCampaignIds()).contains(campaignId);
    }

    public List<Campaign> filterCampaignsForMember(WorkspaceMembership membership, List<Campaign> all) {
        if (all == null) return List.of();
        if (membership == null || membership.role() == WorkspaceRole.ADMIN) return all;
        TeamMember tm = membership.member();
        if (tm == null || !"ASSIGNED".equalsIgnoreCase(tm.getCampaignScope())) return all;
        Set<Long> allowed = parseAssignedCampaignIds(tm.getAssignedCampaignIds());
        return all.stream().filter(c -> allowed.contains(c.getId())).toList();
    }

    public static Set<Long> parseAssignedCampaignIds(String raw) {
        Set<Long> ids = new LinkedHashSet<>();
        if (raw == null || raw.isBlank()) return ids;
        for (String part : raw.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                try { ids.add(Long.parseLong(trimmed)); } catch (NumberFormatException ignored) {}
            }
        }
        return ids;
    }

    public static Map<String, Map<String, Boolean>> defaultPermissionsForRole(WorkspaceRole role) {
        WorkspaceRole r = role != null ? role : WorkspaceRole.VIEWER;
        Map<String, Map<String, Boolean>> matrix = new LinkedHashMap<>();
        for (String mod : MODULE_KEYS) {
            matrix.put(mod, perm(false, false, false));
        }
        switch (r) {
            case ADMIN -> {
                for (String mod : MODULE_KEYS) matrix.put(mod, perm(true, true, true));
            }
            case CAMPAIGN_MANAGER -> {
                matrix.put("CAMPAIGN_POST", perm(true, true, true));
                matrix.put("FIND_CREATORS", perm(true, true, false));
                matrix.put("CONTRACTS", perm(true, false, false));
                matrix.put("CONTENT_APPROVALS", perm(true, true, false));
                matrix.put("ANALYTICS", perm(true, false, false));
                matrix.put("BILLING_GST", perm(false, false, false));
            }
            case EDITOR -> {
                matrix.put("CAMPAIGN_POST", perm(true, true, false));
                matrix.put("FIND_CREATORS", perm(false, false, false));
                matrix.put("CONTRACTS", perm(false, false, false));
                matrix.put("CONTENT_APPROVALS", perm(true, false, false));
                matrix.put("ANALYTICS", perm(true, false, false));
                matrix.put("BILLING_GST", perm(false, false, false));
            }
            case APPROVER -> {
                matrix.put("CAMPAIGN_POST", perm(true, false, false));
                matrix.put("FIND_CREATORS", perm(true, false, false));
                matrix.put("CONTRACTS", perm(true, true, true));
                matrix.put("CONTENT_APPROVALS", perm(true, false, false));
                matrix.put("ANALYTICS", perm(true, false, false));
                matrix.put("BILLING_GST", perm(false, false, false));
            }
            case FINANCE_MANAGER -> {
                matrix.put("CAMPAIGN_POST", perm(true, false, false));
                matrix.put("FIND_CREATORS", perm(false, false, false));
                matrix.put("CONTRACTS", perm(true, false, false));
                matrix.put("CONTENT_APPROVALS", perm(false, false, false));
                matrix.put("ANALYTICS", perm(true, false, false));
                matrix.put("BILLING_GST", perm(true, true, true));
            }
            case TALENT_SCOUT -> {
                matrix.put("CAMPAIGN_POST", perm(true, false, false));
                matrix.put("FIND_CREATORS", perm(true, true, false));
                matrix.put("CONTRACTS", perm(false, false, false));
                matrix.put("CONTENT_APPROVALS", perm(false, false, false));
                matrix.put("ANALYTICS", perm(true, false, false));
                matrix.put("BILLING_GST", perm(false, false, false));
            }
            case CONTENT_REVIEWER -> {
                matrix.put("CAMPAIGN_POST", perm(true, false, false));
                matrix.put("FIND_CREATORS", perm(false, false, false));
                matrix.put("CONTRACTS", perm(false, false, false));
                matrix.put("CONTENT_APPROVALS", perm(true, true, true));
                matrix.put("ANALYTICS", perm(true, false, false));
                matrix.put("BILLING_GST", perm(false, false, false));
            }
            case VIEWER -> {
                matrix.put("CAMPAIGN_POST", perm(true, false, false));
                matrix.put("FIND_CREATORS", perm(false, false, false));
                matrix.put("CONTRACTS", perm(false, false, false));
                matrix.put("CONTENT_APPROVALS", perm(true, false, false));
                matrix.put("ANALYTICS", perm(true, false, false));
                matrix.put("BILLING_GST", perm(false, false, false));
            }
        }
        return matrix;
    }

    public static Map<String, Map<String, Boolean>> resolveEffectivePermissions(TeamMember member, WorkspaceRole role) {
        Map<String, Map<String, Boolean>> base = defaultPermissionsForRole(role);
        if (member == null || member.getPermissionsJson() == null || member.getPermissionsJson().isBlank()) {
            return base;
        }
        try {
            Map<String, Map<String, Boolean>> custom = MAPPER.readValue(member.getPermissionsJson(), PERM_MAP_TYPE);
            if (custom != null) {
                for (String mod : MODULE_KEYS) {
                    Map<String, Boolean> override = custom.get(mod);
                    if (override != null) {
                        Map<String, Boolean> target = base.get(mod);
                        if (override.containsKey("view")) target.put("view", Boolean.TRUE.equals(override.get("view")));
                        if (override.containsKey("edit")) target.put("edit", Boolean.TRUE.equals(override.get("edit")));
                        if (override.containsKey("approve")) target.put("approve", Boolean.TRUE.equals(override.get("approve")));
                    }
                }
            }
        } catch (Exception ignored) {}
        return base;
    }

    private static Map<String, Boolean> perm(boolean view, boolean edit, boolean approve) {
        Map<String, Boolean> m = new LinkedHashMap<>();
        m.put("view", view);
        m.put("edit", edit);
        m.put("approve", approve);
        return m;
    }

    public Optional<BrandProfile> findWorkspaceForUser(UserAccount user) {
        if (user == null) return Optional.empty();
        Optional<TeamMember> activeByUser = members.findFirstByUserIdAndStatus(user.getId(), "ACTIVE");
        if (activeByUser.isPresent()) {
            return brands.findById(activeByUser.get().getBrandId());
        }
        if (user.getEmail() != null && !user.getEmail().isBlank()) {
            String normalizedEmail = user.getEmail().trim().toLowerCase(Locale.ROOT);
            Optional<BrandProfile> owned = brands.findByAccountEmailIgnoreCase(normalizedEmail);
            if (owned.isPresent()) {
                ensureOwnerAdminSeat(owned.get(), user);
                return owned;
            }
            Optional<TeamMember> activeByEmail = members.findFirstByEmailIgnoreCaseAndStatus(normalizedEmail, "ACTIVE");
            if (activeByEmail.isPresent()) {
                TeamMember tm = activeByEmail.get();
                if (tm.getUserId() == null) {
                    tm.setUserId(user.getId());
                    members.save(tm);
                }
                return brands.findById(tm.getBrandId());
            }
        }
        return Optional.empty();
    }

    public TeamMember ensureOwnerAdminSeat(BrandProfile profile, UserAccount owner) {
        if (profile == null || owner == null || owner.getEmail() == null) return null;
        String email = owner.getEmail().trim().toLowerCase(Locale.ROOT);
        Optional<TeamMember> existing = members.findFirstByBrandIdAndEmailIgnoreCase(profile.getId(), email);
        if (existing.isPresent()) {
            TeamMember tm = existing.get();
            boolean changed = false;
            if (tm.getUserId() == null) {
                tm.setUserId(owner.getId());
                changed = true;
            }
            if (!"ACTIVE".equalsIgnoreCase(tm.getStatus())) {
                tm.setStatus("ACTIVE");
                changed = true;
            }
            if (!WorkspaceRole.ADMIN.name().equalsIgnoreCase(tm.getRole())) {
                tm.setRole(WorkspaceRole.ADMIN.name());
                changed = true;
            }
            return changed ? members.save(tm) : tm;
        }
        TeamMember adminSeat = new TeamMember();
        adminSeat.setBrandId(profile.getId());
        adminSeat.setUserId(owner.getId());
        adminSeat.setFullName(owner.getFullName() != null && !owner.getFullName().isBlank() ? owner.getFullName() : profile.getBrandName());
        adminSeat.setEmail(email);
        adminSeat.setDesignation("Owner / Admin");
        adminSeat.setRole(WorkspaceRole.ADMIN.name());
        adminSeat.setStatus("ACTIVE");
        adminSeat.setCampaignScope("ALL");
        adminSeat.setAcceptedAt(LocalDateTime.now());
        return members.save(adminSeat);
    }

    public long countAdminSeats(Long brandId) {
        return members.findByBrandId(brandId).stream()
                .filter(m -> "ACTIVE".equalsIgnoreCase(m.getStatus()) || "PENDING".equalsIgnoreCase(m.getStatus()))
                .filter(m -> WorkspaceRole.fromString(m.getRole()) == WorkspaceRole.ADMIN)
                .count();
    }

    public void enforceAdminSeatLimit(Long brandId, WorkspaceRole targetRole, Long excludingMemberId) {
        if (targetRole != WorkspaceRole.ADMIN) return;
        long adminCount = members.findByBrandId(brandId).stream()
                .filter(m -> excludingMemberId == null || !Objects.equals(m.getId(), excludingMemberId))
                .filter(m -> "ACTIVE".equalsIgnoreCase(m.getStatus()) || "PENDING".equalsIgnoreCase(m.getStatus()))
                .filter(m -> WorkspaceRole.fromString(m.getRole()) == WorkspaceRole.ADMIN)
                .count();
        if (adminCount >= MAX_ADMIN_SEATS) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Workspace Admin seat limit reached (maximum " + MAX_ADMIN_SEATS + " Admins per workspace)."
            );
        }
    }

    private WorkspaceMembership resolveMembership(UserAccount user, BrandProfile profile) {
        if (user == null || profile == null) return null;
        boolean isOwner = user.getEmail() != null && profile.getAccountEmail() != null
                && profile.getAccountEmail().trim().equalsIgnoreCase(user.getEmail().trim());
        Optional<TeamMember> byUser = members.findFirstByBrandIdAndUserIdAndStatus(profile.getId(), user.getId(), "ACTIVE");
        if (byUser.isPresent()) {
            TeamMember tm = byUser.get();
            if (!isOwner && tm.getAccessExpiresAt() != null && tm.getAccessExpiresAt().isBefore(LocalDateTime.now())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Your temporary workspace access has expired.");
            }
            return new WorkspaceMembership(user, profile, WorkspaceRole.fromString(tm.getRole()), tm);
        }
        if (user.getEmail() != null) {
            Optional<TeamMember> byEmail = members.findFirstByBrandIdAndEmailIgnoreCase(profile.getId(), user.getEmail().trim());
            if (byEmail.isPresent() && "ACTIVE".equalsIgnoreCase(byEmail.get().getStatus())) {
                TeamMember tm = byEmail.get();
                if (!isOwner && tm.getAccessExpiresAt() != null && tm.getAccessExpiresAt().isBefore(LocalDateTime.now())) {
                    throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Your temporary workspace access has expired.");
                }
                if (tm.getUserId() == null) {
                    tm.setUserId(user.getId());
                    tm = members.save(tm);
                }
                return new WorkspaceMembership(user, profile, WorkspaceRole.fromString(tm.getRole()), tm);
            }
            if (isOwner) {
                TeamMember ownerSeat = ensureOwnerAdminSeat(profile, user);
                return new WorkspaceMembership(user, profile, WorkspaceRole.ADMIN, ownerSeat);
            }
        }
        return null;
    }
}
