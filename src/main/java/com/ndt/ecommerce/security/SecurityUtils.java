package com.ndt.ecommerce.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Utility class for Spring Security related operations.
 * Provides convenient methods to access the current authenticated user.
 */
public final class SecurityUtils {

    private SecurityUtils() {
        // Utility class, no instantiation
    }

    /**
     * Get the current authenticated CustomUserDetails from SecurityContext.
     *
     * @return CustomUserDetails of the current user
     * @throws IllegalStateException if user is not authenticated
     */
    public static CustomUserDetails getCurrentUserDetails() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !(authentication.getPrincipal() instanceof CustomUserDetails userDetails)) {
            throw new IllegalStateException("No authenticated user found in SecurityContext");
        }

        return userDetails;
    }

    /**
     * Get the email (username) of the current authenticated user.
     */
    public static String getCurrentUsername() {
        return getCurrentUserDetails().getEmail();
    }

    /**
     * Get the ID of the current authenticated user.
     */
    public static Long getCurrentUserId() {
        return getCurrentUserDetails().getId();
    }
}
