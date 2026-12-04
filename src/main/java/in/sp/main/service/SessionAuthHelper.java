package in.sp.main.service;

import in.sp.main.entity.CastingCompany;
import in.sp.main.entity.CastingProject;
import in.sp.main.entity.CastingTeamMember;
import in.sp.main.entity.SuperAdmin;
import in.sp.main.repository.CastingCompanyRepository;
import in.sp.main.repository.CastingTeamMemberRepository;
import in.sp.main.repository.SuperAdminRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Centralized session resolution, authorization checks, and safe DTO projection.
 */
@Component
public class SessionAuthHelper {

    public static final String SESSION_ROLE = "EW_CASTING_PORTAL_ROLE";
    public static final String SESSION_USER_ID = "EW_CASTING_PORTAL_ID";
    public static final String SESSION_TEAM_MEMBER_ID = "EW_CASTING_TEAM_MEMBER_ID";
    public static final String SESSION_TEAM_MEMBER_NAME = "EW_CASTING_TEAM_MEMBER_NAME";
    public static final String SESSION_TEAM_MEMBER_ROLE = "EW_CASTING_TEAM_MEMBER_ROLE";
    public static final String SESSION_TEAM_MEMBER_LOGIN_ID = "EW_CASTING_TEAM_MEMBER_LOGIN_ID";
    public static final String SESSION_TEAM_MEMBER_PERMS = "EW_CASTING_TEAM_MEMBER_PERMS";
    public static final String ROLE_ADMIN = "SUPER_ADMIN";
    public static final String ROLE_COMPANY = "CASTING_COMPANY";

    private final CastingCompanyRepository companyRepo;
    private final SuperAdminRepository adminRepo;
    private final CastingTeamMemberRepository teamRepo;

    public SessionAuthHelper(CastingCompanyRepository companyRepo,
                             SuperAdminRepository adminRepo,
                             CastingTeamMemberRepository teamRepo) {
        this.companyRepo = companyRepo;
        this.adminRepo = adminRepo;
        this.teamRepo = teamRepo;
    }

    public void establishAdminSession(HttpSession session, SuperAdmin admin) {
        clearTeamMemberSession(session);
        session.setAttribute(SESSION_ROLE, ROLE_ADMIN);
        session.setAttribute(SESSION_USER_ID, admin.getId());
    }

    public void establishCompanySession(HttpSession session, CastingCompany company) {
        session.setAttribute(SESSION_ROLE, ROLE_COMPANY);
        session.setAttribute(SESSION_USER_ID, company.getId());
    }

    public void establishTeamMemberSession(HttpSession session, CastingCompany company, CastingTeamMember member) {
        establishCompanySession(session, company);
        if (member != null) {
            String effectiveLoginId = (member.getLoginId() != null && !member.getLoginId().isBlank())
                    ? member.getLoginId().trim().toLowerCase(Locale.ROOT)
                    : (member.getEmail() != null ? member.getEmail().trim().toLowerCase(Locale.ROOT) : "");
            session.setAttribute(SESSION_TEAM_MEMBER_ID, member.getId());
            session.setAttribute(SESSION_TEAM_MEMBER_NAME, member.getFullName());
            session.setAttribute(SESSION_TEAM_MEMBER_ROLE, member.getRoleTitle());
            session.setAttribute(SESSION_TEAM_MEMBER_LOGIN_ID, effectiveLoginId);
            session.setAttribute(SESSION_TEAM_MEMBER_PERMS, member.getPermissionsJson() == null ? "" : member.getPermissionsJson());
        }
    }

    public void clearTeamMemberSession(HttpSession session) {
        if (session == null) return;
        session.removeAttribute(SESSION_TEAM_MEMBER_ID);
        session.removeAttribute(SESSION_TEAM_MEMBER_NAME);
        session.removeAttribute(SESSION_TEAM_MEMBER_ROLE);
        session.removeAttribute(SESSION_TEAM_MEMBER_LOGIN_ID);
        session.removeAttribute(SESSION_TEAM_MEMBER_PERMS);
    }

    public Map<String, Object> resolveSessionTeamMemberMap(HttpSession session) {
        CastingTeamMember tm = getActiveSessionTeamMemberOrNull(session);
        if (tm != null) {
            return toSafeTeamMemberMap(tm);
        }
        return null;
    }

    public CastingTeamMember getActiveSessionTeamMember(HttpSession session) {
        if (session == null) return null;
        Object memberIdObj = session.getAttribute(SESSION_TEAM_MEMBER_ID);
        if (!(memberIdObj instanceof Long memberId)) return null;
        CastingTeamMember tm = teamRepo.findById(memberId).orElse(null);
        if (tm == null || !tm.isActive()) {
            clearTeamMemberSession(session);
            session.removeAttribute(SESSION_ROLE);
            session.removeAttribute(SESSION_USER_ID);
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Your casting team access has been disabled or removed.");
        }
        return tm;
    }

    private CastingTeamMember getActiveSessionTeamMemberOrNull(HttpSession session) {
        if (session == null) return null;
        Object memberIdObj = session.getAttribute(SESSION_TEAM_MEMBER_ID);
        if (!(memberIdObj instanceof Long memberId)) return null;
        return teamRepo.findById(memberId).filter(CastingTeamMember::isActive).orElse(null);
    }

    public boolean isTeamMemberSession(HttpSession session) {
        return getActiveSessionTeamMember(session) != null;
    }

    public void requireCompanyOwner(HttpSession session) {
        if (getActiveSessionTeamMember(session) != null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Only the Casting Company owner has access to this module.");
        }
    }

    public boolean hasTeamPermission(HttpSession session, String... anyPermissions) {
        CastingTeamMember tm = getActiveSessionTeamMember(session);
        if (tm == null) return true; // Company owner has full access
        Set<String> granted = parsePermissions(tm.getPermissionsJson());
        if (anyPermissions == null || anyPermissions.length == 0) return true;
        return Arrays.stream(anyPermissions)
                .filter(Objects::nonNull)
                .map(p -> p.trim().toUpperCase(Locale.ROOT))
                .anyMatch(granted::contains);
    }

    public void requireTeamPermission(HttpSession session, String... anyPermissions) {
        if (!hasTeamPermission(session, anyPermissions)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Permission denied for your casting team role.");
        }
    }

    public Set<Long> getScopedProjectIds(HttpSession session) {
        CastingTeamMember tm = getActiveSessionTeamMember(session);
        if (tm == null) return null; // null = unrestricted Company Owner
        return parseProjectIds(tm.getAssignedProjectIds());
    }

    public boolean canAccessProject(HttpSession session, Long projectId) {
        Set<Long> allowed = getScopedProjectIds(session);
        return allowed == null || (projectId != null && allowed.contains(projectId));
    }

    public void requireProjectAccess(HttpSession session, Long projectId) {
        if (!canAccessProject(session, projectId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "You are not assigned to this casting project.");
        }
    }

    public List<CastingProject> filterProjectsForSession(List<CastingProject> projects, HttpSession session) {
        if (projects == null) return List.of();
        Set<Long> allowed = getScopedProjectIds(session);
        if (allowed == null) return projects;
        return projects.stream().filter(p -> p != null && allowed.contains(p.getId())).toList();
    }

    private static Set<String> parsePermissions(String permissionsJson) {
        if (permissionsJson == null || permissionsJson.isBlank()) return Set.of();
        return Arrays.stream(permissionsJson.split(","))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .map(s -> s.toUpperCase(Locale.ROOT))
                .collect(Collectors.toSet());
    }

    private static Set<Long> parseProjectIds(String rawIds) {
        if (rawIds == null || rawIds.isBlank()) return Set.of();
        Set<Long> out = new LinkedHashSet<>();
        for (String token : rawIds.split(",")) {
            String t = token.trim();
            if (!t.isBlank()) {
                try { out.add(Long.parseLong(t)); } catch (NumberFormatException ignored) {}
            }
        }
        return out;
    }

    public Map<String, Object> toSafeTeamMemberMap(CastingTeamMember tm) {
        Map<String, Object> m = new LinkedHashMap<>();
        String effectiveLoginId = (tm.getLoginId() != null && !tm.getLoginId().isBlank())
                ? tm.getLoginId().trim().toLowerCase(Locale.ROOT)
                : (tm.getEmail() != null ? tm.getEmail().trim().toLowerCase(Locale.ROOT) : "");
        m.put("id", tm.getId());
        m.put("companyId", tm.getCompanyId());
        m.put("fullName", tm.getFullName());
        m.put("email", tm.getEmail());
        m.put("loginId", effectiveLoginId);
        m.put("phone", tm.getPhone());
        m.put("roleTitle", tm.getRoleTitle());
        m.put("assignedProjectIds", tm.getAssignedProjectIds());
        m.put("assignedProjectNames", tm.getAssignedProjectNames());
        m.put("assignedProjectIdList", new ArrayList<>(parseProjectIds(tm.getAssignedProjectIds())));
        m.put("permissionsJson", tm.getPermissionsJson());
        m.put("permissions", new ArrayList<>(parsePermissions(tm.getPermissionsJson())));
        m.put("active", tm.isActive());
        m.put("hasCredentials", tm.getPasswordHash() != null && !tm.getPasswordHash().isBlank());
        m.put("addedAt", tm.getAddedAt());
        return m;
    }

    public SuperAdmin requireAdmin(HttpSession session) {
        Object role = session.getAttribute(SESSION_ROLE);
        Object id = session.getAttribute(SESSION_USER_ID);
        if (!ROLE_ADMIN.equals(role) || !(id instanceof Long adminId)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Super Admin authentication required");
        }
        return adminRepo.findById(adminId)
                .filter(SuperAdmin::isActive)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Admin account unavailable"));
    }

    public CastingCompany requireCompany(HttpSession session) {
        Object role = session.getAttribute(SESSION_ROLE);
        Object id = session.getAttribute(SESSION_USER_ID);
        if (!ROLE_COMPANY.equals(role) || !(id instanceof Long companyId)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Casting Company authentication required");
        }
        return companyRepo.findById(companyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Company account not found"));
    }

    public CastingCompany requireApprovedActiveCompany(HttpSession session) {
        CastingCompany company = requireCompany(session);
        if ("Suspended".equalsIgnoreCase(company.getAccountSuspension())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Account is suspended by Super Admin");
        }
        if (!"Approved".equalsIgnoreCase(company.getAccountStatus())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Company is awaiting Super Admin approval");
        }
        return company;
    }

    public CastingCompany requirePaidDashboardCompany(HttpSession session) {
        getActiveSessionTeamMember(session);
        CastingCompany company = requireApprovedActiveCompany(session);
        if (!company.isSubscriptionActive()) {
            throw new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED, "Active subscription pass required");
        }
        if (company.getSubscriptionExpiry() != null && company.getSubscriptionExpiry().isBefore(LocalDate.now())) {
            company.setSubscriptionActive(false);
            companyRepo.save(company);
            throw new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED,
                    "Subscription pass expired on " + company.getSubscriptionExpiry() + ". Please renew on /passes.html.");
        }
        return company;
    }

    public int resolveTierLevel(CastingCompany company) {
        String code = company.getActivePassCode() == null ? "" : company.getActivePassCode().trim().toUpperCase(Locale.ROOT);
        if ("PASS_1_CONTACT".equals(code)) return 1;
        if ("PASS_2_PROMOTION".equals(code)) return 2;
        return 3; // PASS_3_SUBSCRIPTION or legacy full-access active companies
    }

    public void requireTierAtLeast(CastingCompany company, int minTier, String featureName) {
        if (resolveTierLevel(company) < minTier) {
            String requiredPass = minTier >= 3 ? "Subscription Pass" : "Project Promotion Pass or higher";
            throw new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED,
                    featureName + " requires the " + requiredPass + ". Upgrade your pass on /passes.html.");
        }
    }

    public void consumeAuditionInviteQuota(CastingCompany company, int count) {
        if (company.getAuditionInvitesTotal() <= 0 || count <= 0) {
            return;
        }
        int remaining = Math.max(0, company.getAuditionInvitesTotal() - company.getAuditionInvitesUsed());
        if (remaining < count) {
            throw new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED,
                    "Audition invite quota exhausted (" + remaining + " remaining of "
                            + company.getAuditionInvitesTotal() + "). Upgrade your pass on /passes.html.");
        }
        company.setAuditionInvitesUsed(company.getAuditionInvitesUsed() + count);
        companyRepo.save(company);
    }

    public Map<String, Object> resolvePlanCapabilities(CastingCompany c) {
        int tier = resolveTierLevel(c);
        int contactRemaining = Math.max(0, c.getContactViewsTotal() - c.getContactViewsUsed());
        int portfolioRemaining = c.getPortfolioViewsTotal() < 0
                ? -1
                : Math.max(0, c.getPortfolioViewsTotal() - c.getPortfolioViewsUsed());
        int auditionRemaining = Math.max(0, c.getAuditionInvitesTotal() - c.getAuditionInvitesUsed());
        boolean canPromoQuota = c.getProjectPromotionsRemaining() > 0;

        Map<String, Object> caps = new LinkedHashMap<>();
        caps.put("passCode", c.getActivePassCode());
        caps.put("passName", c.getActivePassName());
        caps.put("tierLevel", tier);
        caps.put("canUnlockContacts", contactRemaining > 0);
        caps.put("canViewPortfolios", portfolioRemaining < 0 || portfolioRemaining > 0);
        caps.put("unlimitedPortfolios", c.getPortfolioViewsTotal() < 0);
        caps.put("canInviteAudition", c.getAuditionInvitesTotal() <= 0 || auditionRemaining > 0);
        caps.put("auditionInvitesRemaining", auditionRemaining);
        caps.put("canPromoteProject", tier >= 2 && canPromoQuota);
        caps.put("canExportExcel", tier >= 2);
        caps.put("canUseRecommended", tier >= 2);
        caps.put("canUseAiMatch", tier >= 3);
        caps.put("priorityCallback", tier >= 3);
        return caps;
    }

    public String computeRedirectTarget(CastingCompany c) {
        if ("Suspended".equalsIgnoreCase(c.getAccountSuspension()) || !"Approved".equalsIgnoreCase(c.getAccountStatus())) {
            return "/company-status.html";
        }
        boolean expired = c.getSubscriptionExpiry() != null && c.getSubscriptionExpiry().isBefore(LocalDate.now());
        if (!c.isSubscriptionActive() || expired) {
            return "/passes.html";
        }
        return "/dashboard.html";
    }

    public Map<String, Object> toSafeCompanyMap(CastingCompany c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("representativeName", c.getRepresentativeName());
        m.put("organizationType", c.getOrganizationType());
        m.put("talentSought", c.getTalentSought());
        m.put("projectTypesInterest", c.getProjectTypesInterest());
        m.put("companyName", c.getCompanyName());
        m.put("companyLogoPath", c.getCompanyLogoPath());
        m.put("companyEmail", c.getCompanyEmail());
        m.put("contactNumber", c.getContactNumber());
        m.put("website", c.getWebsite());
        m.put("companyAddress", c.getCompanyAddress());
        m.put("city", c.getCity());
        m.put("state", c.getState());
        m.put("country", c.getCountry());
        m.put("yearEstablished", c.getYearEstablished());
        m.put("companyDescription", c.getCompanyDescription());
        m.put("gstNumber", c.getGstNumber());
        m.put("gstCertificatePath", c.getGstCertificatePath());
        m.put("companyRegistrationCertificatePath", c.getCompanyRegistrationCertificatePath());
        m.put("panNumber", c.getPanNumber());
        m.put("panDocumentPath", c.getPanDocumentPath());
        m.put("businessAddressProofPath", c.getBusinessAddressProofPath());
        m.put("authorizationLetterPath", c.getAuthorizationLetterPath());

        // 5. Admin verification fields
        m.put("accountStatus", c.getAccountStatus());
        m.put("emailVerification", c.getEmailVerification());
        m.put("mobileVerification", c.getMobileVerification());
        m.put("documentVerification", c.getDocumentVerification());
        m.put("adminRemarks", c.getAdminRemarks());
        m.put("verifiedBy", c.getVerifiedBy());
        m.put("verificationDate", c.getVerificationDate());
        m.put("accountSuspension", c.getAccountSuspension());

        // Subscription & Recruiter Profile metrics
        m.put("verifiedBadge", c.isVerifiedBadge());
        m.put("followersCount", c.getFollowersCount());
        m.put("activePassCode", c.getActivePassCode());
        m.put("activePassName", c.getActivePassName());
        m.put("subscriptionActive", c.isSubscriptionActive());
        m.put("subscriptionExpiry", c.getSubscriptionExpiry());
        m.put("contactViewsTotal", c.getContactViewsTotal());
        m.put("contactViewsUsed", c.getContactViewsUsed());
        m.put("contactViewsRemaining", Math.max(0, c.getContactViewsTotal() - c.getContactViewsUsed()));
        m.put("portfolioViewsTotal", c.getPortfolioViewsTotal());
        m.put("portfolioViewsUsed", c.getPortfolioViewsUsed());
        m.put("auditionInvitesTotal", c.getAuditionInvitesTotal());
        m.put("auditionInvitesUsed", c.getAuditionInvitesUsed());
        m.put("projectPromotionsRemaining", c.getProjectPromotionsRemaining());
        m.put("planCapabilities", resolvePlanCapabilities(c));
        m.put("showreelVideosJson", c.getShowreelVideosJson());
        m.put("portfolioPhotosJson", c.getPortfolioPhotosJson());
        m.put("createdAt", c.getCreatedAt());
        m.put("redirectTarget", computeRedirectTarget(c));
        return m;
    }

    public Map<String, Object> toSafeAdminMap(SuperAdmin a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("adminCode", a.getAdminCode());
        m.put("fullName", a.getFullName());
        m.put("email", a.getEmail());
        m.put("roleTitle", a.getRoleTitle());
        m.put("displayIdentity", a.getFullName() + " (" + a.getAdminCode() + ")");
        return m;
    }
}
