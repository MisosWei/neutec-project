package com.neutec.blog.admin.dto.article;

import com.neutec.blog.admin.enums.ArticleStatus;
import java.time.Instant;
import java.util.List;
import lombok.Value;

/** 文章詳細資料。 */
@Value
public class ArticleDetailDto {

    Long id;
    String title;
    String content;
    ArticleStatus status;

    /** 標籤名稱，依名稱排序。 */
    List<String> tags;

    AuthorSummaryDto author;

    /** 樂觀鎖版本號，編輯時須帶回。 */
    Long version;

    Instant createDatetime;
    Instant updateDatetime;
}
