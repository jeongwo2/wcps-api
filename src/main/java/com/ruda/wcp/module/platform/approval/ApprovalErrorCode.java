package com.ruda.wcp.module.platform.approval;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** 전자결재 상태 전이와 접근 검증에서 사용하는 업무 오류 코드 (APR_001 ~ APR_010, GlobalExceptionHandler 가 응답으로 변환). */
@Getter
@RequiredArgsConstructor
public enum ApprovalErrorCode implements ErrorCode {
    DOCUMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "APR_001", "결재 문서를 찾을 수 없습니다."),
    APPROVER_NOT_FOUND(HttpStatus.BAD_REQUEST, "APR_002", "유효한 결재자를 확인해 주세요."),
    INVALID_STATE(HttpStatus.CONFLICT, "APR_003", "현재 상태에서는 요청한 결재 작업을 수행할 수 없습니다."),
    NOT_CURRENT_APPROVER(HttpStatus.FORBIDDEN, "APR_004", "현재 결재 순서의 결재자가 아닙니다."),
    REJECT_COMMENT_REQUIRED(HttpStatus.BAD_REQUEST, "APR_005", "반려 사유를 입력해 주세요."),
    CONCURRENT_MODIFICATION(HttpStatus.CONFLICT, "APR_006", "다른 사용자가 먼저 처리했습니다. 다시 조회해 주세요."),
    WITHDRAW_NOT_ALLOWED(HttpStatus.CONFLICT, "APR_007", "결재가 시작된 문서는 회수할 수 없습니다."),
    FORM_NOT_FOUND(HttpStatus.BAD_REQUEST, "APR_008", "사용할 수 없는 결재 양식입니다."),
    DELEGATE_NOT_ALLOWED(HttpStatus.BAD_REQUEST, "APR_009", "전결을 지정할 수 없는 결재자입니다."),
    FORM_DATA_INVALID(HttpStatus.BAD_REQUEST, "APR_010", "양식 입력값을 확인해 주세요."),
    EXPORT_LIMIT_EXCEEDED(HttpStatus.BAD_REQUEST, "APR_011", "엑셀은 한 번에 1,000건까지 받을 수 있습니다. 조회 조건을 좁혀 주세요.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
