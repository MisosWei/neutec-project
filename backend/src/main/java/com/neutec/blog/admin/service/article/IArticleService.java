package com.neutec.blog.admin.service.article;

import com.neutec.blog.admin.dto.article.ArticleCreateRequestDto;
import com.neutec.blog.admin.dto.article.ArticleDetailDto;
import com.neutec.blog.admin.dto.article.ArticleListItemDto;
import com.neutec.blog.admin.dto.article.ArticleSearchRequestDto;
import com.neutec.blog.admin.dto.article.ArticleUpdateRequestDto;
import com.neutec.blog.admin.dto.common.PageResponseDto;
import com.neutec.blog.admin.exception.BusinessException;

public interface IArticleService {

    /**
     * 依標題、狀態與建立日期搜尋文章，由新到舊排序。
     *
     * @param request 搜尋與分頁條件
     * @return 文章列表
     */
    PageResponseDto<ArticleListItemDto> search(ArticleSearchRequestDto request);

    /**
     * 取得文章詳細資料；不存在時拋出 {@code ARTICLE_NOT_FOUND}。
     *
     * @param id 文章 ID
     * @return 文章詳細資料
     * @throws BusinessException 文章不存在
     */
    ArticleDetailDto get(long id);

    /**
     * 新增文章，作者為 {@code userId}。
     *
     * @param request 文章內容
     * @param userId 目前登入者的使用者 ID
     * @return 新增的文章
     * @throws BusinessException 使用者不存在
     */
    ArticleDetailDto create(ArticleCreateRequestDto request, long userId);

    /**
     * 編輯文章；僅限作者本人或 ADMIN，且版本須與目前相同。
     *
     * @param id 文章 ID
     * @param request 修改後的內容與版本號
     * @param userId 目前登入者的使用者 ID
     * @return 更新後的文章
     * @throws BusinessException 文章不存在、沒有權限，或版本不同
     */
    ArticleDetailDto update(long id, ArticleUpdateRequestDto request, long userId);

    /**
     * 刪除文章；僅限作者本人或 ADMIN。
     *
     * @param id 文章 ID
     * @param userId 目前登入者的使用者 ID
     * @throws BusinessException 文章不存在，或沒有權限
     */
    void delete(long id, long userId);
}
