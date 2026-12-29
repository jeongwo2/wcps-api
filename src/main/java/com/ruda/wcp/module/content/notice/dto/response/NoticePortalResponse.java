/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notice.dto.response.NoticePortalResponse
 * 프로그램 목적: 사용자 공지 1건(목록·상세).
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 기존 화면 항목 2) 읽음·첨부 3) 이전/다음
 * 코딩 순서 : @Builder record
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    게시판·공지 포털 설계 구현
 * ============================================================================
 */
package com.ruda.wcp.module.content.notice.dto.response;

import java.time.LocalDateTime;
import java.util.List;

import com.ruda.wcp.module.content.attachment.dto.AttachmentResponse;

import lombok.Builder;

/** noticeId·category·title·body·pinned("Y"/"N")·status·views·createdAt 은 기존 화면 계약이다. */
@Builder
public record NoticePortalResponse(Long noticeId, String category, String title, String body, String pinned, String status,
        Integer views, LocalDateTime createdAt, LocalDateTime publishFrom, String urgent, String scope, String postDeptName,
        boolean newNotice, boolean read, Integer fileCount, List<AttachmentResponse> files, LocalDateTime firstReadAt,
        Boolean firstReadNow, Neighbor prevNotice, Neighbor nextNotice) {

    public record Neighbor(Long noticeId, String title) {
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 공지 응답. 데이터 흐름: Service 조립 → JSON.
 *
 * [초보자 핵심 개념]
 * 1) @Builder : 항목 이름을 지정해 객체를 만든다.
 * 2) 하위 호환 : 기존 필드 이름을 유지하고 새 필드만 추가한다.
 * ============================================================================
 */
