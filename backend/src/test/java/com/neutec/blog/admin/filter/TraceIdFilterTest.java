package com.neutec.blog.admin.filter;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class TraceIdFilterTest {

    private final TraceIdFilter filter = new TraceIdFilter();

    @Test
    void setsSameTraceIdInMdcAndResponseHeader_thenClearsMdc() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> traceIdInChain = new AtomicReference<>();

        filter.doFilter(
                new MockHttpServletRequest(),
                response,
                (request, res) -> traceIdInChain.set(MDC.get(TraceIdFilter.MDC_KEY)));

        assertThat(traceIdInChain.get()).matches("[0-9a-f]{16}");
        assertThat(response.getHeader(TraceIdFilter.HEADER)).isEqualTo(traceIdInChain.get());
        assertThat(MDC.get(TraceIdFilter.MDC_KEY)).isNull();
    }

    @Test
    void clearsMdcWhenChainThrows() {
        try {
            filter.doFilter(
                    new MockHttpServletRequest(),
                    new MockHttpServletResponse(),
                    (request, res) -> {
                        throw new IllegalStateException("boom");
                    });
        } catch (Exception ignored) {
            // 驗證 finally 區塊
        }

        assertThat(MDC.get(TraceIdFilter.MDC_KEY)).isNull();
    }

    @Test
    void generatesDifferentTraceIds() {
        assertThat(TraceIdFilter.generate()).isNotEqualTo(TraceIdFilter.generate());
    }
}
