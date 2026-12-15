package com.neutec.blog.admin.exception;

import com.neutec.blog.admin.enums.ErrorCode;
import com.neutec.blog.admin.filter.TraceIdFilter;
import com.neutec.blog.admin.util.ValidationUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.ConstraintViolationException;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.slf4j.MDC;
import org.springframework.beans.TypeMismatchException;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.util.StringUtils;
import org.springframework.validation.Errors;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.util.DisconnectedClientHelper;

/**
 * 將所有例外轉換為 ProblemDetail（RFC 7807），格式見 API.md「錯誤格式」。
 *
 * <p>擴充欄位：{@code code}（{@link ErrorCode}）、{@code errors}（僅 {@link ErrorCode#VALIDATION_FAILED}）、
 * {@code traceId}（僅 {@link ErrorCode#INTERNAL_ERROR}）。所有 5xx 錯誤皆寫入 ERROR log。
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    static final String TYPE_MISMATCH_MESSAGE = "格式不正確";
    private static final URI BLANK_TYPE = URI.create("about:blank");

    /**
     * 業務錯誤：依 {@link ErrorCode} 回傳；登入失敗時記錄來源 IP。
     *
     * @param ex 例外
     * @param request HTTP 請求
     * @return ProblemDetail 回應
     */
    @ExceptionHandler(BusinessException.class)
    public ProblemDetail handleBusiness(BusinessException ex, HttpServletRequest request) {
        if (ex.getErrorCode() == ErrorCode.INVALID_CREDENTIALS) {
            log.warn("Login failed: ip={}", request.getRemoteAddr());
        }
        ErrorCode code = ex.getErrorCode();
        return problem(code, code.getStatus(), ex.getMessage(), request.getRequestURI());
    }

    /**
     * 樂觀鎖衝突：回傳 {@link ErrorCode#ARTICLE_VERSION_CONFLICT}。
     *
     * @param ex 例外
     * @param request HTTP 請求
     * @return ProblemDetail 回應
     */
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ProblemDetail handleOptimisticLock(
            ObjectOptimisticLockingFailureException ex, HttpServletRequest request) {
        return problem(ErrorCode.ARTICLE_VERSION_CONFLICT, request.getRequestURI());
    }

    /**
     * 方法參數驗證失敗：回傳 {@link ErrorCode#VALIDATION_FAILED} 與欄位錯誤。
     *
     * @param ex 例外
     * @param request HTTP 請求
     * @return ProblemDetail 回應
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ProblemDetail handleConstraintViolation(
            ConstraintViolationException ex, HttpServletRequest request) {
        List<FieldErrorItem> errors =
                ex.getConstraintViolations().stream()
                        .map(v ->
                                new FieldErrorItem(
                                        ValidationUtils.toFieldPath(v.getPropertyPath()),
                                        v.getMessage()))
                        .toList();
        return validationProblem(errors, request.getRequestURI());
    }

    /**
     * 交由 Spring Security 的 ExceptionTranslationFilter 處理。
     *
     * @param ex 例外
     */
    @ExceptionHandler({AccessDeniedException.class, AuthenticationException.class})
    public void rethrowSecurityException(RuntimeException ex) {
        throw ex;
    }

    /**
     * 未預期的例外：回傳 {@link ErrorCode#INTERNAL_ERROR}；用戶端已中斷連線時只寫 DEBUG log、不回傳內容。
     *
     * @param ex 例外
     * @param request HTTP 請求
     * @param response HTTP 回應
     * @return ProblemDetail 回應；無法寫入回應時為 {@code null}
     */
    @ExceptionHandler(Exception.class)
    public @Nullable ProblemDetail handleUnexpected(
            Exception ex, HttpServletRequest request, HttpServletResponse response) {
        if (DisconnectedClientHelper.isClientDisconnectedException(ex)) {
            log.debug("Client disconnected: {} {}", request.getMethod(), request.getRequestURI());
            return null;
        }
        if (response.isCommitted()) {
            log.error(
                    "Unexpected error after response committed: {} {}",
                    request.getMethod(),
                    request.getRequestURI(),
                    ex);
            return null;
        }
        return internalError(ex, ErrorCode.INTERNAL_ERROR.getStatus(), request);
    }

    /**
     * Spring MVC 內建例外的統一出口；回應已送出時不再寫入內容。
     *
     * @param ex 例外
     * @param body 預設的回應內容
     * @param headers 回應的 header
     * @param statusCode HTTP 狀態碼
     * @param request HTTP 請求
     * @return ProblemDetail 回應；回應已送出時為 {@code null}
     */
    @Override
    protected @Nullable ResponseEntity<Object> handleExceptionInternal(
            @NonNull Exception ex,
            @Nullable Object body,
            @NonNull HttpHeaders headers,
            @NonNull HttpStatusCode statusCode,
            @NonNull WebRequest request) {
        ServletWebRequest servletRequest = (ServletWebRequest) request;
        HttpServletResponse response = servletRequest.getResponse();
        if (response != null && response.isCommitted()) {
            HttpServletRequest httpRequest = servletRequest.getRequest();
            if (statusCode.is5xxServerError()) {
                log.error(
                        "Unexpected error after response committed: {} {}",
                        httpRequest.getMethod(),
                        httpRequest.getRequestURI(),
                        ex);
            } else {
                log.warn(
                        "Response already committed, ignoring: {} {} ({})",
                        httpRequest.getMethod(),
                        httpRequest.getRequestURI(),
                        ex.toString());
            }
            return null;
        }
        String path = servletRequest.getRequest().getRequestURI();
        ProblemDetail problem =
                statusCode.is5xxServerError()
                        ? internalError(ex, statusCode, servletRequest.getRequest())
                        : clientProblem(ex, statusCode, path);
        return ResponseEntity.status(problem.getStatus()).headers(headers).body(problem);
    }

    /**
     * 將 Spring MVC 的 4xx 例外轉換為錯誤內容。
     *
     * @param ex 例外
     * @param statusCode HTTP 狀態碼
     * @param path 請求路徑
     * @return 錯誤內容
     */
    private static ProblemDetail clientProblem(
            Exception ex, HttpStatusCode statusCode, String path) {
        return switch (ex) {
            case MethodArgumentNotValidException e ->
                    validationProblem(fieldErrors(e.getBindingResult()), path);
            case HandlerMethodValidationException e -> validationProblem(parameterErrors(e), path);
            case TypeMismatchException e ->
                    validationProblem(
                            List.of(
                                    new FieldErrorItem(
                                            typeMismatchField(e), TYPE_MISMATCH_MESSAGE)),
                            path);
            case HttpMessageNotReadableException e -> problem(ErrorCode.MALFORMED_REQUEST, path);
            case NoResourceFoundException e -> problem(ErrorCode.RESOURCE_NOT_FOUND, path);
            case HttpRequestMethodNotSupportedException e ->
                    problem(ErrorCode.METHOD_NOT_ALLOWED, path);
            default -> problem(fallbackCode(statusCode), statusCode, path);
        };
    }

    /**
     * 依狀態碼決定沒有個別處理的例外所使用的錯誤代碼。
     *
     * @param statusCode HTTP 狀態碼
     * @return 錯誤代碼
     */
    private static ErrorCode fallbackCode(HttpStatusCode statusCode) {
        return switch (statusCode.value()) {
            case 404 -> ErrorCode.RESOURCE_NOT_FOUND;
            case 405 -> ErrorCode.METHOD_NOT_ALLOWED;
            default -> ErrorCode.MALFORMED_REQUEST;
        };
    }

    /**
     * 寫入 ERROR log，回傳帶 {@code traceId} 的 {@link ErrorCode#INTERNAL_ERROR}（保留原狀態碼）。
     *
     * @param ex 例外
     * @param statusCode HTTP 狀態碼
     * @param request HTTP 請求
     * @return 錯誤內容
     */
    private static ProblemDetail internalError(
            Exception ex, HttpStatusCode statusCode, HttpServletRequest request) {
        log.error("Unexpected error: {} {}", request.getMethod(), request.getRequestURI(), ex);
        ProblemDetail problem =
                problem(ErrorCode.INTERNAL_ERROR, statusCode, request.getRequestURI());
        problem.setProperty("traceId", MDC.get(TraceIdFilter.MDC_KEY));
        return problem;
    }

    /**
     * 取出物件驗證的欄位錯誤；型別錯誤的訊息固定為 {@value #TYPE_MISMATCH_MESSAGE}。
     *
     * @param source 驗證結果
     * @return 欄位錯誤清單
     */
    private static List<FieldErrorItem> fieldErrors(Errors source) {
        List<FieldErrorItem> errors = new ArrayList<>();
        for (FieldError error : source.getFieldErrors()) {
            String message =
                    error.isBindingFailure() ? TYPE_MISMATCH_MESSAGE : error.getDefaultMessage();
            errors.add(new FieldErrorItem(error.getField(), message));
        }
        source.getGlobalErrors()
                .forEach(error ->
                        errors.add(
                                new FieldErrorItem(
                                        error.getObjectName(), error.getDefaultMessage())));
        return errors;
    }

    /**
     * 取出方法參數驗證的欄位錯誤。
     *
     * @param ex 例外
     * @return 欄位錯誤清單
     */
    private static List<FieldErrorItem> parameterErrors(HandlerMethodValidationException ex) {
        List<FieldErrorItem> errors = new ArrayList<>();
        for (ParameterValidationResult result : ex.getParameterValidationResults()) {
            if (result instanceof ParameterErrors parameterErrors) {
                errors.addAll(fieldErrors(parameterErrors));
                continue;
            }
            String name = requestName(result.getMethodParameter());
            result.getResolvableErrors()
                    .forEach(error ->
                            errors.add(new FieldErrorItem(name, error.getDefaultMessage())));
        }
        return errors;
    }

    /**
     * 參數在請求中的名稱：優先使用 {@link RequestParam} / {@link PathVariable} 指定的名稱。
     *
     * @param parameter 方法參數
     * @return 請求中的名稱
     */
    private static String requestName(MethodParameter parameter) {
        RequestParam requestParam = parameter.getParameterAnnotation(RequestParam.class);
        if (requestParam != null && StringUtils.hasText(requestParam.name())) {
            return requestParam.name();
        }
        PathVariable pathVariable = parameter.getParameterAnnotation(PathVariable.class);
        if (pathVariable != null && StringUtils.hasText(pathVariable.name())) {
            return pathVariable.name();
        }
        return parameter.getParameterName();
    }

    /**
     * 取得型別錯誤的欄位名稱。
     *
     * @param ex 例外
     * @return 欄位名稱
     */
    private static String typeMismatchField(TypeMismatchException ex) {
        if (ex instanceof MethodArgumentTypeMismatchException e) {
            return e.getName();
        }
        return ex.getPropertyName();
    }

    /**
     * 建立 {@link ErrorCode#VALIDATION_FAILED} 的錯誤內容。
     *
     * @param errors 欄位錯誤清單
     * @param path 請求路徑
     * @return 錯誤內容
     */
    private static ProblemDetail validationProblem(List<FieldErrorItem> errors, String path) {
        ProblemDetail problem = problem(ErrorCode.VALIDATION_FAILED, path);
        problem.setProperty("errors", errors);
        return problem;
    }

    /**
     * 建立錯誤內容，使用錯誤代碼的預設狀態碼與訊息。
     *
     * @param code 錯誤代碼
     * @param path 請求路徑
     * @return 錯誤內容
     */
    private static ProblemDetail problem(ErrorCode code, String path) {
        return problem(code, code.getStatus(), path);
    }

    /**
     * 建立錯誤內容，使用錯誤代碼的預設訊息。
     *
     * @param code 錯誤代碼
     * @param status HTTP 狀態碼
     * @param path 請求路徑
     * @return 錯誤內容
     */
    private static ProblemDetail problem(ErrorCode code, HttpStatusCode status, String path) {
        return problem(code, status, code.getDefaultMessage(), path);
    }

    /**
     * 建立錯誤內容。
     *
     * @param code 錯誤代碼
     * @param status HTTP 狀態碼
     * @param detail 錯誤訊息
     * @param path 請求路徑
     * @return 錯誤內容
     */
    private static ProblemDetail problem(
            ErrorCode code, HttpStatusCode status, String detail, String path) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(BLANK_TYPE);
        problem.setInstance(URI.create(path));
        problem.setProperty("code", code.name());
        return problem;
    }
}
