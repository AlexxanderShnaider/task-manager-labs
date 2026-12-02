package com.example.lab11;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class Lab11AuditIdentity {
    private static final ThreadLocal<String> OVERRIDE = new ThreadLocal<>();

    private Lab11AuditIdentity() {}

    public static void setImportIdentity(String identity) {
        OVERRIDE.set(identity);
    }

    public static void clear() {
        OVERRIDE.remove();
    }

    public static String current() {
        String override = OVERRIDE.get();
        if (override != null) return override;
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()
                || auth instanceof AnonymousAuthenticationToken
                || auth.getName() == null || auth.getName().isBlank()) {
            return "system";
        }
        return auth.getName();
    }
}
