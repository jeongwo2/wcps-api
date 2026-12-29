package com.ruda.wcp.module.content.board;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.BoardErrorCode
 * 프로그램 목적: 게시판·게시물 관리 업무 오류 코드
 *  - 업무 설명: 접두어 BRD. 공통 오류는 CommonErrorCode 사용.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@RequiredArgsConstructor
public enum BoardErrorCode implements ErrorCode {

    POST_NOT_FOUND(HttpStatus.NOT_FOUND, "BRD_001", "게시물을 찾을 수 없습니다."),
    // [변경 2026.12.15] 게시판 관리(CSM_BRD_MGT) 오류 코드 BRD_002~016 추가.
    // 게시판 설정은 002~003·008~009·013~016, 게시물·댓글 조치는 004~007·010~012
    CODE_DUPLICATE(HttpStatus.CONFLICT, "BRD_002", "이미 사용 중인 게시판 코드입니다."),
    TYPE_LOCKED(HttpStatus.CONFLICT, "BRD_003", "게시물이 있는 게시판은 유형을 바꿀 수 없습니다."),
    STATE_INVALID(HttpStatus.CONFLICT, "BRD_004", "현재 상태에서는 처리할 수 없습니다."),
    PIN_LIMIT(HttpStatus.CONFLICT, "BRD_005", "상단 고정 상한을 넘었거나 고정이 허용되지 않은 게시판입니다."),
    OWNER_OTHER_SCREEN(HttpStatus.CONFLICT, "BRD_006", "이 게시판 글은 전용 관리 화면에서 처리합니다."),
    REASON_REQUIRED(HttpStatus.BAD_REQUEST, "BRD_007", "처리 사유를 10자 이상 200자 이하로 입력해 주세요."),
    AUTHOR_RULE(HttpStatus.BAD_REQUEST, "BRD_008", "권한 규칙(관리 > 쓰기·댓글 > 읽기)에 맞지 않습니다."),
    BOARD_NOT_FOUND(HttpStatus.NOT_FOUND, "BRD_009", "게시판을 찾을 수 없습니다."),
    COMMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "BRD_010", "댓글을 찾을 수 없습니다."),
    PERIOD_INVALID(HttpStatus.BAD_REQUEST, "BRD_011", "조회 기간이 올바르지 않습니다(최대 1년)."),
    EXPORT_TOO_MANY(HttpStatus.BAD_REQUEST, "BRD_012", "엑셀은 10,000건까지 받을 수 있습니다. 조건을 좁혀 주세요."),
    ROLE_INVALID(HttpStatus.BAD_REQUEST, "BRD_013", "사용할 수 없는 권한그룹이 포함되어 있습니다."),
    TYPE_UNSUPPORTED(HttpStatus.BAD_REQUEST, "BRD_014", "지원하지 않는 게시판 유형입니다."),
    EMPTY_AUTHORS(HttpStatus.BAD_REQUEST, "BRD_015", "권한이 하나도 없으면 포털에 보이지 않습니다. 확인 후 다시 저장해 주세요."),
    PIN_MAX_BELOW(HttpStatus.CONFLICT, "BRD_016", "고정 상한이 현재 고정된 글 수보다 작습니다."),
    // 사용자 게시판(CMN_BRD_POST)
    WRITE_DENIED(HttpStatus.FORBIDDEN, "BRD_017", "이 게시판에 글을 쓸 권한이 없습니다."),
    COMMENT_DENIED(HttpStatus.FORBIDDEN, "BRD_018", "댓글을 쓸 수 없는 글입니다."),
    POLICY_VIOLATION(HttpStatus.BAD_REQUEST, "BRD_019", "이 게시판에서 허용하지 않는 설정입니다."),
    CATEGORY_INVALID(HttpStatus.BAD_REQUEST, "BRD_020", "말머리를 확인해 주세요."),
    DEPT_INVALID(HttpStatus.BAD_REQUEST, "BRD_021", "내 소속 부서만 선택할 수 있습니다."),
    BODY_REQUIRED(HttpStatus.BAD_REQUEST, "BRD_022", "본문을 입력해 주세요."),
    DRAFT_LIMIT(HttpStatus.CONFLICT, "BRD_023", "임시저장은 게시판당 10건까지입니다."),
    TOO_MANY_REQUESTS(HttpStatus.TOO_MANY_REQUESTS, "BRD_024", "잠시 후 다시 등록해 주세요."),
    REPLY_DEPTH(HttpStatus.BAD_REQUEST, "BRD_025", "답글에는 답글을 달 수 없습니다."),
    OWN_POST_LIKE(HttpStatus.BAD_REQUEST, "BRD_026", "내 글은 추천할 수 없습니다."),
    VERSION_CONFLICT(HttpStatus.CONFLICT, "BRD_027", "다른 곳에서 먼저 수정했습니다. 최신 내용을 확인해 주세요.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
