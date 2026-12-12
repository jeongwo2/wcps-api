package com.ruda.wcp.module.content.notification;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notification.NotificationErrorCode
 * 프로그램 목적: 알림 템플릿·발송 이력 업무 오류 코드
 *  - 업무 설명: 접두어 NTF. 공통 오류는 CommonErrorCode 사용.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@RequiredArgsConstructor
public enum NotificationErrorCode implements ErrorCode {

    TEMPLATE_NOT_FOUND(HttpStatus.NOT_FOUND, "NTF_001", "알림 템플릿을 찾을 수 없습니다."),
    TEMPLATE_DUPLICATED(HttpStatus.CONFLICT, "NTF_002", "이미 등록된 템플릿 코드입니다."),
    TEMPLATE_INVALID_CONTENT(HttpStatus.BAD_REQUEST, "NTF_003", "제목·본문에는 HTML 태그를 사용할 수 없고, 허용된 치환 변수만 사용할 수 있습니다."),
    TEMPLATE_IN_USE(HttpStatus.CONFLICT, "NTF_004", "발송 이력이 있는 템플릿은 삭제할 수 없습니다. 미사용으로 전환해 주세요."),
    HISTORY_NOT_RETRYABLE(HttpStatus.CONFLICT, "NTF_005", "실패한 발송 건만 재발송을 요청할 수 있습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
