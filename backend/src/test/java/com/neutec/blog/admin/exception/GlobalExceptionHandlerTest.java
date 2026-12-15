package com.neutec.blog.admin.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.neutec.blog.admin.app.BlogAdminApplication;
import com.neutec.blog.admin.enums.ErrorCode;
import com.neutec.blog.admin.filter.TraceIdFilter;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.io.IOException;
import java.util.List;
import lombok.Value;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@WebMvcTest(GlobalExceptionHandlerTest.TestController.class)
@ActiveProfiles("test")
@ContextConfiguration(classes = BlogAdminApplication.class)
@Import(GlobalExceptionHandlerTest.TestController.class)
@WithMockUser
@ExtendWith(OutputCaptureExtension.class)
class GlobalExceptionHandlerTest {

    private static final String PROBLEM_JSON = "application/problem+json";

    @Autowired private MockMvc mockMvc;

    @Test
    void businessException_returnsErrorCodeStatusAndMessage() throws Exception {
        mockMvc.perform(get("/test/business"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("about:blank"))
                .andExpect(jsonPath("$.code").value("ARTICLE_NOT_FOUND"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("文章不存在或已被刪除"))
                .andExpect(jsonPath("$.instance").value("/test/business"))
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(jsonPath("$.traceId").doesNotExist());
    }

    @Test
    void invalidCredentials_logsClientIp(CapturedOutput output) throws Exception {
        mockMvc.perform(get("/test/invalid-credentials"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));

        assertThat(output).contains("Login failed: ip=127.0.0.1");
    }

    @Test
    void invalidBody_returnsFieldErrorsWithIndexedPath() throws Exception {
        mockMvc.perform(
                        post("/test/body")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"title\":\" \",\"tags\":[\"ok\",\"\"]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors", hasSize(2)))
                .andExpect(jsonPath("$.errors[?(@.field == 'title')].message").value("請輸入標題"))
                .andExpect(jsonPath("$.errors[?(@.field == 'tags[1]')].message").value("標籤不可為空"));
    }

    @Test
    void invalidQueryParameter_returnsFieldError() throws Exception {
        mockMvc.perform(get("/test/query").param("size", "500"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[0].field").value("size"))
                .andExpect(jsonPath("$.errors[0].message").value("每頁筆數不可超過 100"));
    }

    @Test
    void typeMismatch_returnsFieldError() throws Exception {
        mockMvc.perform(get("/test/items/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[0].field").value("id"))
                .andExpect(jsonPath("$.errors[0].message").value("格式不正確"));
    }

    @Test
    void malformedJson_returnsMalformedRequest() throws Exception {
        mockMvc.perform(
                        post("/test/body")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"))
                .andExpect(jsonPath("$.errors").doesNotExist());
    }

    @Test
    void unsupportedContentType_returnsMalformedRequestWithOriginalStatus() throws Exception {
        mockMvc.perform(
                        post("/test/body")
                                .with(csrf())
                                .contentType(MediaType.TEXT_PLAIN)
                                .content("x"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    void unknownPath_returnsResourceNotFound() throws Exception {
        mockMvc.perform(get("/test/does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
    }

    @Test
    void unsupportedMethod_returnsMethodNotAllowed() throws Exception {
        mockMvc.perform(patch("/test/business").with(csrf()))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
    }

    @Test
    void optimisticLockFailure_returnsVersionConflict() throws Exception {
        mockMvc.perform(get("/test/optimistic-lock"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ARTICLE_VERSION_CONFLICT"));
    }

    @Test
    void unexpectedException_returnsInternalErrorWithTraceIdMatchingHeader() throws Exception {
        MvcResult result =
                mockMvc.perform(get("/test/unexpected"))
                        .andExpect(status().isInternalServerError())
                        .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                        .andExpect(jsonPath("$.detail").value("系統發生錯誤，請稍後再試"))
                        .andExpect(header().exists(TraceIdFilter.HEADER))
                        .andReturn();

        String headerTraceId = result.getResponse().getHeader(TraceIdFilter.HEADER);
        String bodyTraceId = JsonPath.read(result.getResponse().getContentAsString(), "$.traceId");
        assertThat(bodyTraceId).isEqualTo(headerTraceId);
    }

    @Test
    void accessDenied_isHandledBySpringSecurity() throws Exception {
        mockMvc.perform(get("/test/access-denied")).andExpect(status().isForbidden());
    }

    @Test
    void successResponse_containsTraceIdHeader() throws Exception {
        mockMvc.perform(get("/test/ok"))
                .andExpect(status().isOk())
                .andExpect(header().string(TraceIdFilter.HEADER, matchesPattern("[0-9a-f]{16}")));
    }

    @Test
    void springMvcServerError_returnsInternalErrorWithTraceId() throws Exception {
        mockMvc.perform(get("/test/missing-path-variable"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.traceId").isString())
                .andExpect(jsonPath("$.errors").doesNotExist());
    }

    @Test
    void conversionNotSupported_isServerErrorNotValidationError() throws Exception {
        mockMvc.perform(get("/test/no-converter").param("value", "x"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.errors").doesNotExist());
    }

    @Test
    void bindingFailureInQueryObject_returnsChineseTypeMismatchMessage() throws Exception {
        mockMvc.perform(get("/test/search").param("page", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[0].field").value("page"))
                .andExpect(jsonPath("$.errors[0].message").value("格式不正確"));
    }

    @Test
    void parameterValidation_usesRequestParameterName() throws Exception {
        mockMvc.perform(get("/test/named").param("size", "500"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("size"));
    }

    @Test
    void clientDisconnected_writesNoProblemBody() throws Exception {
        mockMvc.perform(get("/test/disconnected")).andExpect(content().string(""));
    }

    @Test
    void unexpectedErrorAfterResponseCommitted_keepsWrittenContent() throws Exception {
        mockMvc.perform(get("/test/committed")).andExpect(content().string("partial"));
    }

    @Value
    static class TestBody {
        @NotBlank(message = "{article.title.notBlank}")
        String title;

        List<@NotBlank(message = "{article.tag.notBlank}") @Size(max = 50) String> tags;
    }

    @Value
    static class TestQuery {
        @Min(value = 1, message = "{query.page.min}")
        Integer page;
    }

    /** 沒有對應 Converter 的參數型別。 */
    static final class NoConverter {
        private NoConverter() {}
    }

    @RestController
    @RequestMapping("/test")
    static class TestController {

        @GetMapping("/ok")
        String ok() {
            return "ok";
        }

        @GetMapping("/business")
        void business() {
            throw new BusinessException(ErrorCode.ARTICLE_NOT_FOUND);
        }

        @GetMapping("/invalid-credentials")
        void invalidCredentials() {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }

        @PostMapping("/body")
        void body(@Valid @RequestBody TestBody body) {}

        @GetMapping("/query")
        void query(@RequestParam @Max(value = 100, message = "{query.size.max}") int size) {}

        @GetMapping("/items/{id}")
        void item(@PathVariable Long id) {}

        @GetMapping("/optimistic-lock")
        void optimisticLock() {
            throw new ObjectOptimisticLockingFailureException(Object.class, 1L);
        }

        @GetMapping("/unexpected")
        void unexpected() {
            throw new IllegalStateException("boom");
        }

        @GetMapping("/access-denied")
        void accessDenied() {
            throw new AccessDeniedException("denied");
        }

        @GetMapping("/missing-path-variable")
        void missingPathVariable(@PathVariable Long id) {}

        @GetMapping("/no-converter")
        void noConverter(@RequestParam NoConverter value) {}

        @GetMapping("/search")
        void search(@Valid TestQuery query) {}

        @GetMapping("/named")
        void named(
                @RequestParam(name = "size") @Max(value = 100, message = "{query.size.max}")
                        int pageSize) {}

        @GetMapping("/disconnected")
        void disconnected() throws IOException {
            throw new IOException("Broken pipe");
        }

        @GetMapping("/committed")
        void committed(HttpServletResponse response) throws IOException {
            response.getWriter().write("partial");
            response.flushBuffer();
            throw new IllegalStateException("boom");
        }
    }
}
