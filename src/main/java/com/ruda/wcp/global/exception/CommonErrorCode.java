package com.ruda.wcp.global.exception;

import org.springframework.http.HttpStatus;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.exception.CommonErrorCode
 * 프로그램 목적: 모든 업무에 공통으로 생기는 오류(입력 오류, 미인증, 권한 없음, 서버 오류 등)를 한곳에 정의한다.
 *  - 업무 설명: 코드 형식 COM_ + HTTP 상태 번호. 업무 전용 오류는 각 모듈 enum 에 둔다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 요청 오류(400·405·415)  2) 인증·권한 오류(401·403)  3) 충돌·서버 오류(409·500)
 * 코딩 순서 : ① HTTP 상태별 공통 상황 정의 → ② 사용자 메시지 작성 → ③ GlobalExceptionHandler 에서 매핑
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 */
@Getter // getter 자동 생성 → ErrorCode 인터페이스 구현
@RequiredArgsConstructor // (상태, 코드, 메시지) 생성자 자동 생성
public enum CommonErrorCode implements ErrorCode {

    INVALID_INPUT(HttpStatus.BAD_REQUEST, "COM_400", "입력값을 확인해 주세요."),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "COM_401", "로그인이 필요합니다."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "COM_403", "접근 권한이 없습니다."),
    NOT_FOUND(HttpStatus.NOT_FOUND, "COM_404", "요청한 정보를 찾을 수 없습니다."),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "COM_405", "지원하지 않는 요청 방식입니다."),
    CONFLICT(HttpStatus.CONFLICT, "COM_409", "이미 등록되었거나 다른 사용자가 변경한 데이터입니다."),
    UNSUPPORTED_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "COM_415", "지원하지 않는 요청 형식입니다."),
    // 서버 코드와 DB 구조가 어긋난 경우(DDL 미반영). 사용자에게는 DB·테이블 정보를 노출하지 않고, 원인은 서버 로그(traceId)에 남긴다
    SCHEMA_MISMATCH(HttpStatus.SERVICE_UNAVAILABLE, "COM_503", "서비스 점검이 필요합니다. 관리자에게 추적코드와 함께 문의해 주세요."),
    // 500 메시지는 원인을 알려 주지 않는다: 내부 구조가 노출되면 공격에 이용될 수 있다 (원인은 traceId 로 서버 로그에서 확인)
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "COM_500", "일시적인 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}

/* ============================================================================
 * [코드 리뷰] 공통 오류 8종. 데이터 흐름: Spring 예외 → GlobalExceptionHandler 가 이 enum 으로 매핑 → CommonResponse.error.
 * - TODO:[개선안] 메시지는 공통메시지(master/message) 기능 구현 후 메시지 테이블로 이관할 수 있다.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) HTTP 상태 코드 : 4xx = 요청한 쪽 문제(입력·권한), 5xx = 서버 문제. 화면·모니터링이 이 구분으로 대응을 정한다.
 * 2) 401 vs 403 : 401 은 "누구인지 모름(로그인 필요)", 403 은 "누구인지 알지만 권한 없음".
 * ============================================================================
 */
