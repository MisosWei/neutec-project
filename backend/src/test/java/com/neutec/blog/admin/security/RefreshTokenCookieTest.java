package com.neutec.blog.admin.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.neutec.blog.admin.config.RefreshTokenProperties;
import com.neutec.blog.admin.dto.auth.RefreshTokenDto;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class RefreshTokenCookieTest {

    @Test
    void create_setsProtectiveAttributes() {
        String cookie =
                cookie(true).create(new RefreshTokenDto(1, "value", Instant.now().plusSeconds(60)));

        assertThat(cookie)
                .startsWith("refresh_token=value;")
                .contains("HttpOnly", "Secure", "SameSite=Strict", "Path=/api/v1/auth")
                .containsPattern("Max-Age=(59|60);");
    }

    @Test
    void create_omitsSecure_whenDisabled() {
        assertThat(
                        cookie(false)
                                .create(
                                        new RefreshTokenDto(
                                                1, "value", Instant.now().plusSeconds(60))))
                .doesNotContain("Secure");
    }

    @Test
    void expiredTokenAndClear_removeTheCookie() {
        assertThat(cookie(false).create(new RefreshTokenDto(1, "value", Instant.EPOCH)))
                .contains("Max-Age=0;");
        assertThat(cookie(false).clear())
                .startsWith("refresh_token=;")
                .contains("Max-Age=0;", "Path=/api/v1/auth");
    }

    private static RefreshTokenCookie cookie(boolean secure) {
        return new RefreshTokenCookie(
                new RefreshTokenProperties(Duration.ofHours(9), Duration.ofSeconds(10), secure));
    }
}
