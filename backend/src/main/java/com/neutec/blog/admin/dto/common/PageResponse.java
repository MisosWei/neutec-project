package com.neutec.blog.admin.dto.common;

import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;

/**
 * 分頁回應，格式見 API.md「PageResponse」。
 *
 * @param items 當頁資料
 * @param page 目前頁碼（從 1 開始）
 * @param size 每頁筆數
 * @param totalElements 總筆數
 * @param totalPages 總頁數
 */
public record PageResponse<T>(List<T> items, int page, int size, long totalElements, int totalPages) {

    /** 由 Spring Data {@link Page}（頁碼從 0 開始）轉換。 */
    public static <T> PageResponse<T> of(Page<T> page) {
        return new PageResponse<>(
                page.getContent(), page.getNumber() + 1, page.getSize(), page.getTotalElements(), page.getTotalPages());
    }

    /** 由 Spring Data {@link Page} 轉換，並以 {@code mapper} 轉換每筆資料。 */
    public static <E, T> PageResponse<T> of(Page<E> page, Function<? super E, ? extends T> mapper) {
        return of(page.map(mapper));
    }
}
