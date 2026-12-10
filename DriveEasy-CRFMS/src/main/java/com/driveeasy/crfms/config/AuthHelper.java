package com.driveeasy.crfms.config;

import com.driveeasy.crfms.accounts.Role;
import com.driveeasy.crfms.accounts.User;
import com.driveeasy.crfms.accounts.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * Session-based authentication & RBAC guard.
 */
@Component
public class AuthHelper {

    public static final String SESSION_USER_ID = "DRIVEEASY_USER_ID";
    private final UserRepository userRepository;

    public AuthHelper(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User getCurrentUser(HttpSession session) {
        Object idObj = session.getAttribute(SESSION_USER_ID);
        if (idObj == null) return null;
        return userRepository.findById((Long) idObj).orElse(null);
    }

    public User requireUser(HttpSession session) {
        User u = getCurrentUser(session);
        if (u == null) {
            throw new SecurityException("Authentication required. Please log in.");
        }
        if (!u.isActive()) {
            throw new SecurityException("This account has been deactivated by an administrator.");
        }
        return u;
    }

    public User requireRole(HttpSession session, Role... allowedRoles) {
        User u = requireUser(session);
        boolean allowed = Arrays.asList(allowedRoles).contains(u.getRole());
        if (!allowed) {
            throw new SecurityException("Access denied for role " + u.getRole() + ".");
        }
        return u;
    }
}
