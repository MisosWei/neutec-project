package com.neutec.blog.admin.dto.article;

import lombok.Value;

/** 文章作者。 */
@Value
public class AuthorSummaryDto {

    Long id;
    String displayName;
}
