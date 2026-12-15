package com.neutec.blog.admin.config;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import lombok.ToString;
import lombok.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** JWT 設定（{@code app.jwt.*}），不符合限制時啟動失敗。 */
@Value
@ConfigurationProperties("app.jwt")
public class JwtProperties {

    private static final int MIN_SECRET_BYTES = 32;

    /** 簽章金鑰，至少 32 bytes。 */
    @ToString.Exclude String secret;

    /** Access Token 有效時間，至少 1 秒。 */
    Duration expiration;

    public JwtProperties(String secret, Duration expiration) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalArgumentException(
                    "app.jwt.secret must be at least " + MIN_SECRET_BYTES + " bytes");
        }
        if (expiration == null || expiration.toSeconds() < 1) {
            throw new IllegalArgumentException("app.jwt.expiration must be at least 1 second");
        }
        this.secret = secret;
        this.expiration = expiration;
    }
}
