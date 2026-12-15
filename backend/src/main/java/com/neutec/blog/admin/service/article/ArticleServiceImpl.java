package com.neutec.blog.admin.service.article;

import com.neutec.blog.admin.dto.article.ArticleCreateRequestDto;
import com.neutec.blog.admin.dto.article.ArticleDetailDto;
import com.neutec.blog.admin.dto.article.ArticleListItemDto;
import com.neutec.blog.admin.dto.article.ArticleSearchRequestDto;
import com.neutec.blog.admin.dto.article.ArticleUpdateRequestDto;
import com.neutec.blog.admin.dto.common.PageResponseDto;
import com.neutec.blog.admin.entity.article.Article;
import com.neutec.blog.admin.entity.tag.Tag;
import com.neutec.blog.admin.entity.user.User;
import com.neutec.blog.admin.enums.ErrorCode;
import com.neutec.blog.admin.enums.UserRole;
import com.neutec.blog.admin.exception.BusinessException;
import com.neutec.blog.admin.mapper.article.IArticleMapper;
import com.neutec.blog.admin.repository.article.ArticleSpecifications;
import com.neutec.blog.admin.repository.article.IArticleRepository;
import com.neutec.blog.admin.repository.user.IUserRepository;
import com.neutec.blog.admin.service.tag.ITagService;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ArticleServiceImpl implements IArticleService {

    private static final Sort NEWEST_FIRST =
            Sort.by(Sort.Order.desc("createDatetime"), Sort.Order.desc("id"));

    private final IArticleRepository articleRepository;
    private final IUserRepository userRepository;
    private final ITagService tagService;
    private final IArticleMapper articleMapper;

    /**
     * 依標題、狀態與建立日期篩選，並依建立時間由新到舊排序。
     *
     * @param request 搜尋與分頁條件
     * @return 文章列表
     */
    @Override
    public PageResponseDto<ArticleListItemDto> search(ArticleSearchRequestDto request) {
        Specification<Article> spec =
                Specification.allOf(
                        ArticleSpecifications.titleContains(request.getKeyword()),
                        ArticleSpecifications.hasStatus(request.getStatus()),
                        ArticleSpecifications.createdFrom(
                                request.getCreatedFrom(), request.getTimeZone()),
                        ArticleSpecifications.createdTo(
                                request.getCreatedTo(), request.getTimeZone()));
        PageRequest pageable =
                PageRequest.of(request.getPage() - 1, request.getSize(), NEWEST_FIRST);
        return PageResponseDto.of(
                articleRepository.findAll(spec, pageable), articleMapper::toListItem);
    }

    /**
     * 查詢文章，並一併取回作者與標籤。
     *
     * @param id 文章 ID
     * @return 文章詳細資料
     * @throws BusinessException 文章不存在
     */
    @Override
    public ArticleDetailDto get(long id) {
        return articleRepository
                .findWithAuthorAndTagsById(id)
                .map(articleMapper::toDetail)
                .orElseThrow(() -> new BusinessException(ErrorCode.ARTICLE_NOT_FOUND));
    }

    /**
     * 建立文章，不存在的標籤會自動建立。
     *
     * @param request 文章內容
     * @param userId 目前登入者的使用者 ID
     * @return 新增的文章
     * @throws BusinessException 使用者不存在
     */
    @Override
    @Transactional
    public ArticleDetailDto create(ArticleCreateRequestDto request, long userId) {
        User author =
                userRepository
                        .findById(userId)
                        .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHENTICATED));
        Article article = new Article();
        article.setAuthor(author);
        article.setTitle(request.getTitle());
        article.setContent(request.getContent());
        article.setStatus(request.getStatus());
        article.replaceTags(tagService.getTags(request.getTags(), userId));
        return articleMapper.toDetail(articleRepository.saveAndFlush(article));
    }

    /**
     * 鎖定文章並檢查權限與版本後，更新內容並取代標籤。
     *
     * @param id 文章 ID
     * @param request 修改後的內容與版本號
     * @param userId 目前登入者的使用者 ID
     * @return 更新後的文章
     * @throws BusinessException 文章不存在、沒有權限，或版本不同
     */
    @Override
    @Transactional
    public ArticleDetailDto update(long id, ArticleUpdateRequestDto request, long userId) {
        Article article = lockEditableArticle(id, userId);
        if (!article.getVersion().equals(request.getVersion())) {
            throw new BusinessException(ErrorCode.ARTICLE_VERSION_CONFLICT);
        }
        Set<Tag> tags = tagService.getTags(request.getTags(), userId);
        article.setTitle(request.getTitle());
        article.setContent(request.getContent());
        article.setStatus(request.getStatus());
        article.replaceTags(tags);
        return articleMapper.toDetail(articleRepository.saveAndFlush(article));
    }

    /**
     * 鎖定文章並檢查權限後刪除。
     *
     * @param id 文章 ID
     * @param userId 目前登入者的使用者 ID
     * @throws BusinessException 文章不存在，或沒有權限
     */
    @Override
    @Transactional
    public void delete(long id, long userId) {
        articleRepository.delete(lockEditableArticle(id, userId));
    }

    /**
     * 取得並鎖定可以編輯、刪除的文章；僅限作者本人或 ADMIN。
     *
     * @param id 文章 ID
     * @param userId 目前登入者的使用者 ID
     * @return 已鎖定的文章
     * @throws BusinessException 文章不存在，或沒有權限
     */
    private Article lockEditableArticle(long id, long userId) {
        Article article =
                articleRepository
                        .findByIdForUpdate(id)
                        .orElseThrow(() -> new BusinessException(ErrorCode.ARTICLE_NOT_FOUND));
        if (article.getAuthor().getId() != userId && !isAdmin(userId)) {
            throw new BusinessException(ErrorCode.ARTICLE_FORBIDDEN);
        }
        return article;
    }

    /**
     * 使用者是否為 ADMIN；依資料庫目前的角色判斷。
     *
     * @param userId 使用者 ID
     * @return 是否為 ADMIN；使用者不存在或已刪除時為 false
     */
    private boolean isAdmin(long userId) {
        return userRepository
                .findByIdAndDeletedFalse(userId)
                .filter(user -> user.getRole() == UserRole.ADMIN)
                .isPresent();
    }
}
