package com.neutec.blog.admin.app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Blog Admin System 啟動類別。
 *
 * <p>掃描範圍：Bean 為 {@code com.neutec.blog.admin}、Repository 為 {@code repository}、
 * Entity 為 {@code entity}、設定屬性為 {@code config}。
 */
@SpringBootApplication(scanBasePackages = "com.neutec.blog.admin")
@EnableJpaRepositories(basePackages = "com.neutec.blog.admin.repository")
@EntityScan(basePackages = "com.neutec.blog.admin.entity")
@ConfigurationPropertiesScan(basePackages = "com.neutec.blog.admin.config")
public class BlogAdminApplication {

    public static void main(String[] args) {
        SpringApplication.run(BlogAdminApplication.class, args);
    }
}
