package com.ruda.wcp.module.platform.approval;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.platform.approval.ProxyErrorCode
 * 프로그램 목적: 대결 설정의 거부 사유를 화면설계서(APR_LINE_MGT 3.2) 코드로 구분해 화면이 원인별로 안내하게 한다
 * 변경이력
 * 2026.12.29  WCPS    최초작성
 * ============================================================================
 */
@Getter
@RequiredArgsConstructor
public enum ProxyErrorCode implements ErrorCode {
    INVALID_PERIOD(HttpStatus.BAD_REQUEST, "PROXY-E400", "대결 기간은 1일 이상 30일 이하이고, 시작일은 90일 이내여야 합니다."),
    PAST_DATE(HttpStatus.BAD_REQUEST, "PROXY-E400-PAST", "지난 날짜로는 대결을 지정할 수 없습니다."),
    INVALID_USER(HttpStatus.BAD_REQUEST, "PROXY-E400-USER", "본인이 아닌 재직 중인 사람을 대결자로 지정해 주세요."),
    OVERLAP(HttpStatus.CONFLICT, "PROXY-E409-OVERLAP", "겹치는 대결 기간이 있습니다. 기간을 바꾸거나 기존 대결을 수정해 주세요."),
    CYCLE(HttpStatus.CONFLICT, "PROXY-E409-CYCLE", "선택한 사람이 같은 기간에 나에게 대결을 맡겼습니다."),
    CHAIN(HttpStatus.CONFLICT, "PROXY-E409-CHAIN", "선택한 사람은 이 기간에 다른 사람에게 대결을 맡겼습니다."),
    INVALID_STATE(HttpStatus.CONFLICT, "PROXY-E409-STATE", "진행 중인 대결은 종료일과 사유만 바꿀 수 있고, 끝난 대결은 수정할 수 없습니다."),
    VERSION_CONFLICT(HttpStatus.CONFLICT, "PROXY-E409-VERSION", "다른 창에서 먼저 바꿨습니다. 다시 조회해 주세요.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}

/* ============================================================================
 * [코드 리뷰] 대결 업무 오류 코드. 데이터 흐름: ProxyService → BusinessException → GlobalExceptionHandler → 화면.
 * [초보자 핵심 개념] 1) enum 은 정해진 값 목록이다. 2) HTTP 409 는 현재 저장 상태와 충돌한다는 뜻이다.
 * ============================================================================
 */
