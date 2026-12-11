package com.neutec.blog.admin.exception;

import com.neutec.blog.admin.filter.TraceIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.ElementKind;
import jakarta.validation.Path;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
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

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ProblemDetail> handleBusiness(BusinessException ex, HttpServletRequest request) {
        if (ex.getErrorCode() == ErrorCode.INVALID_CREDENTIALS) {
            log.warn("Login failed: ip={}", request.getRemoteAddr());
        }
        return respond(problem(ex.getErrorCode(), ex.getMessage(), request.getRequestURI()));
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<ProblemDetail> handleOptimisticLock(
            ObjectOptimisticLockingFailureException ex, HttpServletRequest request) {
        return respond(problem(ErrorCode.ARTICLE_VERSION_CONFLICT, request.getRequestURI()));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ProblemDetail> handleConstraintViolation(
            ConstraintViolationException ex, HttpServletRequest request) {
        List<FieldErrorItem> errors = ex.getConstraintViolations().stream()
                .map(v -> new FieldErrorItem(fieldPath(v.getPropertyPath()), v.getMessage()))
                .toList();
        return respond(validationProblem(errors, request.getRequestURI()));
    }

    /** 交由 Spring Security 的 ExceptionTranslationFilter 處理。 */
    @ExceptionHandler({AccessDeniedException.class, AuthenticationException.class})
    public void rethrowSecurityException(RuntimeException ex) {
        throw ex;
    }

    /** 未預期的例外：回傳 {@link ErrorCode#INTERNAL_ERROR}；用戶端已中斷連線時只寫 DEBUG log、不回傳內容。 */
    @ExceptionHandler(Exception.class)
    public @Nullable ResponseEntity<ProblemDetail> handleUnexpected(
            Exception ex, HttpServletRequest request, HttpServletResponse response) {
        if (DisconnectedClientHelper.isClientDisconnectedException(ex)) {
            log.debug("Client disconnected: {} {}", request.getMethod(), request.getRequestURI());
            return null;
        }
        if (response.isCommitted()) {
            log.error("Unexpected error after response committed: {} {}",
                    request.getMethod(), request.getRequestURI(), ex);
            return null;
        }
        return respond(internalError(ex, ErrorCode.INTERNAL_ERROR.getStatus(), request));
    }

    /** Spring MVC 內建例外的統一出口；回應已送出時不再寫入內容。 */
    @Override
    protected @Nullable ResponseEntity<Object> handleExceptionInternal(
            Exception ex, @Nullable Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {
        ServletWebRequest servletRequest = (ServletWebRequest) request;
        HttpServletResponse response = servletRequest.getResponse();
        if (response != null && response.isCommitted()) {
            HttpServletRequest httpRequest = servletRequest.getRequest();
            if (statusCode.is5xxServerError()) {
                log.error("Unexpected error after response committed: {} {}",
                        httpRequest.getMethod(), httpRequest.getRequestURI(), ex);
            } else {
                log.warn("Response already committed, ignoring: {} {} ({})",
                        httpRequest.getMethod(), httpRequest.getRequestURI(), ex.toString());
            }
            return null;
        }
        String path = servletRequest.getRequest().getRequestURI();
        ProblemDetail problem = statusCode.is5xxServerError()
                ? internalError(ex, statusCode, servletRequest.getRequest())
                : clientProblem(ex, statusCode, path);
        return ResponseEntity.status(problem.getStatus()).headers(headers).body(problem);
    }

    private static ProblemDetail clientProblem(Exception ex, HttpStatusCode statusCode, String path) {
        return switch (ex) {
            case MethodArgumentNotValidException e -> validationProblem(fieldErrors(e.getBindingResult()), path);
            case HandlerMethodValidationException e -> validationProblem(parameterErrors(e), path);
            case TypeMismatchException e -> validationProblem(
                    List.of(new FieldErrorItem(typeMismatchField(e), TYPE_MISMATCH_MESSAGE)), path);
            case HttpMessageNotReadableException e -> problem(ErrorCode.MALFORMED_REQUEST, path);
            case NoResourceFoundException e -> problem(ErrorCode.RESOURCE_NOT_FOUND, path);
            case HttpRequestMethodNotSupportedException e -> problem(ErrorCode.METHOD_NOT_ALLOWED, path);
            default -> problem(fallbackCode(statusCode), statusCode, path);
        };
    }

    private static ErrorCode fallbackCode(HttpStatusCode statusCode) {
        return switch (statusCode.value()) {
            case 404 -> ErrorCode.RESOURCE_NOT_FOUND;
            case 405 -> ErrorCode.METHOD_NOT_ALLOWED;
            default -> ErrorCode.MALFORMED_REQUEST;
        };
    }

    /** 寫入 ERROR log，回傳帶 {@code traceId} 的 {@link ErrorCode#INTERNAL_ERROR}（保留原狀態碼）。 */
    private static ProblemDetail internalError(Exception ex, HttpStatusCode statusCode, HttpServletRequest request) {
        log.error("Unexpected error: {} {}", request.getMethod(), request.getRequestURI(), ex);
        ProblemDetail problem = problem(ErrorCode.INTERNAL_ERROR, statusCode, request.getRequestURI());
        problem.setProperty("traceId", MDC.get(TraceIdFilter.MDC_KEY));
        return problem;
    }

    private static List<FieldErrorItem> fieldErrors(Errors source) {
        List<FieldErrorItem> errors = new ArrayList<>();
        for (FieldError error : source.getFieldErrors()) {
            String message = error.isBindingFailure() ? TYPE_MISMATCH_MESSAGE : error.getDefaultMessage();
            errors.add(new FieldErrorItem(error.getField(), message));
        }
        source.getGlobalErrors()
                .forEach(error -> errors.add(new FieldErrorItem(error.getObjectName(), error.getDefaultMessage())));
        return errors;
    }

    private static List<FieldErrorItem> parameterErrors(HandlerMethodValidationException ex) {
        List<FieldErrorItem> errors = new ArrayList<>();
        for (ParameterValidationResult result : ex.getParameterValidationResults()) {
            if (result instanceof ParameterErrors parameterErrors) {
                errors.addAll(fieldErrors(parameterErrors));
                continue;
            }
            String name = requestName(result.getMethodParameter());
            result.getResolvableErrors()
                    .forEach(error -> errors.add(new FieldErrorItem(name, error.getDefaultMessage())));
        }
        return errors;
    }

    /** 參數在請求中的名稱：優先使用 {@link RequestParam} / {@link PathVariable} 指定的名稱。 */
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

    private static String typeMismatchField(TypeMismatchException ex) {
        if (ex instanceof MethodArgumentTypeMismatchException e) {
            return e.getName();
        }
        return ex.getPropertyName();
    }

    /**
     * 將 Bean Validation 的路徑轉為欄位路徑：略過方法與參數節點、保留巢狀屬性與索引。
     *
     * <p>例如 {@code create.arg0.tags[0].<list element>} → {@code tags[0]}、{@code inner.name} → {@code inner.name}；
     * 驗證對象為參數本身時回傳參數名稱。
     */
    static String fieldPath(Path path) {
        StringBuilder field = new StringBuilder();
        String parameterName = null;
        for (Path.Node node : path) {
            ElementKind kind = node.getKind();
            if (kind == ElementKind.PARAMETER) {
                parameterName = node.getName();
                continue;
            }
            if (kind == ElementKind.METHOD
                    || kind == ElementKind.CONSTRUCTOR
                    || kind == ElementKind.CROSS_PARAMETER
                    || kind == ElementKind.RETURN_VALUE) {
                continue;
            }
            if (node.isInIterable()) {
                if (field.isEmpty() && parameterName != null) {
                    field.append(parameterName);
                }
                field.append('[').append(node.getIndex() != null ? node.getIndex() : node.getKey()).append(']');
            }
            if (kind == ElementKind.CONTAINER_ELEMENT || kind == ElementKind.BEAN || node.getName() == null) {
                continue;
            }
            if (!field.isEmpty()) {
                field.append('.');
            }
            field.append(node.getName());
        }
        if (field.isEmpty() && parameterName != null) {
            return parameterName;
        }
        return field.toString();
    }

    private static ProblemDetail validationProblem(List<FieldErrorItem> errors, String path) {
        ProblemDetail problem = problem(ErrorCode.VALIDATION_FAILED, path);
        problem.setProperty("errors", errors);
        return problem;
    }

    private static ProblemDetail problem(ErrorCode code, String path) {
        return problem(code, code.getDefaultMessage(), path);
    }

    private static ProblemDetail problem(ErrorCode code, HttpStatusCode status, String path) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, code.getDefaultMessage());
        problem.setType(BLANK_TYPE);
        problem.setInstance(URI.create(path));
        problem.setProperty("code", code.name());
        return problem;
    }

    private static ProblemDetail problem(ErrorCode code, String detail, String path) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(code.getStatus(), detail);
        problem.setType(BLANK_TYPE);
        problem.setInstance(URI.create(path));
        problem.setProperty("code", code.name());
        return problem;
    }

    private static ResponseEntity<ProblemDetail> respond(ProblemDetail problem) {
        return ResponseEntity.status(problem.getStatus()).body(problem);
    }
}
