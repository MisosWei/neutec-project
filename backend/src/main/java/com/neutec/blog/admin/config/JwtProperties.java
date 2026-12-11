package com.neutec.blog.admin.config;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * JWT 設定（{@code app.jwt.*}），不符合限制時啟動失敗。
 *
 * @param secret 簽章金鑰，至少 32 bytes
 * @param expiration Access Token 有效時間，至少 1 秒
 */
@ConfigurationProperties("app.jwt")
public record JwtProperties(String secret, Duration expiration) {

    private static final int MIN_SECRET_BYTES = 32;

    public JwtProperties {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalArgumentException("app.jwt.secret must be at least " + MIN_SECRET_BYTES + " bytes");
        }
        if (expiration == null || expiration.toSeconds() < 1) {
            throw new IllegalArgumentException("app.jwt.expiration must be at least 1 second");
        }
    }

    /** 不輸出金鑰。 */
    @Override
    public String toString() {
        return "JwtProperties[expiration=" + expiration + "]";
    }
}
