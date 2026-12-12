package com.neutec.blog.admin.controller.auth;

import com.neutec.blog.admin.dto.auth.LoginRequestDto;
import com.neutec.blog.admin.dto.auth.LoginResponseDto;
import com.neutec.blog.admin.service.auth.IAuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@Tag(name = "Auth", description = "認證")
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final IAuthService authService;

    /**
     * 登入，成功時記錄使用者 ID 與來源 IP。
     *
     * @param request 帳號與密碼
     * @param httpRequest HTTP 請求
     * @return Token 與使用者資料
     */
    @Operation(operationId = "login", summary = "登入")
    @SecurityRequirements
    @PostMapping("/login")
    public LoginResponseDto login(@Valid @RequestBody LoginRequestDto request, HttpServletRequest httpRequest) {
        LoginResponseDto response = authService.login(request);
        log.info("Login succeeded: userId={} ip={}", response.getUser().getId(), httpRequest.getRemoteAddr());
        return response;
    }
}
