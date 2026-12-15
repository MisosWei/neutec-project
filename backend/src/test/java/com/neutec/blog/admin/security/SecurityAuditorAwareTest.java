package com.neutec.blog.admin.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;

class SecurityAuditorAwareTest {

    private final SecurityAuditorAware auditorAware = new SecurityAuditorAware();

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void returnsUserId_whenAuthenticated() {
        authenticate(new UsernamePasswordAuthenticationToken("5", null, List.of()));

        assertThat(auditorAware.getCurrentAuditor()).contains(5L);
    }

    @Test
    void returnsSystem_whenNoAuthentication() {
        assertThat(auditorAware.getCurrentAuditor()).contains(SecurityAuditorAware.SYSTEM_USER_ID);
    }

    @Test
    void returnsSystem_whenNotAuthenticated() {
        authenticate(new UsernamePasswordAuthenticationToken("5", null));

        assertThat(auditorAware.getCurrentAuditor()).contains(SecurityAuditorAware.SYSTEM_USER_ID);
    }

    @Test
    void returnsSystem_whenAnonymous() {
        authenticate(
                new AnonymousAuthenticationToken(
                        "key",
                        "anonymousUser",
                        AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS")));

        assertThat(auditorAware.getCurrentAuditor()).contains(SecurityAuditorAware.SYSTEM_USER_ID);
    }

    @Test
    void throws_whenAuthenticatedNameIsNotNumeric() {
        authenticate(new UsernamePasswordAuthenticationToken("alice@example.com", null, List.of()));

        assertThatThrownBy(auditorAware::getCurrentAuditor)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("alice@example.com");
    }

    private static void authenticate(Authentication authentication) {
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
