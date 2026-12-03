package in.sp.main.service;

import in.sp.main.entity.CastingCompany;
import in.sp.main.entity.SuperAdmin;
import in.sp.main.repository.CastingCompanyRepository;
import in.sp.main.repository.SuperAdminRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Centralized session resolution, authorization checks, and safe DTO projection.
 */
@Component
public class SessionAuthHelper {

    public static final String SESSION_ROLE = "EW_CASTING_PORTAL_ROLE";
    public static final String SESSION_USER_ID = "EW_CASTING_PORTAL_ID";
    public static final String ROLE_ADMIN = "SUPER_ADMIN";
    public static final String ROLE_COMPANY = "CASTING_COMPANY";

    private final CastingCompanyRepository companyRepo;
    private final SuperAdminRepository adminRepo;

    public SessionAuthHelper(CastingCompanyRepository companyRepo, SuperAdminRepository adminRepo) {
        this.companyRepo = companyRepo;
        this.adminRepo = adminRepo;
    }

    public void establishAdminSession(HttpSession session, SuperAdmin admin) {
        session.setAttribute(SESSION_ROLE, ROLE_ADMIN);
        session.setAttribute(SESSION_USER_ID, admin.getId());
    }

    public void establishCompanySession(HttpSession session, CastingCompany company) {
        session.setAttribute(SESSION_ROLE, ROLE_COMPANY);
        session.setAttribute(SESSION_USER_ID, company.getId());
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
