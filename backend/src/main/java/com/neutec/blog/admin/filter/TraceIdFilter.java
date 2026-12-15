package com.neutec.blog.admin.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.HexFormat;
import java.util.concurrent.ThreadLocalRandom;
import org.jspecify.annotations.NonNull;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 為每個請求產生追蹤碼：寫入 log 的 MDC（{@value #MDC_KEY}）與回應的 {@value #HEADER} header。
 *
 * <p>排在所有 Filter 之前，Spring Security 產生的回應也會帶有追蹤碼。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TraceIdFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-Trace-Id";
    public static final String MDC_KEY = "traceId";

    /**
     * 產生追蹤碼並執行後續的 Filter，結束後自 MDC 移除。
     *
     * @param request HTTP 請求
     * @param response HTTP 回應
     * @param chain 後續的 Filter
     * @throws ServletException 後續處理失敗
     * @throws IOException 讀寫失敗
     */
    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String traceId = generate();
        MDC.put(MDC_KEY, traceId);
        response.setHeader(HEADER, traceId);
        try {
            chain.doFilter(request, response);
        } finally {
            MDC.remove(MDC_KEY);
        }
    }

    /**
     * 16 碼十六進位字串。
     *
     * @return 追蹤碼
     */
    static String generate() {
        return HexFormat.of().toHexDigits(ThreadLocalRandom.current().nextLong());
    }
}
