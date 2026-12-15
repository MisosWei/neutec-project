package com.neutec.blog.admin.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.neutec.blog.admin.app.BlogAdminApplication;
import com.neutec.blog.admin.entity.user.User;
import com.neutec.blog.admin.repository.user.IUserRepository;
import com.neutec.blog.admin.security.JwtTokenService;
import com.neutec.blog.admin.support.TestcontainersConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** 文章與標籤的完整流程。 */
@SpringBootTest(classes = BlogAdminApplication.class)
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
@ActiveProfiles("test")
class ArticleIntegrationTest {

    private static final String PATH = "/api/v1/articles";

    @Autowired private MockMvc mockMvc;

    @Autowired private IUserRepository userRepository;

    @Autowired private JwtTokenService jwtTokenService;

    @Autowired private JdbcTemplate jdbcTemplate;

    private long aliceId;
    private String alice;
    private String bob;

    @BeforeEach
    void setUp() {
        jdbcTemplate.execute("TRUNCATE article_tags, articles, tags, refresh_tokens, users");
        aliceId = createUser("Alice");
        alice = "Bearer " + jwtTokenService.issue(aliceId);
        bob = "Bearer " + jwtTokenService.issue(createUser("Bob"));
    }

    @Test
    void createGetUpdateDelete() throws Exception {
        long id = create(alice, "第一篇", "[\" Vue \",\"vue\",\"JWT\"]");

        as(alice, get(PATH + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("第一篇"))
                .andExpect(jsonPath("$.tags", contains("JWT", "Vue")))
                .andExpect(jsonPath("$.author.displayName").value("Alice"))
                .andExpect(jsonPath("$.version").value(0));

        as(alice, update(id, "修改後", "[\"vUE\",\"new\"]", 0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("修改後"))
                .andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.tags", contains("new", "Vue")))
                .andExpect(jsonPath("$.version").value(1));

        as(alice, delete(PATH + "/" + id)).andExpect(status().isNoContent());
        as(alice, get(PATH + "/" + id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ARTICLE_NOT_FOUND"));
        as(alice, get("/api/v1/tags"))
                .andExpect(jsonPath("$[*].name", contains("JWT", "new", "Vue")));
        assertThat(jdbcTemplate.queryForList("SELECT DISTINCT create_user FROM tags", Long.class))
                .containsExactly(aliceId);
    }

    @Test
    void updatingOnlyTags_increasesVersionAndAuditsUpdate() throws Exception {
        long id = create(alice, "t", "[\"a\"]");
        jdbcTemplate.update(
                "UPDATE articles SET status = 'PUBLISHED', content = 'body', update_user = 0,"
                        + " update_datetime = '2020-01-01Z' WHERE id = ?",
                id);

        as(alice, update(id, "t", "[\"b\"]", 0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tags", contains("b")))
                .andExpect(jsonPath("$.version").value(1));

        assertThat(
                        jdbcTemplate.queryForObject(
                                "SELECT update_user = ? AND update_datetime > '2021-01-01' FROM articles WHERE id = ?",
                                Boolean.class,
                                aliceId,
                                id))
                .isTrue();
    }

    @Test
    void omittedTags_areRemoved() throws Exception {
        long id = create(alice, "t", "[\"a\"]");

        as(alice, update(id, "t", "null", 0)).andExpect(jsonPath("$.tags", hasSize(0)));
    }

    @Test
    void tagNames_areMatchedLikeTheDatabase() throws Exception {
        create(alice, "t1", "[\"İstanbul\",\"ΟΔΟΣ\",\"標籤\"]");
        long id = create(alice, "t2", "[\"İSTANBUL\",\"οδοσ\",\"標籤\",\"new\"]");

        as(alice, get(PATH + "/" + id)).andExpect(jsonPath("$.tags", hasSize(4)));
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM tags", Long.class))
                .isEqualTo(4);
    }

    @Test
    void staleVersion_isRejected() throws Exception {
        long id = create(alice, "t", "[]");
        as(alice, update(id, "first", "[]", 0)).andExpect(status().isOk());

        as(alice, update(id, "second", "[]", 0))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ARTICLE_VERSION_CONFLICT"));
        as(alice, get(PATH + "/" + id)).andExpect(jsonPath("$.title").value("first"));
    }

    @Test
    void admin_canChangeArticlesOfOthers_withoutBecomingTheAuthor() throws Exception {
        long id = create(alice, "t", "[]");
        jdbcTemplate.update("UPDATE users SET role = 'ADMIN' WHERE email = 'Bob@example.com'");

        as(bob, update(id, "changed", "[]", 0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("changed"))
                .andExpect(jsonPath("$.author.displayName").value("Alice"));
        assertThat(
                        jdbcTemplate.queryForObject(
                                "SELECT u.email FROM articles a JOIN users u ON u.id = a.update_user WHERE a.id = ?",
                                String.class,
                                id))
                .isEqualTo("Bob@example.com");

        as(bob, delete(PATH + "/" + id)).andExpect(status().isNoContent());
    }

    @Test
    void otherUser_canReadDraftButNotChangeIt() throws Exception {
        long id = create(alice, "t", "[]");

        as(bob, get(PATH + "/" + id)).andExpect(status().isOk());
        for (MockHttpServletRequestBuilder request :
                List.of(update(id, "hacked", "[]", 0), delete(PATH + "/" + id))) {
            as(bob, request)
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("ARTICLE_FORBIDDEN"));
        }
        as(alice, get(PATH + "/" + id)).andExpect(jsonPath("$.title").value("t"));
    }

    @Test
    void list_isNewestFirst_searchableAndPaged() throws Exception {
        for (int i = 1; i <= 3; i++) {
            create(i == 2 ? bob : alice, "Vue " + i, "[\"x\"]");
        }
        create(alice, "other", "[]");
        jdbcTemplate.update("UPDATE articles SET create_datetime = now()");

        as(alice, get(PATH).param("keyword", " vue ").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].title", contains("Vue 3", "Vue 2")))
                .andExpect(jsonPath("$.items[1].author.displayName").value("Bob"))
                .andExpect(jsonPath("$.items[0].content").doesNotExist())
                .andExpect(jsonPath("$.items[0].tags").doesNotExist())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));
        as(alice, get(PATH).param("keyword", "vue").param("size", "2").param("page", "2"))
                .andExpect(jsonPath("$.items[*].title", contains("Vue 1")));
        as(alice, get(PATH).param("page", "1000000").param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(0)));
    }

    @Test
    void list_canBeFilteredByStatusAndDate() throws Exception {
        createAt("day 1", "PUBLISHED", "2026-01-01T00:00:00Z");
        createAt("day 2", "DRAFT", "2026-01-02T00:00:00Z");
        createAt("day 3", "PUBLISHED", "2026-01-03T00:00:00Z");

        assertTitles(get(PATH).param("status", "PUBLISHED"), "day 3", "day 1");
        assertTitles(get(PATH).param("createdFrom", "2026-01-02"), "day 3", "day 2");
        assertTitles(get(PATH).param("createdTo", "2026-01-02"), "day 2", "day 1");
        assertTitles(
                get(PATH)
                        .param("keyword", "day")
                        .param("status", "DRAFT")
                        .param("createdFrom", "2026-01-01")
                        .param("createdTo", "2026-01-03"),
                "day 2");
    }

    @Test
    void dateFilter_coversTheWholeDayInTheGivenTimeZone() throws Exception {
        createAt("before", "DRAFT", "2026-12-09T15:59:59.999999Z");
        createAt("first", "DRAFT", "2026-12-09T16:00:00Z");
        createAt("last", "DRAFT", "2026-12-10T15:59:59.999999Z");
        createAt("after", "DRAFT", "2026-12-10T16:00:00Z");

        assertTitles(
                get(PATH)
                        .param("createdFrom", "2026-12-10")
                        .param("createdTo", "2026-12-10")
                        .param("timeZone", "Asia/Taipei"),
                "last",
                "first");
    }

    @Test
    void dateFilter_followsDaylightSavingTime() throws Exception {
        createAt("before", "DRAFT", "2026-03-08T04:59:59Z");
        createAt("first", "DRAFT", "2026-03-08T05:00:00Z");
        createAt("last", "DRAFT", "2026-03-09T03:59:59Z");
        createAt("after", "DRAFT", "2026-03-09T04:00:00Z");

        assertTitles(
                get(PATH)
                        .param("createdFrom", "2026-03-08")
                        .param("createdTo", "2026-03-08")
                        .param("timeZone", "America/New_York"),
                "last",
                "first");
    }

    @Test
    void tags_areSearchableAndLimited() throws Exception {
        create(alice, "t", "[\"b_1\",\"A1\",\"c\"]");

        as(alice, get("/api/v1/tags").param("keyword", "a"))
                .andExpect(jsonPath("$[*].name", contains("A1")));
        as(alice, get("/api/v1/tags").param("keyword", "_"))
                .andExpect(jsonPath("$[*].name", contains("b_1")));
        as(alice, get("/api/v1/tags").param("limit", "2"))
                .andExpect(jsonPath("$[*].name", contains("A1", "b_1")));
        as(alice, get("/api/v1/tags").param("limit", "51"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].message").value("筆數不可超過 50"));
    }

    @Test
    void concurrentCreation_sharesTheSameTags() throws Exception {
        assertThat(
                        runConcurrently(
                                8,
                                i ->
                                        post(PATH)
                                                .content(
                                                        body(
                                                                "t" + i,
                                                                i % 2 == 0
                                                                        ? "[\"x\",\"y\"]"
                                                                        : "[\"Y\",\"X\"]"))))
                .containsOnly(201);

        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM tags", Long.class))
                .isEqualTo(2);
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM article_tags", Long.class))
                .isEqualTo(16);
    }

    @Test
    void concurrentUpdate_onlyOneSucceeds() throws Exception {
        long id = create(alice, "t", "[]");

        List<Integer> statuses = runConcurrently(4, i -> update(id, "v" + i, "[]", 0));

        assertThat(statuses).containsOnlyOnce(200).containsOnly(200, 409);
    }

    @Test
    void concurrentUpdateAndDelete_neverFailsOrBlocksDeletion() throws Exception {
        for (int round = 0; round < 20; round++) {
            long id = create(alice, "t", "[\"a\",\"b\"]");

            List<Integer> statuses =
                    runConcurrently(
                            2,
                            i ->
                                    i == 0
                                            ? delete(PATH + "/" + id)
                                            : update(id, "new", "[\"c\"]", 0));

            assertThat(statuses.get(0)).isEqualTo(204);
            assertThat(statuses.get(1)).isIn(200, 404);
        }
    }

    @Test
    void concurrentDelete_returnsNotFoundForTheLaterOne() throws Exception {
        long id = create(alice, "t", "[\"a\"]");

        assertThat(runConcurrently(2, i -> delete(PATH + "/" + id)))
                .containsExactlyInAnyOrder(204, 404);
    }

    private interface RequestFactory {
        MockHttpServletRequestBuilder create(int index);
    }

    private List<Integer> runConcurrently(int count, RequestFactory factory) throws Exception {
        CyclicBarrier barrier = new CyclicBarrier(count);
        try (ExecutorService executor = Executors.newFixedThreadPool(count)) {
            List<Callable<Integer>> tasks = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                int index = i;
                tasks.add(() -> {
                    barrier.await();
                    return as(alice, factory.create(index)).andReturn().getResponse().getStatus();
                });
            }
            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> future : executor.invokeAll(tasks)) {
                statuses.add(future.get());
            }
            return statuses;
        }
    }

    private long createUser(String name) {
        User user = new User();
        user.setEmail(name + "@example.com");
        user.setPasswordHash("hash");
        user.setDisplayName(name);
        return userRepository.save(user).getId();
    }

    private long create(String token, String title, String tags) throws Exception {
        String response =
                as(token, post(PATH).content(body(title, tags)))
                        .andExpect(status().isCreated())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        return JsonPath.<Number>read(response, "$.id").longValue();
    }

    private void createAt(String title, String status, String createDatetime) throws Exception {
        long id = create(alice, title, "[]");
        jdbcTemplate.update(
                "UPDATE articles SET status = ?, create_datetime = CAST(? AS timestamptz) WHERE id = ?",
                status,
                createDatetime,
                id);
    }

    private void assertTitles(MockHttpServletRequestBuilder request, String... titles)
            throws Exception {
        as(alice, request)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].title", contains(titles)))
                .andExpect(jsonPath("$.totalElements").value(titles.length));
    }

    private static MockHttpServletRequestBuilder update(
            long id, String title, String tags, int version) {
        return put(PATH + "/" + id)
                .content(
                        "{\"title\":\"%s\",\"content\":\"body\",\"tags\":%s,\"status\":\"PUBLISHED\",\"version\":%d}"
                                .formatted(title, tags, version));
    }

    private static String body(String title, String tags) {
        return "{\"title\":\"%s\",\"content\":\"body\",\"tags\":%s,\"status\":\"DRAFT\"}"
                .formatted(title, tags);
    }

    private ResultActions as(String token, MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(
                request.header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON));
    }
}
