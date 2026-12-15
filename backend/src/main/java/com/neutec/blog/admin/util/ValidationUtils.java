package com.neutec.blog.admin.util;

import jakarta.validation.ElementKind;
import jakarta.validation.Path;

/** 資料驗證的共用處理。 */
public final class ValidationUtils {

    private ValidationUtils() {}

    /**
     * 將 Bean Validation 的路徑轉為欄位路徑：略過方法與參數節點、保留巢狀屬性與索引。
     *
     * <p>例如 {@code create.arg0.tags[0].<list element>} → {@code tags[0]}、{@code inner.name} → {@code inner.name}；
     * 驗證對象為參數本身時回傳參數名稱。
     *
     * @param path Bean Validation 的路徑
     * @return 欄位路徑
     */
    public static String toFieldPath(Path path) {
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
                field.append('[')
                        .append(node.getIndex() != null ? node.getIndex() : node.getKey())
                        .append(']');
            }
            if (kind == ElementKind.CONTAINER_ELEMENT
                    || kind == ElementKind.BEAN
                    || node.getName() == null) {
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
}
