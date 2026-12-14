package com.neutec.blog.admin.security;

import com.neutec.blog.admin.config.RefreshTokenProperties;
import com.neutec.blog.admin.dto.auth.RefreshTokenDto;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/** 產生 Refresh Token 的 cookie。 */
@Component
@RequiredArgsConstructor
public class RefreshTokenCookie {

    public static final String NAME = "refresh_token";

    private static final String PATH = "/api/v1/auth";

    private final RefreshTokenProperties properties;

    /**
     * 保存 Token 的 cookie，有效時間為 Token 的剩餘時間。
     *
     * @param token Refresh Token
     * @return {@code Set-Cookie} 的值
     */
    public String create(RefreshTokenDto token) {
        return build(token.getValue(), Duration.between(Instant.now(), token.getExpireDatetime()));
    }

    /**
     * 清除 Token 的 cookie。
     *
     * @return {@code Set-Cookie} 的值
     */
    public String clear() {
        return build("", Duration.ZERO);
    }

    /**
     * 組成 cookie。
     *
     * @param value cookie 的值
     * @param maxAge 有效時間，負數視為 0
     * @return {@code Set-Cookie} 的值
     */
    private String build(String value, Duration maxAge) {
        return ResponseCookie.from(NAME, value)
                .httpOnly(true)
                .secure(properties.isCookieSecure())
                .sameSite("Strict")
                .path(PATH)
                .maxAge(maxAge.isNegative() ? Duration.ZERO : maxAge)
                .build()
                .toString();
    }
}
