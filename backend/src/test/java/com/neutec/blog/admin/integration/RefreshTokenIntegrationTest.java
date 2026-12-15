package com.neutec.blog.admin.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.neutec.blog.admin.app.BlogAdminApplication;
import com.neutec.blog.admin.security.JwtTokenService;
import com.neutec.blog.admin.support.TestcontainersConfig;
import jakarta.servlet.http.Cookie;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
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
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** 登入、換發與登出的流程。 */
@SpringBootTest(
        classes = BlogAdminApplication.class,
        properties = "spring.flyway.locations=classpath:db/migration,classpath:db/seed")
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
@ActiveProfiles("test")
class RefreshTokenIntegrationTest {

    private static final String NAME = "refresh_token";

    @Autowired private MockMvc mockMvc;

    @Autowired private JdbcTemplate jdbcTemplate;

    @MockitoSpyBean private JwtTokenService jwtTokenService;

    @BeforeEach
    void reset() {
        jdbcTemplate.update("DELETE FROM refresh_tokens");
        jdbcTemplate.update(
                "UPDATE users SET is_deleted = false, delete_user = NULL, delete_datetime = NULL");
    }

    @Test
    void login_setsCookieValidForNineHours_andStoresOnlyTheHash() throws Exception {
        Cookie cookie = performLogin().andReturn().getResponse().getCookie(NAME);

        assertThat(cookie.getMaxAge()).isBetween(32390, 32400);
        assertThat(jdbcTemplate.queryForList("SELECT token_hash FROM refresh_tokens", String.class))
                .hasSize(1)
                .allMatch(hash -> hash.matches("[0-9a-f]{64}"))
                .doesNotContain(cookie.getValue());
    }

    @Test
    void refresh_returnsUsableAccessToken_andRotatesWithoutExtendingExpiry() throws Exception {
        String first = login();

        ResultActions result =
                refresh(first)
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.expiresIn").value(1800))
                        .andExpect(jsonPath("$.user.email").value("admin@example.com"));
        String second = cookieOf(result);

        assertThat(second).isNotEqualTo(first);
        assertThat(count("SELECT count(DISTINCT expire_datetime) FROM refresh_tokens"))
                .isEqualTo(1);
        assertThat(count("SELECT count(DISTINCT session_id) FROM refresh_tokens")).isEqualTo(1);
        String token =
                JsonPath.read(
                        result.andReturn().getResponse().getContentAsString(), "$.accessToken");
        mockMvc.perform(
                        get("/api/v1/articles")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());
        refresh(second).andExpect(status().isOk());
    }

    @Test
    void refresh_ignoresInvalidAccessToken() throws Exception {
        mockMvc.perform(
                        post("/api/v1/auth/refresh")
                                .cookie(new Cookie(NAME, login()))
                                .header(HttpHeaders.AUTHORIZATION, "Bearer invalid"))
                .andExpect(status().isOk());
    }

    @Test
    void refresh_rejectsMissingOrUnknownToken_andKeepsCookie() throws Exception {
        mockMvc.perform(post("/api/v1/auth/refresh"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("REFRESH_TOKEN_INVALID"));
        assertInvalid("unknown");
    }

    @Test
    void refresh_rejectsExpiredToken() throws Exception {
        String value = login();
        jdbcTemplate.update(
                "UPDATE refresh_tokens SET expire_datetime = now() - interval '1 second'");

        assertInvalid(value);
    }

    @Test
    void refresh_allowsReuseWithinGracePeriod() throws Exception {
        String value = login();

        refresh(value).andExpect(status().isOk());
        refresh(value).andExpect(status().isOk());
    }

    @Test
    void refresh_afterGracePeriod_revokesOnlyThatLogin() throws Exception {
        String other = login();
        String stolen = login();
        String latest = cookieOf(refresh(stolen));
        jdbcTemplate.update(
                "UPDATE refresh_tokens SET use_datetime = use_datetime - interval '11 seconds'");

        assertInvalid(stolen);
        assertInvalid(latest);
        refresh(other).andExpect(status().isOk());
    }

    @Test
    void refresh_keepsTokenUsable_whenItFailsUnexpectedly() throws Exception {
        String value = login();
        doThrow(new IllegalStateException("failure")).when(jwtTokenService).issue(any());

        refresh(value).andExpect(status().isInternalServerError());

        assertThat(count("SELECT count(*) FROM refresh_tokens")).isEqualTo(1);
        assertThat(count("SELECT count(*) FROM refresh_tokens WHERE use_datetime IS NULL"))
                .isEqualTo(1);
    }

    @Test
    void login_revokesPreviousLoginOfTheBrowser_onlyWhenSucceeded() throws Exception {
        String other = login();
        String previous = login();

        performLogin("wrong", previous).andExpect(status().isUnauthorized());
        assertThat(count("SELECT count(*) FROM refresh_tokens")).isEqualTo(2);

        String latest = cookieOf(performLogin("admin", previous).andExpect(status().isOk()));
        assertInvalid(previous);
        refresh(other).andExpect(status().isOk());
        refresh(latest).andExpect(status().isOk());
    }

    @Test
    void otherAuthPaths_requireLogin() throws Exception {
        mockMvc.perform(post("/api/v1/auth/other"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test
    void refresh_rejectsDeletedUser() throws Exception {
        String value = login();
        jdbcTemplate.update(
                "UPDATE users SET is_deleted = true, delete_user = 0, delete_datetime = now()"
                        + " WHERE email = 'admin@example.com'");

        assertInvalid(value);
        assertThat(count("SELECT count(*) FROM refresh_tokens")).isZero();
    }

    @Test
    void logout_revokesOnlyThatLogin_andIsRepeatable() throws Exception {
        String other = login();
        String first = login();
        String second = cookieOf(refresh(first));

        for (int i = 0; i < 2; i++) {
            mockMvc.perform(post("/api/v1/auth/logout").cookie(new Cookie(NAME, second)))
                    .andExpect(status().isNoContent())
                    .andExpect(cookie().maxAge(NAME, 0));
        }
        mockMvc.perform(post("/api/v1/auth/logout")).andExpect(status().isNoContent());

        assertInvalid(first);
        assertInvalid(second);
        refresh(other).andExpect(status().isOk());
    }

    @Test
    void login_deletesOnlyExpiredTokensOfTheUser() throws Exception {
        login();
        jdbcTemplate.update(
                "UPDATE refresh_tokens SET expire_datetime = now() - interval '1 second'");
        login();
        login();

        assertThat(count("SELECT count(*) FROM refresh_tokens")).isEqualTo(2);
    }

    @Test
    void logout_leavesNoToken_whenRefreshingAtTheSameTime() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(4);
        try {
            for (int round = 0; round < 20; round++) {
                String first = login();
                String second = cookieOf(refresh(first));
                CountDownLatch start = new CountDownLatch(1);
                List<Future<?>> futures = new ArrayList<>();
                for (String value : new String[] {first, second, second}) {
                    futures.add(
                            executor.submit(() -> {
                                start.await();
                                return refresh(value).andReturn();
                            }));
                }
                futures.add(
                        executor.submit(() -> {
                            start.await();
                            return mockMvc.perform(
                                            post("/api/v1/auth/logout")
                                                    .cookie(new Cookie(NAME, second)))
                                    .andExpect(status().isNoContent());
                        }));
                start.countDown();
                for (Future<?> future : futures) {
                    future.get();
                }

                assertThat(count("SELECT count(*) FROM refresh_tokens")).isZero();
            }
        } finally {
            executor.shutdownNow();
        }
    }

    private String login() throws Exception {
        return cookieOf(performLogin().andExpect(status().isOk()));
    }

    private ResultActions performLogin() throws Exception {
        return performLogin("admin", "unknown");
    }

    private ResultActions performLogin(String password, String previous) throws Exception {
        return mockMvc.perform(
                post("/api/v1/auth/login")
                        .cookie(new Cookie(NAME, previous))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                "{\"email\":\"admin@example.com\",\"password\":\"%s\"}"
                                        .formatted(password)));
    }

    private ResultActions refresh(String value) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/refresh").cookie(new Cookie(NAME, value)));
    }

    private void assertInvalid(String value) throws Exception {
        refresh(value)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("REFRESH_TOKEN_INVALID"))
                .andExpect(cookie().doesNotExist(NAME));
    }

    private long count(String sql) {
        return jdbcTemplate.queryForObject(sql, Long.class);
    }

    private static String cookieOf(ResultActions result) {
        return result.andReturn().getResponse().getCookie(NAME).getValue();
    }
}
