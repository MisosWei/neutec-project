package com.neutec.blog.admin.util;

import java.util.List;

/** 文字輸入值的處理。 */
public final class TextUtils {

    private TextUtils() {}

    /**
     * 去除頭尾空白。
     *
     * @param value 原始文字
     * @return 處理後的文字；傳入 {@code null} 時回傳 {@code null}
     */
    public static String strip(String value) {
        return value == null ? null : value.strip();
    }

    /**
     * 去除每個項目的頭尾空白；{@code null} 時回傳空清單。
     *
     * @param values 原始文字清單
     * @return 處理後的清單
     */
    public static List<String> stripAll(List<String> values) {
        return values == null ? List.of() : values.stream().map(TextUtils::strip).toList();
    }

    /**
     * 逐字轉為小寫，結果與 PostgreSQL 的 {@code lower()} 一致。
     *
     * @param value 原始文字
     * @return 小寫文字
     */
    public static String toLowerCase(String value) {
        return value.codePoints()
                .map(Character::toLowerCase)
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
                .toString();
    }
}
