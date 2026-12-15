package com.neutec.blog.admin.service.article;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.neutec.blog.admin.dto.article.ArticleCreateRequestDto;
import com.neutec.blog.admin.dto.article.ArticleUpdateRequestDto;
import com.neutec.blog.admin.entity.article.Article;
import com.neutec.blog.admin.entity.tag.Tag;
import com.neutec.blog.admin.entity.user.User;
import com.neutec.blog.admin.enums.ArticleStatus;
import com.neutec.blog.admin.enums.ErrorCode;
import com.neutec.blog.admin.exception.BusinessException;
import com.neutec.blog.admin.mapper.article.IArticleMapper;
import com.neutec.blog.admin.repository.article.IArticleRepository;
import com.neutec.blog.admin.repository.user.IUserRepository;
import com.neutec.blog.admin.service.tag.ITagService;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ArticleServiceImplTest {

    private static final long ARTICLE_ID = 10;
    private static final long AUTHOR_ID = 1;
    private static final long OTHER_ID = 2;

    @Mock private IArticleRepository articleRepository;

    @Mock private IUserRepository userRepository;

    @Mock private ITagService tagService;

    @Mock private IArticleMapper articleMapper;

    @InjectMocks private ArticleServiceImpl articleService;

    @Test
    void get_rejectsMissingArticle() {
        assertError(ErrorCode.ARTICLE_NOT_FOUND, () -> articleService.get(ARTICLE_ID));
    }

    @Test
    void create_rejectsMissingUser() {
        assertError(
                ErrorCode.UNAUTHENTICATED,
                () ->
                        articleService.create(
                                new ArticleCreateRequestDto(
                                        "t", "c", List.of(), ArticleStatus.DRAFT),
                                AUTHOR_ID));
        verifyNoInteractions(articleRepository);
    }

    @Test
    void update_changesFieldsAndReplacesTags() {
        Tag kept = new Tag();
        Tag removed = new Tag();
        Tag added = new Tag();
        Article article = existingArticle(3L);
        article.getTags().addAll(Set.of(kept, removed));
        when(tagService.getTags(List.of("a", "b"), AUTHOR_ID)).thenReturn(Set.of(kept, added));

        articleService.update(
                ARTICLE_ID,
                new ArticleUpdateRequestDto(
                        " new ", "body", List.of(" a", "b "), ArticleStatus.PUBLISHED, 3L),
                AUTHOR_ID);

        assertThat(article.getTitle()).isEqualTo("new");
        assertThat(article.getContent()).isEqualTo("body");
        assertThat(article.getStatus()).isEqualTo(ArticleStatus.PUBLISHED);
        assertThat(article.getTags()).containsExactlyInAnyOrder(kept, added);
        verify(articleRepository).saveAndFlush(article);
    }

    @Test
    void update_rejectsMissingArticle() {
        assertError(
                ErrorCode.ARTICLE_NOT_FOUND,
                () -> articleService.update(ARTICLE_ID, update(0), AUTHOR_ID));
    }

    @Test
    void update_rejectsOtherUser_beforeCheckingVersion() {
        existingArticle(3L);

        assertError(
                ErrorCode.ARTICLE_FORBIDDEN,
                () -> articleService.update(ARTICLE_ID, update(99), OTHER_ID));
        verify(articleRepository, never()).saveAndFlush(any());
    }

    @Test
    void update_rejectsStaleVersion() {
        existingArticle(3L);

        assertError(
                ErrorCode.ARTICLE_VERSION_CONFLICT,
                () -> articleService.update(ARTICLE_ID, update(2), AUTHOR_ID));
        verify(articleRepository, never()).saveAndFlush(any());
    }

    @Test
    void delete_removesOwnArticle() {
        Article article = existingArticle(3L);

        articleService.delete(ARTICLE_ID, AUTHOR_ID);

        verify(articleRepository).delete(article);
    }

    @Test
    void delete_rejectsOtherUser() {
        existingArticle(3L);

        assertError(ErrorCode.ARTICLE_FORBIDDEN, () -> articleService.delete(ARTICLE_ID, OTHER_ID));
        verify(articleRepository, never()).delete(any(Article.class));
    }

    private Article existingArticle(Long version) {
        User author = mock(User.class);
        when(author.getId()).thenReturn(AUTHOR_ID);
        Article article = new Article();
        article.setAuthor(author);
        article.setVersion(version);
        when(articleRepository.findByIdForUpdate(ARTICLE_ID)).thenReturn(Optional.of(article));
        return article;
    }

    private static ArticleUpdateRequestDto update(long version) {
        return new ArticleUpdateRequestDto("t", "c", List.of(), ArticleStatus.DRAFT, version);
    }

    private static void assertError(ErrorCode code, ThrowingCallable callable) {
        assertThatThrownBy(callable)
                .isInstanceOfSatisfying(
                        BusinessException.class, e -> assertThat(e.getErrorCode()).isEqualTo(code));
    }
}
