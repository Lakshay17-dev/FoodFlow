package com.foodflow.common.security;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.security.oauth2.jwt.Jwt;

/** The authenticated caller, read from the verified JWT. */
public record AuthUser(UUID id, Set<String> roles) {

    public static AuthUser from(Jwt jwt) {
        List<String> claim = jwt.getClaimAsStringList("roles");
        return new AuthUser(UUID.fromString(jwt.getSubject()), claim == null ? Set.of() : Set.copyOf(claim));
    }

    public boolean hasRole(String role) {
        return roles.contains(role);
    }

    public boolean isAdmin() {
        return hasRole("ADMIN");
    }
}