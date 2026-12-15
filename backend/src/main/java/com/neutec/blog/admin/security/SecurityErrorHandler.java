package com.neutec.blog.admin.security;

import com.neutec.blog.admin.enums.ErrorCode;
import com.neutec.blog.admin.exception.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.jwt.JwtValidationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * Spring Security 的 401 / 403 處理，由 {@code GlobalExceptionHandler} 產生 ProblemDetail。
 *
 * <p>Token 過期為 {@link ErrorCode#TOKEN_EXPIRED}，其他驗證失敗為 {@link ErrorCode#UNAUTHENTICATED}，
 * 權限不足為 {@link ErrorCode#FORBIDDEN}。
 */
@Component
public class SecurityErrorHandler implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final HandlerExceptionResolver resolver;

    public SecurityErrorHandler(
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver) {
        this.resolver = resolver;
    }

    /**
     * 未登入或 Token 無效：回傳 401。
     *
     * @param request HTTP 請求
     * @param response HTTP 回應
     * @param ex 例外
     */
    @Override
    public void commence(
            @NonNull HttpServletRequest request,
            HttpServletResponse response,
            @NonNull AuthenticationException ex) {
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        resolve(
                request,
                response,
                isExpired(ex) ? ErrorCode.TOKEN_EXPIRED : ErrorCode.UNAUTHENTICATED);
    }

    /**
     * 權限不足：回傳 403。
     *
     * @param request HTTP 請求
     * @param response HTTP 回應
     * @param ex 例外
     */
    @Override
    public void handle(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull AccessDeniedException ex) {
        resolve(request, response, ErrorCode.FORBIDDEN);
    }

    /**
     * 以指定的錯誤代碼產生回應。
     *
     * @param request HTTP 請求
     * @param response HTTP 回應
     * @param code 錯誤代碼
     */
    private void resolve(HttpServletRequest request, HttpServletResponse response, ErrorCode code) {
        resolver.resolveException(request, response, null, new BusinessException(code));
    }

    /**
     * 判斷驗證失敗的原因是否為 Token 過期。
     *
     * @param ex 例外
     * @return 是否過期
     */
    private static boolean isExpired(AuthenticationException ex) {
        return ex.getCause() instanceof JwtValidationException e
                && e.getErrors().stream()
                        .anyMatch(error ->
                                JwtExpiryValidator.TOKEN_EXPIRED.equals(error.getErrorCode()));
    }
}
