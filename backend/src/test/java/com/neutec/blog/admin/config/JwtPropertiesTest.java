package com.neutec.blog.admin.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class JwtPropertiesTest {

    private static final String SECRET = "0123456789abcdef0123456789abcdef";

    @Test
    void acceptsSecretOf32Bytes_andHidesItInToString() {
        JwtProperties properties = new JwtProperties(SECRET, Duration.ofMinutes(30));

        assertThat(properties.toString()).doesNotContain(SECRET);
    }

    @Test
    void rejectsMissingOrShortSecret() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new JwtProperties(null, Duration.ofMinutes(30)));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new JwtProperties(SECRET.substring(1), Duration.ofMinutes(30)))
                .withMessageNotContaining(SECRET.substring(1));
    }

    @Test
    void rejectsMissingOrNonPositiveExpiration() {
        assertThatIllegalArgumentException().isThrownBy(() -> new JwtProperties(SECRET, null));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new JwtProperties(SECRET, Duration.ZERO));
    }
}
