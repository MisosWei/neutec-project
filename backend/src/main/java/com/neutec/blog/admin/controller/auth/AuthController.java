package com.neutec.blog.admin.controller.auth;

import com.neutec.blog.admin.dto.auth.AuthResultDto;
import com.neutec.blog.admin.dto.auth.LoginRequestDto;
import com.neutec.blog.admin.dto.auth.LoginResponseDto;
import com.neutec.blog.admin.exception.BusinessException;
import com.neutec.blog.admin.security.RefreshTokenCookie;
import com.neutec.blog.admin.service.auth.IAuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@Tag(name = "Auth", description = "認證")
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final IAuthService authService;
    private final RefreshTokenCookie refreshTokenCookie;

    /**
     * 登入，成功時寫入 Refresh Token cookie，並記錄使用者 ID 與來源 IP。
     *
     * @param request 帳號與密碼
     * @param refreshToken cookie 中原本的 Refresh Token，可為空
     * @param httpRequest HTTP 請求
     * @param httpResponse HTTP 回應
     * @return Token 與使用者資料
     */
    @Operation(operationId = "login", summary = "登入")
    @SecurityRequirements
    @PostMapping("/login")
    public LoginResponseDto login(
            @Valid @RequestBody LoginRequestDto request,
            @Parameter(hidden = true) @CookieValue(name = RefreshTokenCookie.NAME, required = false)
                    String refreshToken,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        AuthResultDto result = authService.login(request, refreshToken);
        log.info(
                "Login succeeded: userId={} ip={}",
                result.getResponse().getUser().getId(),
                httpRequest.getRemoteAddr());
        return respond(result, httpResponse);
    }

    /**
     * 換發 Token，並更新 Refresh Token cookie。
     *
     * @param refreshToken cookie 中的 Refresh Token，可為空
     * @param httpResponse HTTP 回應
     * @return Token 與使用者資料
     * @throws BusinessException Refresh Token 無效，或使用者已刪除
     */
    @Operation(operationId = "refreshToken", summary = "換發 Token")
    @SecurityRequirements
    @PostMapping("/refresh")
    public LoginResponseDto refresh(
            @Parameter(hidden = true) @CookieValue(name = RefreshTokenCookie.NAME, required = false)
                    String refreshToken,
            HttpServletResponse httpResponse) {
        return respond(authService.refresh(refreshToken), httpResponse);
    }

    /**
     * 登出，並清除 Refresh Token cookie。
     *
     * @param refreshToken cookie 中的 Refresh Token，可為空
     * @param httpResponse HTTP 回應
     */
    @Operation(operationId = "logout", summary = "登出")
    @SecurityRequirements
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(
            @Parameter(hidden = true) @CookieValue(name = RefreshTokenCookie.NAME, required = false)
                    String refreshToken,
            HttpServletResponse httpResponse) {
        authService.logout(refreshToken);
        httpResponse.addHeader(HttpHeaders.SET_COOKIE, refreshTokenCookie.clear());
    }

    /**
     * 將 Refresh Token 寫入 cookie，並取得回應內容。
     *
     * @param result 登入或換發的結果
     * @param httpResponse HTTP 回應
     * @return 回應內容
     */
    private LoginResponseDto respond(AuthResultDto result, HttpServletResponse httpResponse) {
        httpResponse.addHeader(
                HttpHeaders.SET_COOKIE, refreshTokenCookie.create(result.getRefreshToken()));
        return result.getResponse();
    }
}
