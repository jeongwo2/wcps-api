package com.ruda.wcp.module.master.category;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.category.CategoryErrorCode
 * 프로그램 목적: 공통 분류체계 업무 오류 코드
 *  - 업무 설명: 접두어 CTG. 공통 오류는 CommonErrorCode 사용.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@RequiredArgsConstructor
public enum CategoryErrorCode implements ErrorCode {

    CATEGORY_NOT_FOUND(HttpStatus.NOT_FOUND, "CTG_001", "분류를 찾을 수 없습니다."),
    CATEGORY_DUPLICATED(HttpStatus.CONFLICT, "CTG_002", "이미 등록된 분류 코드입니다."),
    PARENT_NOT_FOUND(HttpStatus.BAD_REQUEST, "CTG_003", "존재하지 않는 상위 분류 코드입니다."),
    CATEGORY_CYCLE(HttpStatus.BAD_REQUEST, "CTG_004", "하위 분류를 상위로 지정할 수 없습니다. (순환)"),
    CATEGORY_HAS_CHILDREN(HttpStatus.CONFLICT, "CTG_005", "하위 분류가 있어 삭제할 수 없습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
