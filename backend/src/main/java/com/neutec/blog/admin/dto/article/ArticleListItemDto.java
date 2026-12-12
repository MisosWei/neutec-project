package com.neutec.blog.admin.dto.article;

import com.neutec.blog.admin.enums.ArticleStatus;
import java.time.Instant;
import lombok.Value;

/** 文章列表的單筆資料。 */
@Value
public class ArticleListItemDto {

    Long id;
    String title;
    ArticleStatus status;
    AuthorSummaryDto author;
    Instant createDatetime;
}
