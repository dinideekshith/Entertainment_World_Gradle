package in.sp.main.service;

import com.example.demo.model.UserAccount;
import com.example.demo.model.UserRole;
import com.example.demo.repository.UserAccountRepository;
import in.sp.main.entity.ArtistProfile;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Resolves and filters professional account type (ACTOR vs INFLUENCER) uniformly across Casting Dashboard endpoints.
 */
@Component
public class ProfessionalTypeHelper {

    private final UserAccountRepository userAccountRepo;

    public ProfessionalTypeHelper(UserAccountRepository userAccountRepo) {
        this.userAccountRepo = userAccountRepo;
    }

    public Map<String, UserRole> loadRoleByEmail() {
        Map<String, UserRole> roleByEmail = new LinkedHashMap<>();
        for (UserAccount u : userAccountRepo.findByRoleInOrderByIdDesc(List.of(UserRole.ACTOR, UserRole.INFLUENCER))) {
            if (u.getEmail() != null && !u.getEmail().isBlank()) {
                roleByEmail.putIfAbsent(u.getEmail().trim().toLowerCase(Locale.ROOT), u.getRole());
            }
        }
        return roleByEmail;
    }

    public String resolveType(ArtistProfile a, Map<String, UserRole> roleByEmail) {
        if (a == null) return "ACTOR";
        String email = a.getEmail() != null ? a.getEmail().trim().toLowerCase(Locale.ROOT) : "";
        UserRole role = email.isEmpty() || roleByEmail == null ? null : roleByEmail.get(email);
        if (role == UserRole.INFLUENCER) {
            return "INFLUENCER";
        }
        String cat = a.getCategory() != null ? a.getCategory().toLowerCase(Locale.ROOT) : "";
        String sec = a.getSecondaryRoles() != null ? a.getSecondaryRoles().toLowerCase(Locale.ROOT) : "";
        if (cat.contains("influencer") || sec.contains("influencer")) {
            return "INFLUENCER";
        }
        return "ACTOR";
    }

    public boolean matchesFilter(ArtistProfile a, Map<String, UserRole> roleByEmail, String filterType) {
        if (filterType == null || filterType.isBlank() || "ALL".equalsIgnoreCase(filterType.trim())) {
            return true;
        }
        if (a == null) {
            return false;
        }
        String target = filterType.trim().toUpperCase(Locale.ROOT);
        if ("INFLUENCERS".equals(target)) target = "INFLUENCER";
        if ("ACTORS".equals(target)) target = "ACTOR";
        return target.equals(resolveType(a, roleByEmail));
    }
}
