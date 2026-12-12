package com.neutec.blog.admin.exception;

import com.neutec.blog.admin.enums.ErrorCode;
import lombok.Getter;

/**
 * 業務錯誤，由 {@link GlobalExceptionHandler} 轉換為對應的 ProblemDetail。
 *
 * <p>未指定訊息時使用 {@link ErrorCode#getDefaultMessage()}。
 */
@Getter
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;

    public BusinessException(ErrorCode errorCode) {
        this(errorCode, errorCode.getDefaultMessage());
    }

    public BusinessException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }
}
