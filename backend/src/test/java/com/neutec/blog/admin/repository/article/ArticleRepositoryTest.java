package com.neutec.blog.admin.repository.article;

import static org.assertj.core.api.Assertions.assertThat;

import com.neutec.blog.admin.app.BlogAdminApplication;
import com.neutec.blog.admin.config.JpaConfig;
import com.neutec.blog.admin.entity.article.Article;
import com.neutec.blog.admin.entity.user.User;
import com.neutec.blog.admin.enums.ArticleStatus;
import com.neutec.blog.admin.repository.ContainsSpecification;
import com.neutec.blog.admin.repository.user.IUserRepository;
import com.neutec.blog.admin.security.SecurityAuditorAware;
import com.neutec.blog.admin.support.TestcontainersConfig;
import java.util.List;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;

@DataJpaTest
@ContextConfiguration(classes = BlogAdminApplication.class)
@Import({JpaConfig.class, SecurityAuditorAware.class, TestcontainersConfig.class})
@ActiveProfiles("test")
class ArticleRepositoryTest {

    @Autowired private IArticleRepository articleRepository;

    @Autowired private IUserRepository userRepository;

    @Autowired private TestEntityManager entityManager;

    private User author;

    @BeforeEach
    void setUp() {
        author = new User();
        author.setEmail("author@example.com");
        author.setPasswordHash("hash");
        author.setDisplayName("Author");
        userRepository.save(author);
        for (String title : List.of("Vue 入門", "覆蓋率 100%", "snake_case", "C:\\path")) {
            Article article = new Article();
            article.setTitle(title);
            article.setContent("content");
            article.setStatus(ArticleStatus.DRAFT);
            article.setAuthor(author);
            articleRepository.save(article);
        }
        entityManager.flush();
        entityManager.clear();
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                "vUE|Vue 入門",
                "%|覆蓋率 100%",
                "_|snake_case",
                "\\|C:\\path",
                "入門|Vue 入門",
                "nothing|"
            })
    void contains_ignoresCase_andTreatsWildcardsAsText(String keyword, String expected) {
        List<Article> result =
                articleRepository.findAll(ContainsSpecification.contains("title", keyword));

        assertThat(result)
                .extracting(Article::getTitle)
                .containsExactlyElementsOf(expected == null ? List.of() : List.of(expected));
    }

    @Test
    void findAll_fetchesAuthor() {
        Page<Article> page =
                articleRepository.findAll(
                        ContainsSpecification.contains("title", " "), PageRequest.of(0, 2));

        assertThat(page.getTotalElements()).isEqualTo(4);
        assertThat(page.getContent())
                .hasSize(2)
                .allMatch(article -> Hibernate.isInitialized(article.getAuthor()));
    }
}
