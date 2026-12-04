package com.talentplatform.brand.service;

import com.example.demo.model.UserAccount;
import com.example.demo.model.UserRole;
import com.example.demo.service.SessionAuthService;
import com.talentplatform.brand.enums.WorkspaceRole;
import com.talentplatform.brand.model.BrandProfile;
import com.talentplatform.brand.model.TeamMember;
import com.talentplatform.brand.repository.BrandProfileRepository;
import com.talentplatform.brand.repository.TeamMemberRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Central RBAC guard for Brand Company Workspaces.
 * Resolves the authenticated UserAccount's WorkspaceRole (ADMIN, EDITOR, APPROVER, VIEWER)
 * and enforces strict backend permission checks and Admin seat limits.
 */
@Service
public class WorkspaceAccessService {

    public static final int MAX_ADMIN_SEATS = 2;

    public record WorkspaceMembership(UserAccount user, BrandProfile brand, WorkspaceRole role, TeamMember member) {}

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
        adminSeat.setDesignation("Workspace Admin");
        adminSeat.setRole(WorkspaceRole.ADMIN.name());
        adminSeat.setStatus("ACTIVE");
        adminSeat.setAcceptedAt(LocalDateTime.now());
        return members.save(adminSeat);
    }

    public long countAdminSeats(Long brandId) {
        return members.findByBrandId(brandId).stream()
                .filter(m -> !"REVOKED".equalsIgnoreCase(m.getStatus()))
                .filter(m -> WorkspaceRole.fromString(m.getRole()) == WorkspaceRole.ADMIN)
                .count();
    }

    public void enforceAdminSeatLimit(Long brandId, WorkspaceRole targetRole, Long excludingMemberId) {
        if (targetRole != WorkspaceRole.ADMIN) return;
        long adminCount = members.findByBrandId(brandId).stream()
                .filter(m -> excludingMemberId == null || !Objects.equals(m.getId(), excludingMemberId))
                .filter(m -> !"REVOKED".equalsIgnoreCase(m.getStatus()))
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
        Optional<TeamMember> byUser = members.findFirstByBrandIdAndUserIdAndStatus(profile.getId(), user.getId(), "ACTIVE");
        if (byUser.isPresent()) {
            TeamMember tm = byUser.get();
            return new WorkspaceMembership(user, profile, WorkspaceRole.fromString(tm.getRole()), tm);
        }
        if (user.getEmail() != null) {
            Optional<TeamMember> byEmail = members.findFirstByBrandIdAndEmailIgnoreCase(profile.getId(), user.getEmail().trim());
            if (byEmail.isPresent() && "ACTIVE".equalsIgnoreCase(byEmail.get().getStatus())) {
                TeamMember tm = byEmail.get();
                if (tm.getUserId() == null) {
                    tm.setUserId(user.getId());
                    tm = members.save(tm);
                }
                return new WorkspaceMembership(user, profile, WorkspaceRole.fromString(tm.getRole()), tm);
            }
            if (profile.getAccountEmail() != null && profile.getAccountEmail().equalsIgnoreCase(user.getEmail().trim())) {
                TeamMember ownerSeat = ensureOwnerAdminSeat(profile, user);
                return new WorkspaceMembership(user, profile, WorkspaceRole.ADMIN, ownerSeat);
            }
        }
        return null;
    }
}
