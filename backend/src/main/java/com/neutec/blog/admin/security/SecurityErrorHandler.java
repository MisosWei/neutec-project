package com.neutec.blog.admin.security;

import com.neutec.blog.admin.exception.BusinessException;
import com.neutec.blog.admin.exception.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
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

    public SecurityErrorHandler(@Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver) {
        this.resolver = resolver;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException ex) {
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        resolve(request, response, isExpired(ex) ? ErrorCode.TOKEN_EXPIRED : ErrorCode.UNAUTHENTICATED);
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException ex) {
        resolve(request, response, ErrorCode.FORBIDDEN);
    }

    private void resolve(HttpServletRequest request, HttpServletResponse response, ErrorCode code) {
        resolver.resolveException(request, response, null, new BusinessException(code));
    }

    private static boolean isExpired(AuthenticationException ex) {
        return ex.getCause() instanceof JwtValidationException e
                && e.getErrors().stream()
                        .anyMatch(error -> JwtExpiryValidator.TOKEN_EXPIRED.equals(error.getErrorCode()));
    }
}
