package com.neutec.blog.admin.dto.auth;

import java.time.Instant;
import lombok.ToString;
import lombok.Value;

/** 簽發的 Refresh Token。 */
@Value
public class RefreshTokenDto {

    long userId;

    /** Token 原始值，只用於寫入 cookie。 */
    @ToString.Exclude
    String value;

    Instant expireDatetime;
}
