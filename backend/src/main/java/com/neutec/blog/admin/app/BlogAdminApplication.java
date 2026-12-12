package com.neutec.blog.admin.app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Blog Admin System 啟動類別。
 *
 * <p>掃描範圍：Bean 為 {@code com.neutec.blog.admin}、設定屬性為 {@code config}；Repository 與 Entity 的掃描範圍見
 * {@code config.JpaConfig}。
 */
@SpringBootApplication(scanBasePackages = "com.neutec.blog.admin")
@ConfigurationPropertiesScan(basePackages = "com.neutec.blog.admin.config")
public class BlogAdminApplication {

    /**
     * 啟動後端服務。
     *
     * @param args 啟動參數
     */
    public static void main(String[] args) {
        SpringApplication.run(BlogAdminApplication.class, args);
    }
}
