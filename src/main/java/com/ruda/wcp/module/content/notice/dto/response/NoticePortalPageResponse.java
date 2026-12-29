/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notice.dto.response.NoticePortalPageResponse
 * 프로그램 목적: 공지 목록 페이지(필독 분리 선택 가능).
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 페이지 정보 2) 필독
 * 코딩 순서 : of
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    게시판·공지 포털 설계 구현
 * ============================================================================
 */
package com.ruda.wcp.module.content.notice.dto.response;

import java.util.List;

import com.ruda.wcp.global.api.PageCondition;
import com.ruda.wcp.global.api.PageResponse;

/** PageResponse 와 같은 필드 이름에 pinned 만 더한다. */
public record NoticePortalPageResponse(List<NoticePortalResponse> content, long totalCount, int page, int size,
        int totalPages, List<NoticePortalResponse> pinned) {

    public static NoticePortalPageResponse of(List<NoticePortalResponse> content, long totalCount, PageCondition condition,
            List<NoticePortalResponse> pinned) {
        PageResponse<NoticePortalResponse> base = PageResponse.of(content, totalCount, condition);
        return new NoticePortalPageResponse(base.content(), base.totalCount(), base.page(), base.size(), base.totalPages(), pinned);
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 목록 응답. 데이터 흐름: PageResponse 계산 재사용.
 *
 * [초보자 핵심 개념]
 * 1) 재사용 : 총 페이지 계산은 공통 클래스에 맡긴다.
 * 2) 선택 확장 : pinned 는 요청했을 때만 채운다.
 * ============================================================================
 */
