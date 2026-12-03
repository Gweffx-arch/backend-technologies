package com.example.catalog.security;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class CurrentAuditor {

    private CurrentAuditor() {
    }

    public static String require() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            throw new IllegalStateException("No authenticated user in SecurityContext: auditor must be explicitly specified");
        }
        if (auth.getPrincipal() instanceof CurrentUser user) {
            return user.username();
        }
        return auth.getName();
    }
}