package com.neutec.blog.admin.exception;

import lombok.Value;

/** ProblemDetail {@code errors} 清單中的單一欄位錯誤。 */
@Value
public class FieldErrorItem {

    /** 欄位路徑，如 {@code title}、{@code tags[2]}。 */
    String field;

    /** 錯誤訊息。 */
    String message;
}
