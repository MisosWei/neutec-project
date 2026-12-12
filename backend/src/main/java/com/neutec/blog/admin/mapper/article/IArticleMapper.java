package com.neutec.blog.admin.mapper.article;

import com.neutec.blog.admin.dto.article.ArticleDetailDto;
import com.neutec.blog.admin.dto.article.ArticleListItemDto;
import com.neutec.blog.admin.entity.article.Article;
import com.neutec.blog.admin.entity.tag.Tag;
import java.util.List;
import java.util.Set;
import org.mapstruct.Mapper;

@Mapper
public interface IArticleMapper {

    /**
     * 轉換為文章列表的單筆資料。
     *
     * @param article 文章
     * @return 文章列表的單筆資料
     */
    ArticleListItemDto toListItem(Article article);

    /**
     * 轉換為文章詳細資料。
     *
     * @param article 文章
     * @return 文章詳細資料
     */
    ArticleDetailDto toDetail(Article article);

    /**
     * 標籤名稱，依名稱排序（不分大小寫）。
     *
     * @param tags 標籤
     * @return 標籤名稱
     */
    default List<String> toTagNames(Set<Tag> tags) {
        return tags.stream().map(Tag::getName).sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }
}
