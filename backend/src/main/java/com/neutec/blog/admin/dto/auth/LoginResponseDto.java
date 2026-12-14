package com.neutec.blog.admin.dto.auth;

import lombok.ToString;
import lombok.Value;

/** 登入與換發的回應。 */
@Value
public class LoginResponseDto {

    /** JWT。 */
    @ToString.Exclude
    String accessToken;

    /** 固定為 {@code Bearer}。 */
    String tokenType;

    /** Token 有效秒數。 */
    long expiresIn;

    LoginUserDto user;
}
