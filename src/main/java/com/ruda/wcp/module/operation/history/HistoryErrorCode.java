package com.ruda.wcp.module.operation.history;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.history.HistoryErrorCode
 * 프로그램 목적: 변경 이력 조회·복원 업무 오류 코드
 *  - 업무 설명: 접두어 HIS. 공통 오류는 CommonErrorCode 사용.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@RequiredArgsConstructor
public enum HistoryErrorCode implements ErrorCode {

    HISTORY_NOT_FOUND(HttpStatus.NOT_FOUND, "HIS_001", "변경 이력을 찾을 수 없습니다."),
    HISTORY_ALREADY_RESTORED(HttpStatus.CONFLICT, "HIS_002", "이미 복원한 이력입니다."),
    HISTORY_NOT_RESTORABLE(HttpStatus.BAD_REQUEST, "HIS_003", "복원할 수 없는 이력입니다. (공통코드 수정 이력만 복원할 수 있습니다)"),
    RESTORE_TARGET_MISSING(HttpStatus.CONFLICT, "HIS_004", "복원할 대상이 더 이상 없습니다."),
    RESTORE_CONFLICT(HttpStatus.CONFLICT, "HIS_005", "이전 값으로 되돌리면 같은 그룹의 다른 코드값과 중복됩니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
