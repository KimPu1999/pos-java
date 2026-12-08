package com.pos.system;

import com.pos.system.common.api.PageResponse;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;

class PlatformUnitTest {
    @Test void pageResponsePreservesPaginationMetadata() {
        PageResponse<String> response = PageResponse.from(new PageImpl<>(List.of("one"), org.springframework.data.domain.PageRequest.of(1, 10), 11));
        assertThat(response.page()).isEqualTo(1);
        assertThat(response.totalElements()).isEqualTo(11);
        assertThat(response.totalPages()).isEqualTo(2);
    }
}
