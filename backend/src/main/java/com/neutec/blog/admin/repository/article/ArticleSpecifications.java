package com.neutec.blog.admin.repository.article;

import com.neutec.blog.admin.entity.article.Article;
import com.neutec.blog.admin.enums.ArticleStatus;
import com.neutec.blog.admin.repository.ContainsSpecification;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.data.jpa.domain.Specification;

/** 文章的查詢條件，條件值為空時不篩選。 */
public final class ArticleSpecifications {

    private ArticleSpecifications() {}

    /**
     * 標題包含關鍵字（不分大小寫）。
     *
     * @param keyword 關鍵字
     * @return 查詢條件
     */
    public static Specification<Article> titleContains(String keyword) {
        return ContainsSpecification.contains("title", keyword);
    }

    /**
     * 符合發佈狀態。
     *
     * @param status 發佈狀態
     * @return 查詢條件
     */
    public static Specification<Article> hasStatus(ArticleStatus status) {
        return status == null
                ? Specification.unrestricted()
                : (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    /**
     * 建立日期在起始日之後（含當天）。
     *
     * @param date 起始日
     * @param zone 日期所屬的時區
     * @return 查詢條件
     */
    public static Specification<Article> createdFrom(LocalDate date, ZoneId zone) {
        if (date == null) {
            return Specification.unrestricted();
        }
        Instant start = date.atStartOfDay(zone).toInstant();
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("createDatetime"), start);
    }

    /**
     * 建立日期在結束日之前（含當天）。
     *
     * @param date 結束日
     * @param zone 日期所屬的時區
     * @return 查詢條件
     */
    public static Specification<Article> createdTo(LocalDate date, ZoneId zone) {
        if (date == null) {
            return Specification.unrestricted();
        }
        Instant nextDayStart = date.plusDays(1).atStartOfDay(zone).toInstant();
        return (root, query, cb) -> cb.lessThan(root.get("createDatetime"), nextDayStart);
    }
}
