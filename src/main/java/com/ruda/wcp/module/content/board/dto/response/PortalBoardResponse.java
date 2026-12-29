/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.dto.response.PortalBoardResponse
 * 프로그램 목적: 게시판 탭 1건.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 이름 2) 글 수 3) 쓰기·댓글 가능 여부
 * 코딩 순서 : from(row)
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    게시판·공지 포털 설계 구현
 * ============================================================================
 */
package com.ruda.wcp.module.content.board.dto.response;

import com.ruda.wcp.global.util.CamelHashMap;

/** id·name 은 기존 화면 계약이므로 이름을 바꾸지 않는다. */
public record PortalBoardResponse(Long id, String name, String description, String type, String scopeType,
        int postCount, int newCount, boolean canWrite, boolean canComment) {

    public static PortalBoardResponse from(CamelHashMap row) {
        return new PortalBoardResponse(row.getLong("boardId"), row.getString("boardNm"), row.getString("boardDesc"),
                row.getString("boardTypeCode"), row.getString("scopeTypeCode"), row.getInt("postCnt", 0),
                row.getInt("newCnt", 0), "Y".equals(row.getString("writeYn")), "Y".equals(row.getString("commentYn")));
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 탭 표시 데이터. 데이터 흐름: CamelHashMap → record → JSON.
 *
 * [초보자 핵심 개념]
 * 1) 정적 팩터리 from : DB 행을 응답 객체로 바꾸는 규칙을 한 곳에 둔다.
 * 2) boolean 변환 : DB 의 Y/N 을 화면용 참·거짓으로 바꾼다.
 * ============================================================================
 */
