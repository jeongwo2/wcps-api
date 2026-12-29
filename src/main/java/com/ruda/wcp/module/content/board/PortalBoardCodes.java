/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.PortalBoardCodes
 * 프로그램 목적: 사용자 게시판에서 쓰는 상태값·제한값을 한 곳에 모은다(매직 값 금지).
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 게시글 상태 2) 등록 제한 3) 정렬·검색 구분
 * 코딩 순서 : 상수 선언
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    게시판·공지 포털 설계 구현
 * ============================================================================
 */
package com.ruda.wcp.module.content.board;

public final class PortalBoardCodes {

    public static final String STATUS_NORMAL = "NORMAL";     // 게시 중
    public static final String STATUS_DRAFT = "DRAFT";       // 임시저장(본인만)
    public static final String STATUS_PENDING = "PENDING";   // 승인 대기
    public static final String STATUS_BLIND = "BLIND";       // 관리자 숨김
    public static final String STATUS_DELETED = "DELETED";   // 논리 삭제

    public static final String ACTION_DRAFT = "DRAFT";
    public static final String SCOPE_DEPT = "DEPT";

    public static final int DRAFT_LIMIT = 10;                // 게시판당 임시저장 상한
    public static final int POST_LIMIT_PER_MINUTE = 3;       // 도배 방지: 1분 게시글
    public static final int COMMENT_LIMIT_PER_10_SECONDS = 2; // 도배 방지: 10초 댓글
    public static final int COMMENT_PAGE_MAX = 100;
    public static final int DETAIL_COMMENT_MAX = 500;        // 상세 응답에 함께 담는 댓글 상한
    public static final int ATTACH_MAX = 5;

    private PortalBoardCodes() {
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 상수 모음. 데이터 흐름: Service·Mapper 파라미터에서 참조.
 *
 * [초보자 핵심 개념]
 * 1) 상수 : 값의 의미를 이름으로 드러낸다.
 * 2) private 생성자 : 상수 클래스는 객체를 만들지 못하게 막는다.
 * ============================================================================
 */
