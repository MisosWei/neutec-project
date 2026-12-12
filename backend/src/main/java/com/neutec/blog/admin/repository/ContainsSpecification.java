package com.neutec.blog.admin.repository;

import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

/** 文字欄位的模糊搜尋條件。 */
public final class ContainsSpecification {

    private static final char ESCAPE = '\\';

    private ContainsSpecification() {}

    /**
     * 欄位包含關鍵字（不分大小寫），{@code %} 與 {@code _} 視為一般文字；關鍵字為空時不篩選。
     *
     * @param <T> Entity 型別
     * @param field Entity 的欄位名稱
     * @param keyword 關鍵字
     * @return 搜尋條件
     */
    public static <T> Specification<T> contains(String field, String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return Specification.unrestricted();
        }
        String pattern = "%" + escape(keyword.toLowerCase(Locale.ROOT)) + "%";
        return (root, query, cb) -> cb.like(cb.lower(root.get(field)), pattern, ESCAPE);
    }

    /**
     * 將 {@code LIKE} 的萬用字元轉為一般文字。
     *
     * @param value 關鍵字
     * @return 跳脫後的關鍵字
     */
    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
