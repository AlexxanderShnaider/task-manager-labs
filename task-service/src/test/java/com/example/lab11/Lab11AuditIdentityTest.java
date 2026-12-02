package com.example.lab11;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import static org.junit.jupiter.api.Assertions.*;

class Lab11AuditIdentityTest {
    @AfterEach
    void cleanup() {
        Lab11AuditIdentity.clear();
        SecurityContextHolder.clearContext();
    }

    @Test
    void noAuthenticatedUserFallsBackToSystem() {
        assertEquals("system", Lab11AuditIdentity.current());
    }

    @Test
    void securityContextSuppliesHumanActor() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("admin-user", "secret",
                        java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_ADMIN"))));
        assertEquals("admin-user", Lab11AuditIdentity.current());
    }

    @Test
    void batchIdentityOverridesHumanAndIsCleared() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("admin-user", "secret",
                        java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_ADMIN"))));
        Lab11AuditIdentity.setImportIdentity("batch-import:tasks-demo.csv");
        assertEquals("batch-import:tasks-demo.csv", Lab11AuditIdentity.current());
        Lab11AuditIdentity.clear();
        assertEquals("admin-user", Lab11AuditIdentity.current());
    }
}
