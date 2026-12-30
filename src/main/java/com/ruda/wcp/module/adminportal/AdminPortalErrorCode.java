package com.ruda.wcp.module.adminportal;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** 관리자 포털 보강 업무 오류 코드 (ADP_001, ADP_007 ~ ADP_012). 조직 지정(ADP_002~006)은 system.organization.OrgAssignmentErrorCode. GlobalExceptionHandler 가 응답으로 변환한다. */
@Getter
@RequiredArgsConstructor
public enum AdminPortalErrorCode implements ErrorCode {
    USER_NOT_FOUND(HttpStatus.BAD_REQUEST, "ADP_001", "사용 중인 사용자를 찾을 수 없습니다."),
    CONTENT_NOT_FOUND(HttpStatus.NOT_FOUND, "ADP_007", "대상을 찾을 수 없습니다."),
    INQUIRY_NOT_ANSWERABLE(HttpStatus.CONFLICT, "ADP_008", "답변할 수 없는 상태의 문의입니다. 취소된 문의는 처리할 수 없습니다."),
    INQUIRY_STATUS_INVALID(HttpStatus.CONFLICT, "ADP_009", "현재 상태에서는 요청한 처리 상태로 바꿀 수 없습니다."),
    RUN_NOT_RETRYABLE(HttpStatus.CONFLICT, "ADP_010", "재처리할 수 없는 실행 이력입니다. 실패(FAILED) 건이며 아직 재처리를 요청하지 않아야 합니다."),
    FILE_ALREADY_DELETED(HttpStatus.CONFLICT, "ADP_011", "이미 삭제된 파일입니다."),
    LINK_NOT_ALLOWED(HttpStatus.BAD_REQUEST, "ADP_012", "이동 주소는 앱 내부 경로(/로 시작) 또는 https 주소만 사용할 수 있습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
