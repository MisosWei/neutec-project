package com.neutec.blog.admin.dto.auth;

import com.neutec.blog.admin.enums.UserRole;
import lombok.Value;

/** 登入回應中的使用者資料。 */
@Value
public class LoginUserDto {

    Long id;
    String email;
    String displayName;
    UserRole role;
}
