package com.ruda.wcp.module.portal;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** 일반사용자 포털(즐겨찾기·서비스 신청·알림함) 업무 오류 코드 (PTL_001 ~ PTL_005). */
@Getter
@RequiredArgsConstructor
public enum PortalErrorCode implements ErrorCode {
    FAVORITE_MENU_INVALID(HttpStatus.BAD_REQUEST, "PTL_001", "즐겨찾기로 등록할 수 없는 메뉴가 포함되어 있습니다."),
    SERVICE_NOT_FOUND(HttpStatus.NOT_FOUND, "PTL_002", "서비스 신청을 찾을 수 없습니다."),
    SERVICE_NOT_CANCELABLE(HttpStatus.CONFLICT, "PTL_003", "취소할 수 없는 상태입니다. 접수 상태에서만 취소할 수 있습니다."),
    SERVICE_NOT_DECIDABLE(HttpStatus.CONFLICT, "PTL_004", "처리할 수 없는 상태입니다. 이미 완료·반려·취소된 신청입니다."),
    COMMENT_REQUIRED(HttpStatus.BAD_REQUEST, "PTL_005", "반려 사유를 입력해 주세요.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
