package com.neutec.blog.admin.exception;

/**
 * ProblemDetail {@code errors} 清單中的單一欄位錯誤。
 *
 * @param field 欄位路徑，如 {@code title}、{@code tags[2]}
 * @param message 錯誤訊息
 */
public record FieldErrorItem(String field, String message) {}
