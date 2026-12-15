package com.neutec.blog.admin.security;

import java.time.Instant;
import org.jspecify.annotations.NonNull;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

/** 檢查 JWT 的 {@code exp}；已過期時錯誤代碼為 {@value #TOKEN_EXPIRED}。 */
class JwtExpiryValidator implements OAuth2TokenValidator<Jwt> {

    static final String TOKEN_EXPIRED = "token_expired";

    /**
     * 驗證 Token 有 {@code exp} 且尚未過期。
     *
     * @param jwt 要驗證的 Token
     * @return 驗證結果；過期時錯誤代碼為 {@value #TOKEN_EXPIRED}
     */
    @Override
    public @NonNull OAuth2TokenValidatorResult validate(Jwt jwt) {
        Instant expiresAt = jwt.getExpiresAt();
        if (expiresAt == null) {
            return OAuth2TokenValidatorResult.failure(
                    new OAuth2Error("invalid_token", "Missing exp claim", null));
        }
        if (!Instant.now().isBefore(expiresAt)) {
            return OAuth2TokenValidatorResult.failure(
                    new OAuth2Error(TOKEN_EXPIRED, "Token expired", null));
        }
        return OAuth2TokenValidatorResult.success();
    }
}
