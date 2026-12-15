package com.neutec.blog.admin.security;

import java.util.Optional;
import org.jspecify.annotations.NonNull;
import org.springframework.data.domain.AuditorAware;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * 提供稽核欄位（create_user、update_user）使用的使用者 ID。
 *
 * <p>已登入時回傳目前使用者的 ID（{@link Authentication#getName()} 的數值）；未登入或匿名時回傳 {@link #SYSTEM_USER_ID}。
 * 已登入但名稱不是數值時拋出 {@link IllegalStateException}。
 */
@Component("securityAuditorAware")
public class SecurityAuditorAware implements AuditorAware<Long> {

    /** 系統操作（migration、seed、未登入的流程）使用的使用者 ID。 */
    public static final long SYSTEM_USER_ID = 0L;

    /**
     * 取得目前操作者的使用者 ID。
     *
     * @return 使用者 ID；未登入時為 {@link #SYSTEM_USER_ID}
     * @throws IllegalStateException 已登入但名稱不是數值
     */
    @Override
    public @NonNull Optional<Long> getCurrentAuditor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return Optional.of(SYSTEM_USER_ID);
        }
        try {
            return Optional.of(Long.valueOf(authentication.getName()));
        } catch (NumberFormatException e) {
            throw new IllegalStateException(
                    "Authenticated principal name must be the numeric user id: "
                            + authentication.getName(),
                    e);
        }
    }
}
