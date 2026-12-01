package com.example.demo.service;

import com.example.demo.model.UserAccount;
import com.example.demo.model.UserRole;
import com.example.demo.model.VerificationStatus;
import com.example.demo.repository.UserAccountRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;

/**
 * Server-side HttpSession authorization helper.
 * Never trusts role or user IDs supplied by browser headers or parameters.
 */
@Service
public class SessionAuthService {

    public static final String SESSION_USER_ID = "EW_USER_ID";
    public static final String SESSION_USER_ROLE = "EW_USER_ROLE";
    public static final String SESSION_ROLE_PREFIX = "EW_USER_ID_";

    private final UserAccountRepository userAccountRepository;

    public SessionAuthService(UserAccountRepository userAccountRepository) {
        this.userAccountRepository = userAccountRepository;
    }

    public void establishSession(HttpServletRequest request, UserAccount user) {
        HttpSession session = request.getSession(true);
        session.setAttribute(SESSION_USER_ID, user.getId());
        session.setAttribute(SESSION_USER_ROLE, user.getRole().name());
        session.setAttribute(SESSION_ROLE_PREFIX + user.getRole().name(), user.getId());
    }

    public void clearSession(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }

    public java.util.Optional<UserAccount> getCurrentUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute(SESSION_USER_ID) == null) {
            return java.util.Optional.empty();
        }
        Long userId = (Long) session.getAttribute(SESSION_USER_ID);
        return userAccountRepository.findById(userId).filter(u -> !u.isSuspended());
    }

    public UserAccount requireUser(HttpServletRequest request, UserRole... allowedRoles) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please sign in first.");
        }

        Long activeId = (Long) session.getAttribute(SESSION_USER_ID);
        UserAccount activeUser = activeId != null ? userAccountRepository.findById(activeId).orElse(null) : null;

        if (allowedRoles != null && allowedRoles.length > 0) {
            if (activeUser != null && Arrays.stream(allowedRoles).anyMatch(r -> r == activeUser.getRole())) {
                if (activeUser.isSuspended()) {
                    throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Your account is currently suspended by Admin.");
                }
                return activeUser;
            }
            for (UserRole role : allowedRoles) {
                Object roleIdObj = session.getAttribute(SESSION_ROLE_PREFIX + role.name());
                if (roleIdObj instanceof Long roleUserId) {
                    UserAccount roleUser = userAccountRepository.findById(roleUserId).orElse(null);
                    if (roleUser != null && roleUser.getRole() == role) {
                        if (roleUser.isSuspended()) {
                            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Your account is currently suspended by Admin.");
                        }
                        return roleUser;
                    }
                }
            }
            if (activeUser == null) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please sign in first.");
            }
            if (activeUser.isSuspended()) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Your account is currently suspended by Admin.");
            }
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied for role: " + activeUser.getRole().getDisplayName());
        }

        if (activeUser == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, activeId == null ? "Please sign in first." : "Session is no longer valid.");
        }
        if (activeUser.isSuspended()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Your account is currently suspended by Admin.");
        }
        return activeUser;
    }
}
