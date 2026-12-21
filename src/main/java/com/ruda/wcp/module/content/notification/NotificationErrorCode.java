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
    HISTORY_NOT_RETRYABLE(HttpStatus.CONFLICT, "NTF_005", "실패한 발송 건만 재발송을 요청할 수 있습니다."),
    // [변경 2026.12.15] 알림 템플릿 관리(CSM_MSG_TPL) 오류 코드
    VAR_INVALID(HttpStatus.BAD_REQUEST, "NTF_006", "허용되지 않은 변수가 있거나 변수 표기가 닫히지 않았습니다."),
    VAR_REQUIRED(HttpStatus.BAD_REQUEST, "NTF_007", "알림유형의 필수 변수가 본문에 없습니다."),
    URL_INVALID(HttpStatus.BAD_REQUEST, "NTF_008", "이동 URL 은 /pages/ 로 시작하는 내부 경로만 사용할 수 있습니다."),
    SMS_TOO_LONG(HttpStatus.BAD_REQUEST, "NTF_009", "문자 본문은 2,000byte 를 넘을 수 없고 이모지는 사용할 수 없습니다."),
    CHANNEL_INVALID(HttpStatus.BAD_REQUEST, "NTF_010", "채널 구성이 올바르지 않습니다. 사용 채널 1개 이상, 길이·형식을 확인해 주세요."),
    TEMPLATE_STOP_BLOCKED(HttpStatus.CONFLICT, "NTF_011", "긴급 템플릿이거나 대기 중인 발송이 있어 사용중지할 수 없습니다."),
    TEST_NO_ADDRESS(HttpStatus.UNPROCESSABLE_ENTITY, "NTF_012", "본인 수신처가 등록된 채널이 없습니다."),
    TEST_LIMIT(HttpStatus.TOO_MANY_REQUESTS, "NTF_013", "테스트 발송 한도를 넘었습니다. 잠시 후 다시 시도해 주세요."),
    TEST_TARGET_FORBIDDEN(HttpStatus.BAD_REQUEST, "NTF_014", "테스트 발송은 로그인한 본인에게만 보낼 수 있어 수신자 항목을 받지 않습니다."),
    REASON_REQUIRED(HttpStatus.BAD_REQUEST, "NTF_015", "처리 사유를 1~200자로 입력해 주세요."),
    CONFIG_INVALID(HttpStatus.BAD_REQUEST, "NTF_016", "채널 공통 설정 값이 올바르지 않습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
