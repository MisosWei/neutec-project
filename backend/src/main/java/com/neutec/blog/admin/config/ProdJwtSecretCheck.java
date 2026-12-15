package com.neutec.blog.admin.config;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** 在 {@code prod} 環境使用預設的 JWT 金鑰時，啟動失敗。 */
@Component
@Profile("prod")
public class ProdJwtSecretCheck {

    /** 所有預設金鑰皆含有的字串，須與根目錄 .env、application-local.yml 一致。 */
    private static final String DEFAULT_SECRET_MARKER = "change-me";

    public ProdJwtSecretCheck(JwtProperties properties) {
        if (properties.getSecret().contains(DEFAULT_SECRET_MARKER)) {
            throw new IllegalStateException(
                    "JWT_SECRET must not be a default secret in the prod profile");
        }
    }
}
