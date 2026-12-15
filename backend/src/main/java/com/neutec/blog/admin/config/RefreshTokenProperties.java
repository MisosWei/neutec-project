package com.neutec.blog.admin.config;

import java.time.Duration;
import lombok.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Refresh Token 設定（{@code app.refresh-token.*}），不符合限制時啟動失敗。 */
@Value
@ConfigurationProperties("app.refresh-token")
public class RefreshTokenProperties {

    /** 從登入起算的有效時間，至少 1 秒。 */
    Duration expiration;

    /** Token 使用後仍可再次換發的時間，不可為負數。 */
    Duration reuseGrace;

    /** cookie 是否只透過 HTTPS 傳送。 */
    boolean cookieSecure;

    public RefreshTokenProperties(Duration expiration, Duration reuseGrace, boolean cookieSecure) {
        if (expiration == null || expiration.toSeconds() < 1) {
            throw new IllegalArgumentException(
                    "app.refresh-token.expiration must be at least 1 second");
        }
        if (reuseGrace == null || reuseGrace.isNegative()) {
            throw new IllegalArgumentException(
                    "app.refresh-token.reuse-grace must not be negative");
        }
        this.expiration = expiration;
        this.reuseGrace = reuseGrace;
        this.cookieSecure = cookieSecure;
    }
}
