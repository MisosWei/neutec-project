package com.neutec.blog.admin.integration;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.neutec.blog.admin.app.BlogAdminApplication;
import com.neutec.blog.admin.filter.TraceIdFilter;
import com.neutec.blog.admin.support.TestcontainersConfig;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** 載入 seed 資料的登入流程。 */
@SpringBootTest(
        classes = BlogAdminApplication.class,
        properties = "spring.flyway.locations=classpath:db/migration,classpath:db/seed")
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
@ActiveProfiles("test")
class LoginIntegrationTest {

    private static final String PROTECTED_PATH = "/api/v1/does-not-exist";

    @Autowired private MockMvc mockMvc;

    @Autowired private JwtEncoder jwtEncoder;

    @Test
    void seedAccountCanLogin_andTokenGrantsAccess() throws Exception {
        String body =
                login(post("/api/v1/auth/login"), "ADMIN@example.com", "admin")
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.expiresIn").value(1800))
                        .andExpect(jsonPath("$.user.email").value("admin@example.com"))
                        .andExpect(jsonPath("$.user.displayName").value("Admin"))
                        .andExpect(jsonPath("$.user.role").value("ADMIN"))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();

        getWithToken(JsonPath.read(body, "$.accessToken"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
    }

    @Test
    void seedArticlesBelongToUsers_notAdmin() throws Exception {
        String token = token(Instant.now(), Instant.now().plusSeconds(60));

        mockMvc.perform(
                        get("/api/v1/articles")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(15))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.items[0].title").value("在家手沖咖啡的第一步"))
                .andExpect(jsonPath("$.items[0].author.displayName").value("小明"))
                .andExpect(jsonPath("$.items[2].author.displayName").value("小華"))
                .andExpect(jsonPath("$.items[*].author.displayName", everyItem(not("Admin"))));
    }

    @Test
    void otherSeedAccountsCanLogin() throws Exception {
        login(post("/api/v1/auth/login"), "user1@example.com", "user1")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.displayName").value("小明"))
                .andExpect(jsonPath("$.user.role").value("USER"));
        login(post("/api/v1/auth/login"), "user2@example.com", "user2")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.displayName").value("小華"));
    }

    @Test
    void wrongPasswordAndUnknownEmail_returnSameError() throws Exception {
        for (String email : new String[] {"admin@example.com", "nobody@example.com"}) {
            login(post("/api/v1/auth/login"), email, "wrong")
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
        }
    }

    @Test
    void passwordLongerThanBcryptLimit_isRejectedAsInvalidCredentials() throws Exception {
        login(post("/api/v1/auth/login"), "admin@example.com", "x".repeat(200))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void loginIgnoresExpiredToken() throws Exception {
        MockHttpServletRequestBuilder request =
                post("/api/v1/auth/login")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken());

        login(request, "admin@example.com", "admin").andExpect(status().isOk());
    }

    @Test
    void missingToken_returnsUnauthenticatedProblem() throws Exception {
        mockMvc.perform(get(PROTECTED_PATH))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                .andExpect(header().string(TraceIdFilter.HEADER, matchesPattern("[0-9a-f]{16}")))
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))
                .andExpect(jsonPath("$.instance").value(PROTECTED_PATH));
    }

    @Test
    void invalidToken_returnsUnauthenticated() throws Exception {
        String valid = token(Instant.now(), Instant.now().plusSeconds(60));
        String tampered = valid.substring(0, valid.lastIndexOf('.') + 1) + "AAAA";

        for (String token : new String[] {"not-a-jwt", tampered}) {
            getWithToken(token)
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
        }
    }

    @Test
    void expiredToken_returnsTokenExpired() throws Exception {
        getWithToken(expiredToken())
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("TOKEN_EXPIRED"));
    }

    @Test
    void healthIsPublic_butOtherActuatorEndpointsAndSwaggerAreNot() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
        mockMvc.perform(get("/actuator/env")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/v3/api-docs")).andExpect(status().isUnauthorized());
    }

    private ResultActions login(
            MockHttpServletRequestBuilder request, String email, String password) throws Exception {
        return mockMvc.perform(
                request.contentType(MediaType.APPLICATION_JSON)
                        .content(
                                "{\"email\":\"%s\",\"password\":\"%s\"}"
                                        .formatted(email, password)));
    }

    private ResultActions getWithToken(String token) throws Exception {
        return mockMvc.perform(
                get(PROTECTED_PATH).header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
    }

    private String expiredToken() {
        return token(Instant.now().minusSeconds(60), Instant.now().minusSeconds(1));
    }

    private String token(Instant issuedAt, Instant expiresAt) {
        JwtClaimsSet claims =
                JwtClaimsSet.builder().subject("1").issuedAt(issuedAt).expiresAt(expiresAt).build();
        return jwtEncoder
                .encode(
                        JwtEncoderParameters.from(
                                JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }
}
