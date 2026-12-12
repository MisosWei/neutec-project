package com.neutec.blog.admin.dto.article;

import static com.neutec.blog.admin.util.TextUtils.strip;

import com.neutec.blog.admin.enums.ArticleStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import lombok.Value;
import org.springframework.format.annotation.DateTimeFormat;

/** 文章列表的查詢參數。 */
@Value
public class ArticleSearchRequestDto {

    /** 標題關鍵字，空值代表不篩選。 */
    @Size(max = 100, message = "{query.keyword.size}")
    String keyword;

    /** 發佈狀態，空值代表不篩選。 */
    ArticleStatus status;

    /** 建立日期的起始日（含），空值代表不限制。 */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    LocalDate createdFrom;

    /** 建立日期的結束日（含），空值代表不限制。 */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    LocalDate createdTo;

    /** 建立日期所屬的時區。 */
    @Schema(type = "string", defaultValue = "UTC", example = "Asia/Taipei")
    ZoneId timeZone;

    /** 頁碼，從 1 開始。 */
    @Schema(defaultValue = "1")
    @Min(value = 1, message = "{query.page.min}")
    @Max(value = 1_000_000, message = "{query.page.max}")
    Integer page;

    /** 每頁筆數。 */
    @Schema(defaultValue = "10")
    @Min(value = 1, message = "{query.size.min}")
    @Max(value = 100, message = "{query.size.max}")
    Integer size;

    public ArticleSearchRequestDto(
            String keyword,
            ArticleStatus status,
            LocalDate createdFrom,
            LocalDate createdTo,
            ZoneId timeZone,
            Integer page,
            Integer size) {
        this.keyword = strip(keyword);
        this.status = status;
        this.createdFrom = createdFrom;
        this.createdTo = createdTo;
        this.timeZone = timeZone == null ? ZoneOffset.UTC : timeZone;
        this.page = page == null ? 1 : page;
        this.size = size == null ? 10 : size;
    }
}
