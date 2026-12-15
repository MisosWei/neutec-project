package com.neutec.blog.admin.config;

import java.time.Instant;
import java.util.Optional;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.auditing.DateTimeProvider;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * JPA 設定：Repository 與 Entity 的掃描範圍、稽核欄位的自動填寫。
 *
 * <p>稽核使用者由 {@code SecurityAuditorAware} 提供，稽核時間為 UTC 的 {@link Instant}。
 */
@Configuration(proxyBeanMethods = false)
@EnableJpaRepositories(basePackages = "com.neutec.blog.admin.repository")
@EntityScan(basePackages = "com.neutec.blog.admin.entity")
@EnableJpaAuditing(
        auditorAwareRef = "securityAuditorAware",
        dateTimeProviderRef = "auditingDateTimeProvider")
public class JpaConfig {

    /**
     * 提供稽核欄位的時間。
     *
     * @return 目前時間（UTC）
     */
    @Bean
    DateTimeProvider auditingDateTimeProvider() {
        return () -> Optional.of(Instant.now());
    }
}
