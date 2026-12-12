package com.neutec.blog.admin.dto.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

class PageResponseDtoTest {

    @Test
    void convertsZeroBasedPageToOneBased() {
        PageImpl<String> page = new PageImpl<>(List.of("a", "b"), PageRequest.of(1, 2), 5);

        PageResponseDto<String> response = PageResponseDto.of(page);

        assertThat(response.getItems()).containsExactly("a", "b");
        assertThat(response.getPage()).isEqualTo(2);
        assertThat(response.getSize()).isEqualTo(2);
        assertThat(response.getTotalElements()).isEqualTo(5);
        assertThat(response.getTotalPages()).isEqualTo(3);
    }

    @Test
    void mapsItems() {
        PageImpl<Integer> page = new PageImpl<>(List.of(1, 2), PageRequest.of(0, 10), 2);

        PageResponseDto<String> response = PageResponseDto.of(page, n -> "#" + n);

        assertThat(response.getItems()).containsExactly("#1", "#2");
        assertThat(response.getPage()).isEqualTo(1);
    }
}
