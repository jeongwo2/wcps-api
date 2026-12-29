/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.dto.response.PortalBoardInfoResponse
 * 프로그램 목적: 게시판 1건의 작성 정책(글쓰기 화면용).
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 정책 2) 말머리·양식 3) 내 임시저장 수
 * 코딩 순서 : record 선언
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    게시판·공지 포털 설계 구현
 * ============================================================================
 */
package com.ruda.wcp.module.content.board.dto.response;

import java.util.List;

public record PortalBoardInfoResponse(Long id, String name, String description, String scopeType,
        boolean canWrite, boolean canComment, boolean approvalRequired, boolean attachAllowed, boolean anonymousAllowed,
        boolean secretAllowed, boolean categoryRequired, List<String> categories, String templateTitle, String templateBody,
        int maxFileCount, int draftCount) {
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 작성 화면 정책. 데이터 흐름: 게시판 설정 → 응답.
 *
 * [초보자 핵심 개념]
 * 1) 정책 : 게시판마다 다른 허용 규칙.
 * 2) 서버 재검사 : 화면이 버튼을 숨겨도 저장할 때 다시 확인한다.
 * ============================================================================
 */
