package com.neutec.blog.admin.dto.article;

import static com.neutec.blog.admin.util.TextUtils.strip;
import static com.neutec.blog.admin.util.TextUtils.stripAll;

import com.neutec.blog.admin.enums.ArticleStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Value;

/** 新增文章的請求。標題與標籤會去除頭尾空白。 */
@Value
public class ArticleCreateRequestDto {

    @NotBlank(message = "{article.title.notBlank}")
    @Size(max = 100, message = "{article.title.size}")
    String title;

    @NotBlank(message = "{article.content.notBlank}")
    @Size(max = 10_000, message = "{article.content.size}")
    String content;

    @Size(max = 10, message = "{article.tags.size}")
    List<
                    @NotBlank(message = "{article.tag.notBlank}")
                    @Size(max = 50, message = "{article.tag.size}") String>
            tags;

    @NotNull(message = "{article.status.notNull}")
    ArticleStatus status;

    public ArticleCreateRequestDto(
            String title, String content, List<String> tags, ArticleStatus status) {
        this.title = strip(title);
        this.content = content;
        this.tags = stripAll(tags);
        this.status = status;
    }
}
