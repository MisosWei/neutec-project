package com.neutec.blog.admin.dto.auth;

import lombok.Value;

/** 登入與換發的結果。 */
@Value
public class AuthResultDto {

    /** 回應內容。 */
    LoginResponseDto response;

    /** 寫入 cookie 的 Refresh Token。 */
    RefreshTokenDto refreshToken;
}
