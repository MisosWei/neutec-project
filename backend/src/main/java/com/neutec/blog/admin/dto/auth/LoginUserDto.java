package com.neutec.blog.admin.dto.auth;

import lombok.Value;

/** 登入回應中的使用者資料。 */
@Value
public class LoginUserDto {

    Long id;
    String email;
    String displayName;
}
