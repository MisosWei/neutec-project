package com.neutec.blog.admin.config;

import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class RefreshTokenPropertiesTest {

    private static final Duration HOURS = Duration.ofHours(9);

    @Test
    void rejectsMissingOrNonPositiveExpiration() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new RefreshTokenProperties(null, HOURS, false));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new RefreshTokenProperties(Duration.ZERO, HOURS, false));
    }

    @Test
    void rejectsMissingOrNegativeReuseGrace() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new RefreshTokenProperties(HOURS, null, false));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new RefreshTokenProperties(HOURS, Duration.ofSeconds(-1), false));
    }
}
