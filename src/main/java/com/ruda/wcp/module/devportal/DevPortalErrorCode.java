package com.ruda.wcp.module.devportal;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** 개발자 포털 업무 오류 코드 (DVP_001 ~ DVP_011). GlobalExceptionHandler 가 응답으로 변환한다. */
@Getter
@RequiredArgsConstructor
public enum DevPortalErrorCode implements ErrorCode {
    CATALOG_DISABLED(HttpStatus.NOT_FOUND, "DVP_001", "이 환경에서는 개발 명세 조회를 사용할 수 없습니다."),
    TABLE_NOT_FOUND(HttpStatus.NOT_FOUND, "DVP_002", "테이블을 찾을 수 없습니다."),
    STANDARD_DUPLICATED(HttpStatus.CONFLICT, "DVP_003", "이미 등록되었거나 신청 중인 표준입니다. 용어명·컬럼명을 확인해 주세요."),
    DOMAIN_NOT_FOUND(HttpStatus.BAD_REQUEST, "DVP_004", "표준 도메인을 찾을 수 없습니다."),
    REQUEST_NOT_FOUND(HttpStatus.NOT_FOUND, "DVP_005", "표준 신청을 찾을 수 없습니다."),
    REQUEST_NOT_EDITABLE(HttpStatus.CONFLICT, "DVP_006", "보완 요청 또는 반려된 신청만 수정해 다시 신청할 수 있습니다."),
    REQUEST_NOT_REVIEWABLE(HttpStatus.CONFLICT, "DVP_007", "검토할 수 없는 상태입니다. 이미 처리된 신청입니다."),
    REVIEW_COMMENT_REQUIRED(HttpStatus.BAD_REQUEST, "DVP_008", "보완 요청·반려는 검토 의견이 필요합니다."),
    DOC_NOT_FOUND(HttpStatus.NOT_FOUND, "DVP_009", "문서를 찾을 수 없습니다."),
    DOC_DUPLICATED(HttpStatus.CONFLICT, "DVP_010", "같은 유형에 이미 있는 문서 코드입니다."),
    TASK_NOT_FOUND(HttpStatus.NOT_FOUND, "DVP_011", "할 일을 찾을 수 없습니다."),
    REVIEW_NOT_ASSIGNED(HttpStatus.FORBIDDEN, "DVP_012", "다른 담당자에게 지정된 신청입니다."),
    ASSIGNEE_INVALID(HttpStatus.BAD_REQUEST, "DVP_013", "담당자는 데이터 표준 담당자 또는 최고관리자만 지정할 수 있습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
