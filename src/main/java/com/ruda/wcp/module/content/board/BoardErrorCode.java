package com.ruda.wcp.module.content.board;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.BoardErrorCode
 * 프로그램 목적: 게시판·게시물 관리 업무 오류 코드
 *  - 업무 설명: 접두어 BRD. 공통 오류는 CommonErrorCode 사용.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@RequiredArgsConstructor
public enum BoardErrorCode implements ErrorCode {

    POST_NOT_FOUND(HttpStatus.NOT_FOUND, "BRD_001", "게시물을 찾을 수 없습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
