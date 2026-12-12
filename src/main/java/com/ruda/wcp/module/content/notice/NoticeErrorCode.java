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

    NOTICE_NOT_FOUND(HttpStatus.NOT_FOUND, "NTC_001", "공지를 찾을 수 없습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
