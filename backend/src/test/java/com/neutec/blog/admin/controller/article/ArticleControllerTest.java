package com.neutec.blog.admin.controller.article;

import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.neutec.blog.admin.app.BlogAdminApplication;
import com.neutec.blog.admin.config.JwtProperties;
import com.neutec.blog.admin.dto.article.ArticleDetailDto;
import com.neutec.blog.admin.dto.article.ArticleSearchRequestDto;
import com.neutec.blog.admin.dto.article.AuthorSummaryDto;
import com.neutec.blog.admin.enums.ArticleStatus;
import com.neutec.blog.admin.security.SecurityConfig;
import com.neutec.blog.admin.security.SecurityErrorHandler;
import com.neutec.blog.admin.service.article.IArticleService;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@WebMvcTest(ArticleController.class)
@ContextConfiguration(classes = BlogAdminApplication.class)
@Import({SecurityConfig.class, SecurityErrorHandler.class})
@EnableConfigurationProperties(JwtProperties.class)
@ActiveProfiles("test")
class ArticleControllerTest {

    private static final String PATH = "/api/v1/articles";
    private static final String VALID = "{\"title\":\"t\",\"content\":\"c\",\"status\":\"DRAFT\"}";

    @Autowired private MockMvc mockMvc;

    @MockitoBean private IArticleService articleService;

    @Test
    void allEndpointsRequireLogin() throws Exception {
        for (MockHttpServletRequestBuilder request :
                List.of(
                        get(PATH),
                        get(PATH + "/1"),
                        post(PATH),
                        put(PATH + "/1"),
                        delete(PATH + "/1"))) {
            mockMvc.perform(request).andExpect(status().isUnauthorized());
        }
        verifyNoInteractions(articleService);
    }

    @Test
    void search_usesDefaults() throws Exception {
        perform(get(PATH)).andExpect(status().isOk());

        verify(articleService)
                .search(new ArticleSearchRequestDto(null, null, null, null, ZoneOffset.UTC, 1, 10));
    }

    @Test
    void search_acceptsAllFilters() throws Exception {
        perform(
                        get(PATH)
                                .param("keyword", "a")
                                .param("status", "DRAFT")
                                .param("createdFrom", "2026-12-09")
                                .param("createdTo", "2026-12-10")
                                .param("timeZone", "Asia/Taipei")
                                .param("page", "2")
                                .param("size", "20"))
                .andExpect(status().isOk());

        verify(articleService)
                .search(
                        new ArticleSearchRequestDto(
                                "a",
                                ArticleStatus.DRAFT,
                                LocalDate.of(2026, 12, 9),
                                LocalDate.of(2026, 12, 10),
                                ZoneId.of("Asia/Taipei"),
                                2,
                                20));
    }

    @Test
    void search_ignoresEmptyFilters() throws Exception {
        perform(get(PATH).param("status", "").param("createdFrom", "").param("createdTo", ""))
                .andExpect(status().isOk());

        verify(articleService)
                .search(new ArticleSearchRequestDto(null, null, null, null, ZoneOffset.UTC, 1, 10));
    }

    @ParameterizedTest
    @CsvSource({
        "page,0,頁碼不可小於 1",
        "page,1000001,頁碼不可超過 1000000",
        "page,abc,格式不正確",
        "status,OTHER,格式不正確",
        "createdFrom,2026-12-10T00:00:00Z,格式不正確",
        "createdFrom,2026-02-30,格式不正確",
        "timeZone,Nowhere,格式不正確",
        "createdTo,abc,格式不正確",
        "size,0,每頁筆數不可小於 1",
        "size,101,每頁筆數不可超過 100"
    })
    void search_validatesParameters(String name, String value, String message) throws Exception {
        perform(get(PATH).param(name, value))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value(name))
                .andExpect(jsonPath("$.errors[0].message").value(message));
    }

    @Test
    void create_returnsLocationAndPassesCurrentUser() throws Exception {
        when(articleService.create(any(), eq(7L)))
                .thenReturn(
                        new ArticleDetailDto(
                                12L,
                                "t",
                                "c",
                                ArticleStatus.DRAFT,
                                List.of("vue"),
                                new AuthorSummaryDto(7L, "User"),
                                0L,
                                Instant.parse("2026-12-10T05:30:00Z"),
                                Instant.parse("2026-12-10T05:30:00Z")));

        perform(json(post(PATH), VALID))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", PATH + "/12"))
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.tags[0]").value("vue"))
                .andExpect(jsonPath("$.author.displayName").value("User"))
                .andExpect(jsonPath("$.version").value(0))
                .andExpect(jsonPath("$.createDatetime").value("2026-12-10T05:30:00Z"));
    }

    @Test
    void create_validatesRequiredFields() throws Exception {
        perform(json(post(PATH), "{\"title\":\" \",\"content\":\"\",\"tags\":[\"ok\",\" \"]}"))
                .andExpect(status().isBadRequest())
                .andExpect(error("title", "請輸入標題"))
                .andExpect(error("content", "請輸入內容"))
                .andExpect(error("tags[1]", "標籤不可為空"))
                .andExpect(error("status", "請選擇發佈狀態"));
        verifyNoInteractions(articleService);
    }

    @Test
    void create_validatesLengths() throws Exception {
        String tags =
                IntStream.range(0, 11)
                        .mapToObj(i -> "\"t" + i + "\"")
                        .collect(Collectors.joining(","));
        perform(
                        json(
                                post(PATH),
                                "{\"title\":\"%s\",\"content\":\"%s\",\"tags\":[%s],\"status\":\"DRAFT\"}"
                                        .formatted("x".repeat(101), "x".repeat(10_001), tags)))
                .andExpect(error("title", "標題不可超過 100 字"))
                .andExpect(error("content", "內容不可超過 10000 字"))
                .andExpect(error("tags", "標籤最多 10 個"));
        perform(
                        json(
                                post(PATH),
                                "{\"title\":\"t\",\"content\":\"c\",\"tags\":[\"%s\"],\"status\":\"DRAFT\"}"
                                        .formatted("x".repeat(51))))
                .andExpect(error("tags[0]", "標籤不可超過 50 字"));
    }

    @Test
    void create_rejectsUnknownStatus() throws Exception {
        perform(json(post(PATH), VALID.replace("DRAFT", "OTHER")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    void update_requiresVersion() throws Exception {
        perform(json(put(PATH + "/1"), VALID))
                .andExpect(status().isBadRequest())
                .andExpect(error("version", "缺少版本資訊"));
    }

    @Test
    void delete_returnsNoContent() throws Exception {
        perform(delete(PATH + "/5")).andExpect(status().isNoContent());

        verify(articleService).delete(5, 7);
    }

    private ResultActions perform(MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request.with(jwt().jwt(jwt -> jwt.subject("7"))));
    }

    private static MockHttpServletRequestBuilder json(
            MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static org.springframework.test.web.servlet.ResultMatcher error(
            String field, String message) {
        return jsonPath("$.errors[?(@.field == '" + field + "')].message", hasItem(message));
    }
}
