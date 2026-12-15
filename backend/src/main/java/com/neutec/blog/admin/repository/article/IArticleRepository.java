package com.neutec.blog.admin.repository.article;

import com.neutec.blog.admin.entity.article.Article;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface IArticleRepository
        extends JpaRepository<Article, Long>, JpaSpecificationExecutor<Article> {

    /**
     * 一併取回作者。
     *
     * @param spec 篩選條件
     * @param pageable 分頁與排序條件
     * @return 分頁的文章
     */
    @Override
    @EntityGraph(attributePaths = "author")
    Page<Article> findAll(Specification<Article> spec, Pageable pageable);

    /**
     * 一併取回作者與標籤。
     *
     * @param id 文章 ID
     * @return 文章；不存在時為空
     */
    @EntityGraph(attributePaths = {"author", "tags"})
    Optional<Article> findWithAuthorAndTagsById(Long id);

    /**
     * 鎖定該筆資料至交易結束。
     *
     * @param id 文章 ID
     * @return 文章；不存在時為空
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Article a where a.id = :id")
    Optional<Article> findByIdForUpdate(@Param("id") Long id);
}
