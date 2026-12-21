package com.ruda.wcp.module.mywork.workitem;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** 내 결재·처리함(PM_DSH_0102) 업무 오류 코드 (WIT_001 ~ WIT_003). 결재 상태 오류는 ApprovalErrorCode(APR_xxx)를 그대로 쓴다. */
@Getter
@RequiredArgsConstructor
public enum WorkItemErrorCode implements ErrorCode {
    SELF_APPROVAL_NOT_ALLOWED(HttpStatus.FORBIDDEN, "WIT_001", "본인이 기안한 문서는 승인할 수 없습니다."), // 직무분리(SoD)
    INVALID_PERIOD(HttpStatus.BAD_REQUEST, "WIT_002", "요청기간의 시작일이 종료일보다 늦습니다."),
    BATCH_SIZE_INVALID(HttpStatus.BAD_REQUEST, "WIT_003", "일괄승인은 1~50건까지 처리할 수 있습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
