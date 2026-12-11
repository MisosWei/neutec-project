package com.neutec.blog.admin.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 登入請求。 */
public record LoginRequest(
        @NotBlank(message = "{auth.email.notBlank}")
                @Email(message = "{auth.email.format}")
                @Size(max = 255, message = "{auth.email.size}")
                String email,
        @NotBlank(message = "{auth.password.notBlank}") String password) {

    /** 不輸出密碼。 */
    @Override
    public String toString() {
        return "LoginRequest[email=" + email + "]";
    }
}
