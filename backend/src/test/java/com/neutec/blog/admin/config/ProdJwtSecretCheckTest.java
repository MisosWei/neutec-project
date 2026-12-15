package com.neutec.blog.admin.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class ProdJwtSecretCheckTest {

    private static final String CUSTOM_SECRET = "0123456789abcdef0123456789abcdef";

    @Test
    void prod_rejectsSecretFromEnvFile() throws IOException {
        runner(envFileSecret())
                .withPropertyValues("spring.profiles.active=prod")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void prod_acceptsCustomSecret() {
        runner(CUSTOM_SECRET)
                .withPropertyValues("spring.profiles.active=prod")
                .run(context -> assertThat(context).hasSingleBean(ProdJwtSecretCheck.class));
    }

    @Test
    void dev_acceptsSecretFromEnvFile() throws IOException {
        runner(envFileSecret())
                .withPropertyValues("spring.profiles.active=dev")
                .run(context ->
                        assertThat(context)
                                .hasNotFailed()
                                .doesNotHaveBean(ProdJwtSecretCheck.class));
    }

    private static ApplicationContextRunner runner(String secret) {
        return new ApplicationContextRunner()
                .withBean(
                        JwtProperties.class,
                        () -> new JwtProperties(secret, Duration.ofMinutes(30)))
                .withUserConfiguration(ProdJwtSecretCheck.class);
    }

    private static String envFileSecret() throws IOException {
        Properties env = new Properties();
        try (InputStream in = Files.newInputStream(Path.of("../.env"))) {
            env.load(in);
        }
        return env.getProperty("JWT_SECRET");
    }
}
