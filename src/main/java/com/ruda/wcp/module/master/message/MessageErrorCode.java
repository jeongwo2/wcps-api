package com.ruda.wcp.module.master.message;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.message.MessageErrorCode
 * 프로그램 목적: 공통메시지 업무 오류 코드
 *  - 업무 설명: 접두어 MSG. 공통 오류는 CommonErrorCode 사용.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@RequiredArgsConstructor
public enum MessageErrorCode implements ErrorCode {

    MESSAGE_NOT_FOUND(HttpStatus.NOT_FOUND, "MSG_001", "공통메시지를 찾을 수 없습니다."),
    MESSAGE_DUPLICATED(HttpStatus.CONFLICT, "MSG_002", "이미 등록된 메시지 코드입니다."),
    PLACEHOLDERS_MISMATCH(HttpStatus.BAD_REQUEST, "MSG_003", "번역 문구에는 한국어와 같은 치환 번호를 사용해 주세요.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
