package com.neutec.blog.admin.dto.common;

import java.util.List;
import java.util.function.Function;
import lombok.Value;
import org.springframework.data.domain.Page;

/** 分頁回應，格式見 API.md「PageResponse」。 */
@Value
public class PageResponseDto<T> {

    /** 當頁資料。 */
    List<T> items;

    /** 目前頁碼，從 1 開始。 */
    int page;

    /** 每頁筆數。 */
    int size;

    /** 總筆數。 */
    long totalElements;

    /** 總頁數。 */
    int totalPages;

    /**
     * 由 Spring Data {@link Page}（頁碼從 0 開始）轉換。
     *
     * @param <T> 資料型別
     * @param page 查詢結果
     * @return 分頁回應
     */
    public static <T> PageResponseDto<T> of(Page<T> page) {
        return new PageResponseDto<>(
                page.getContent(),
                page.getNumber() + 1,
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages());
    }

    /**
     * 由 Spring Data {@link Page} 轉換，並以 {@code mapper} 轉換每筆資料。
     *
     * @param <E> 轉換前的資料型別
     * @param <T> 轉換後的資料型別
     * @param page 查詢結果
     * @param mapper 單筆資料的轉換方式
     * @return 分頁回應
     */
    public static <E, T> PageResponseDto<T> of(
            Page<E> page, Function<? super E, ? extends T> mapper) {
        return of(page.map(mapper));
    }
}
