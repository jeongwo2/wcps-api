package com.ruda.wcp.module.content.notice;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notice.NoticeCodes
 * 프로그램 목적: 공지 관리 서비스들이 함께 쓰는 상태·범위 코드와 엑셀·이력 상한 상수
 *  - 업무 설명: 저장 상태는 DRAFT/PUBLISHED/HIDDEN/DELETED 4종이다(예약·게시중·종료는 기간으로 계산).
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * 2026.12.22  WCPS    NoticeAdminService 분리에 따라 서비스별 중복 상수를 한 곳으로 모음
 * ============================================================================
 */
public final class NoticeCodes {

    /** 저장 상태: 임시저장 */
    public static final String ST_DRAFT = "DRAFT";
    /** 저장 상태: 게시(예약 포함, 기간으로 구분) */
    public static final String ST_PUBLISHED = "PUBLISHED";
    /** 저장 상태: 숨김 */
    public static final String ST_HIDDEN = "HIDDEN";
    /** 저장 상태: 삭제(논리 삭제) */
    public static final String ST_DELETED = "DELETED";

    /** 공개 범위: 전사 */
    public static final String SCOPE_ALL = "ALL";
    /** 공개 범위: 지정 부서 */
    public static final String SCOPE_DEPT = "DEPT";

    /** 엑셀 시트명(목록·열람 명단 공통) */
    public static final String EXPORT_SHEET = "공지사항";
    /** 엑셀 최대 행 수 */
    public static final int EXPORT_MAX = 10_000;
    /** 변경 이력에 남기는 제목 최대 길이 */
    public static final int HISTORY_TITLE_MAX = 100;

    private NoticeCodes() {
    }
}
