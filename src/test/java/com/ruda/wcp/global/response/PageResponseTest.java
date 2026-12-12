package com.ruda.wcp.global.response;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.ruda.wcp.global.request.PageCondition;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.response.PageResponseTest
 * 프로그램 목적: PageResponse.ofLoaded 가 기존 "count → 0건 조기 반환 → select" 흐름과 동일하게 동작함을 보장한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.12.12  WCPS    최초작성
 * ============================================================================
 */
class PageResponseTest {

    @Test
    @DisplayName("0건이면 목록 쿼리(loader)를 호출하지 않고 빈 페이지를 반환한다")
    void ofLoadedSkipsLoaderWhenEmpty() {
        AtomicInteger loaderCalls = new AtomicInteger();

        PageResponse<String> result = PageResponse.ofLoaded(0, new PageCondition(), () -> {
            loaderCalls.incrementAndGet();
            return List.of("x");
        });

        assertThat(loaderCalls).hasValue(0);
        assertThat(result.content()).isEmpty();
        assertThat(result.totalCount()).isZero();
        assertThat(result.totalPages()).isZero();
    }

    @Test
    @DisplayName("1건 이상이면 loader 결과와 올림 계산된 전체 페이지 수를 반환한다")
    void ofLoadedReturnsLoadedContent() {
        PageCondition condition = new PageCondition();
        condition.setSize(20);

        PageResponse<String> result = PageResponse.ofLoaded(125, condition, () -> List.of("a", "b"));

        assertThat(result.content()).containsExactly("a", "b");
        assertThat(result.totalCount()).isEqualTo(125);
        assertThat(result.totalPages()).isEqualTo(7);
        assertThat(result.page()).isEqualTo(1);
    }
}
