package com.neutec.blog.admin.dto.tag;

import static com.neutec.blog.admin.util.TextUtils.strip;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Value;

/** 標籤的查詢參數。 */
@Value
public class TagSearchRequestDto {

    /** 名稱關鍵字，空值代表不篩選。 */
    String keyword;

    /** 最多回傳筆數。 */
    @Schema(defaultValue = "10")
    @Min(value = 1, message = "{query.limit.min}")
    @Max(value = 50, message = "{query.limit.max}")
    Integer limit;

    public TagSearchRequestDto(String keyword, Integer limit) {
        this.keyword = strip(keyword);
        this.limit = limit == null ? 10 : limit;
    }
}
