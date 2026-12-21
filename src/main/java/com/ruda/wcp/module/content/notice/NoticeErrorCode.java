package com.ruda.wcp.module.content.notice;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notice.NoticeErrorCode
 * 프로그램 목적: 공지 관리 업무 오류 코드
 *  - 업무 설명: 접두어 NTC. 공통 오류는 CommonErrorCode 사용.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@RequiredArgsConstructor
public enum NoticeErrorCode implements ErrorCode {

    NOTICE_NOT_FOUND(HttpStatus.NOT_FOUND, "NTC_001", "공지를 찾을 수 없습니다."),
    // [변경 2026.12.15] 공지사항 관리(CSM_NOTI_MGT) 오류 코드
    STATE_INVALID(HttpStatus.CONFLICT, "NTC_002", "현재 상태에서는 처리할 수 없습니다."),
    PERIOD_INVALID(HttpStatus.BAD_REQUEST, "NTC_003", "게시 기간이 올바르지 않습니다."),
    BODY_REQUIRED(HttpStatus.BAD_REQUEST, "NTC_004", "본문을 입력해 주세요."),
    TARGET_REQUIRED(HttpStatus.BAD_REQUEST, "NTC_005", "부서 공지는 대상 부서를 1개 이상 선택해야 합니다."),
    DEPT_INVALID(HttpStatus.BAD_REQUEST, "NTC_006", "사용할 수 없는 부서가 포함되어 있습니다."),
    PIN_LIMIT(HttpStatus.CONFLICT, "NTC_007", "상단 고정은 최대 5건입니다."),
    PIN_INVALID(HttpStatus.BAD_REQUEST, "NTC_008", "상단 고정 정보가 올바르지 않습니다."),
    SCAN_BLOCKED(HttpStatus.CONFLICT, "NTC_009", "검사 중이거나 위험한 첨부가 있어 게시할 수 없습니다."),
    FILE_GROUP_INVALID(HttpStatus.BAD_REQUEST, "NTC_010", "첨부 그룹이 올바르지 않습니다."),
    REASON_REQUIRED(HttpStatus.BAD_REQUEST, "NTC_011", "처리 사유를 5~200자로 입력해 주세요."),
    EXPORT_REASON_REQUIRED(HttpStatus.BAD_REQUEST, "NTC_012", "엑셀 사유를 10~200자로 입력해 주세요."),
    EXPORT_TOO_MANY(HttpStatus.BAD_REQUEST, "NTC_013", "엑셀은 최대 10,000건까지 받을 수 있습니다. 기간을 줄여 주세요."),
    PERIOD_RANGE(HttpStatus.BAD_REQUEST, "NTC_014", "조회 기간이 올바르지 않습니다. 최대 366일입니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
