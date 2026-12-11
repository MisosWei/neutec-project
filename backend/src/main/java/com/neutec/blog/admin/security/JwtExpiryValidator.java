package com.neutec.blog.admin.security;

import java.time.Instant;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

/** 檢查 JWT 的 {@code exp}；已過期時錯誤代碼為 {@value #TOKEN_EXPIRED}。 */
class JwtExpiryValidator implements OAuth2TokenValidator<Jwt> {

    static final String TOKEN_EXPIRED = "token_expired";

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        Instant expiresAt = jwt.getExpiresAt();
        if (expiresAt == null) {
            return OAuth2TokenValidatorResult.failure(
                    new OAuth2Error("invalid_token", "Missing exp claim", null));
        }
        if (!Instant.now().isBefore(expiresAt)) {
            return OAuth2TokenValidatorResult.failure(new OAuth2Error(TOKEN_EXPIRED, "Token expired", null));
        }
        return OAuth2TokenValidatorResult.success();
    }
}
