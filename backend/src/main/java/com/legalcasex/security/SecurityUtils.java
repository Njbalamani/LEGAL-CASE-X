package com.legalcasex.security;

import com.legalcasex.common.ApiException;
import com.legalcasex.common.enums.Enums.Role;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static AppUserPrincipal currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AppUserPrincipal principal)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        return principal;
    }

    public static Long currentUserId() {
        return currentUser().getId();
    }

    public static boolean isClient() {
        return currentUser().getRole() == Role.CLIENT;
    }

    public static boolean hasAnyRole(Role... roles) {
        Role current = currentUser().getRole();
        for (Role role : roles) {
            if (role == current) {
                return true;
            }
        }
        return false;
    }

    public static boolean isStaff() {
        return !isClient();
    }

    public static Long clientIdOrNull() {
        return currentUser().getClientId();
    }

    public static Long lawyerIdOrNull() {
        return currentUser().getLawyerId();
    }
}
