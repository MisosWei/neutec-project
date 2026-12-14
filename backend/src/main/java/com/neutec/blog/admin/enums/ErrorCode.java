package com.neutec.blog.admin.enums;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * 錯誤代碼與對應的 HTTP 狀態碼、預設訊息。
 *
 * <p>代碼清單須與 API.md「錯誤代碼」一致。
 */
@Getter
public enum ErrorCode {
    VALIDATION_FAILED(HttpStatus.BAD_REQUEST, "輸入資料驗證失敗"),
    MALFORMED_REQUEST(HttpStatus.BAD_REQUEST, "請求格式錯誤"),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "帳號或密碼錯誤"),
    UNAUTHENTICATED(HttpStatus.UNAUTHORIZED, "請先登入"),
    TOKEN_EXPIRED(HttpStatus.UNAUTHORIZED, "登入已逾時，請重新登入"),
    REFRESH_TOKEN_INVALID(HttpStatus.UNAUTHORIZED, "登入已逾時，請重新登入"),
    FORBIDDEN(HttpStatus.FORBIDDEN, "沒有權限執行此操作"),
    ARTICLE_FORBIDDEN(HttpStatus.FORBIDDEN, "沒有權限操作此文章"),
    ARTICLE_NOT_FOUND(HttpStatus.NOT_FOUND, "文章不存在或已被刪除"),
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "找不到指定的資源"),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "不支援的請求方法"),
    ARTICLE_VERSION_CONFLICT(HttpStatus.CONFLICT, "文章已被其他人修改，請重新載入"),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "系統發生錯誤，請稍後再試");

    private final HttpStatus status;
    private final String defaultMessage;

    ErrorCode(HttpStatus status, String defaultMessage) {
        this.status = status;
        this.defaultMessage = defaultMessage;
    }
}
