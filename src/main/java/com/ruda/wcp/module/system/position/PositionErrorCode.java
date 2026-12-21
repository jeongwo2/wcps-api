package com.ruda.wcp.module.system.position;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.position.PositionErrorCode
 * 프로그램 목적: 직급·직책 기준 관리 업무 오류를 코드(POS_xxx)·HTTP 상태·메시지로 정의한다.
 *  - 업무 설명: 접두어 POS. 공통 오류(COM_xxx)·낙관적 잠금 충돌(COM_409)은 CommonErrorCode 를 사용한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 기준 없음(404)  2) 코드 중복(409)  3) 하위 기준 존재 삭제 불가(409)  4) 적용기간 역전(400)  5) 상위 기준 오류(400)
 * 코딩 순서 : ① 업무 오류 상황 도출 → ② 상태·코드·메시지 정의 → ③ Service 에서 throw
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성
 * ============================================================================
 */
@Getter
@RequiredArgsConstructor
public enum PositionErrorCode implements ErrorCode {

    POSITION_NOT_FOUND(HttpStatus.NOT_FOUND, "POS_001", "직급·직책 기준을 찾을 수 없습니다."),
    POSITION_CODE_DUPLICATED(HttpStatus.CONFLICT, "POS_002", "이미 등록된 기준 코드입니다."),
    POSITION_HAS_CHILDREN(HttpStatus.CONFLICT, "POS_003", "하위 기준이 있어 삭제할 수 없습니다."),
    INVALID_VALID_PERIOD(HttpStatus.BAD_REQUEST, "POS_004", "적용 종료일은 시작일보다 빠를 수 없습니다."),
    INVALID_PARENT(HttpStatus.BAD_REQUEST, "POS_005", "상위 기준이 올바르지 않습니다."),
    INVALID_SYSTEM(HttpStatus.BAD_REQUEST, "POS_006", "적용시스템을 확인해 주세요."),
    GROUP_NOT_FOUND(HttpStatus.CONFLICT, "POS_007", "인사 기준 공통코드 그룹을 먼저 등록해 주세요."),
    NAME_DUPLICATED(HttpStatus.CONFLICT, "POS_008", "같은 구분에 이미 등록된 명칭입니다."),
    POSITION_IN_USE(HttpStatus.CONFLICT, "POS_009", "사용자가 참조하는 기준은 삭제, 코드 변경 또는 사용중지할 수 없습니다.");

    private final HttpStatus status;
    private final String code;
    // [주의] 화면에 그대로 노출되므로 내부 정보(SQL·테이블명·입력값)를 넣지 않는다
    private final String message;
}

/* ============================================================================
 * [코드 리뷰] 직급·직책 기준 업무 오류 5종. 데이터 흐름: Service throw → GlobalExceptionHandler → {success:false, code, message}.
 * [초보 개발자 핵심 개념] 업무 오류는 enum 으로 묶어 오타·중복을 방지하고, 예외 처리기 하나로 응답을 통일한다.
 * ============================================================================
 */
