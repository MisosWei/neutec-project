package com.neutec.blog.admin.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.ToString;
import lombok.Value;

/** 登入請求。 */
@Value
public class LoginRequestDto {

    @NotBlank(message = "{auth.email.notBlank}")
    @Email(message = "{auth.email.format}")
    @Size(max = 255, message = "{auth.email.size}")
    String email;

    @ToString.Exclude
    @NotBlank(message = "{auth.password.notBlank}")
    String password;
}
