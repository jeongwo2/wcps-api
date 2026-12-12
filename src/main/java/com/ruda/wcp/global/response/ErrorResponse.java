package com.ruda.wcp.global.response;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.validation.BindingResult;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ruda.wcp.global.exception.ErrorCode;
import com.ruda.wcp.global.logging.TraceIdFilter;
import com.ruda.wcp.global.response.CommonResponse.FieldErrorDetail;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.response.ErrorResponse
 * 프로그램 목적: 실패 응답을 하나의 형식으로 만든다. 입력값·내부 예외 메시지는 담지 않아 정보 노출을 막는다.
 *  - 업무 설명: { success:false, code, message, fieldErrors, traceId, timestamp, status }
 *    traceId = 서버 로그 검색 키 (사용자 문의 시 전달받아 원인 추적)
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) ErrorCode → 오류 응답 생성  2) 입력 검증 오류(fieldErrors) 포함  3) 기존 CommonResponse 로 호환 변환
 * 코딩 순서 : ① record 필드 정의 → ② 정적 생성 메서드(of / withFieldErrors) → ③ 공통 생성(create) → ④ toApiResponse
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.11.25  WCPS    표준 주석 적용 (동작 변경 없음)
 * ============================================================================
 */
@JsonInclude(JsonInclude.Include.NON_NULL) // null 인 항목은 JSON 에서 제외 (fieldErrors 가 없으면 응답에 표시하지 않음)
public record ErrorResponse(
        boolean success,
        String code,
        String message,
        List<FieldErrorDetail> fieldErrors,
        String traceId,
        LocalDateTime timestamp,
        int status) {

    /**
     * 메소드명 : of
     * 하는 일  : ErrorCode 에 정의된 기본 메시지로 오류 응답 생성
     * @param errorCode 오류 코드
     * @return 필드 오류가 없는 오류 응답
     */
    public static ErrorResponse of(ErrorCode errorCode) {
        return create(errorCode, errorCode.getMessage(), null);
    }

    /**
     * 메소드명 : of
     * 하는 일  : 지정한 메시지로 오류 응답 생성 (메시지가 비어 있으면 ErrorCode 기본 메시지 사용)
     * @param errorCode 오류 코드
     * @param message   사용자에게 보여 줄 메시지
     * @return 오류 응답
     * [주의] 메시지는 화면에 그대로 노출된다 → SQL·경로·예외 내용·입력값 금지
     */
    public static ErrorResponse of(ErrorCode errorCode, String message) {
        return create(errorCode, message == null || message.isBlank() ? errorCode.getMessage() : message, null);
    }

    /**
     * 메소드명 : of
     * 하는 일  : 입력 검증(@Valid) 실패 결과를 필드별 오류 목록으로 변환해 오류 응답 생성
     * @param errorCode     오류 코드 (보통 COM_400)
     * @param bindingResult 검증 실패 결과
     * @return fieldErrors 가 포함된 오류 응답
     */
    public static ErrorResponse of(ErrorCode errorCode, BindingResult bindingResult) {
        // Stream: 오류 목록을 (필드명, 메시지) 쌍으로 변환. 입력값(rejectedValue)은 XSS·개인정보 위험이 있어 담지 않는다
        List<FieldErrorDetail> errors = bindingResult.getFieldErrors().stream()
                .map(error -> new FieldErrorDetail(error.getField(), error.getDefaultMessage()))
                .toList();
        return withFieldErrors(errorCode, errors);
    }

    /**
     * 메소드명 : withFieldErrors
     * 하는 일  : 필드 오류 목록을 포함한 오류 응답 생성
     * @param errorCode 오류 코드
     * @param errors    필드 오류 목록 (없으면 null → JSON 에서 제외)
     * @return 오류 응답
     */
    public static ErrorResponse withFieldErrors(ErrorCode errorCode, List<FieldErrorDetail> errors) {
        return create(errorCode, errorCode.getMessage(), errors);
    }

    // 모든 of/withFieldErrors 가 거치는 공통 생성부: traceId·시각·HTTP 상태를 여기서 한 번만 채운다
    private static ErrorResponse create(ErrorCode errorCode, String message, List<FieldErrorDetail> errors) {
        return new ErrorResponse(false, errorCode.getCode(), message,
                errors == null ? null : List.copyOf(errors), // List.copyOf: 변경 불가 복사본
                TraceIdFilter.currentTraceId(),
                LocalDateTime.now(), errorCode.getStatus().value());
    }

    /**
     * 메소드명 : toApiResponse
     * 하는 일  : 기존 CommonResponse 오류 생성 API 를 쓰는 호출자와의 호환을 위해 CommonResponse 로 변환
     * @return data 가 없는 실패 CommonResponse
     */
    public CommonResponse<Void> toApiResponse() {
        return new CommonResponse<>(success, code, message, null, fieldErrors, traceId);
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 실패 응답 공통 형식 (오류 코드 + 안전한 메시지 + traceId + 필드 오류).
 * - 데이터 흐름: BusinessException/검증 실패 → GlobalExceptionHandler → ErrorResponse.of/withFieldErrors → JSON.
 * - 개선점: TODO:[개선안] CommonResponse.error 와 응답 형식이 겹친다 → 호출자 정리 후 toApiResponse 제거 검토.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) record : 값만 담는 불변 클래스를 한 줄로 선언한다. 생성자·getter·equals 가 자동으로 만들어진다.
 * 2) 오류 응답에 입력값을 넣지 않는 이유 : 입력값에는 개인정보·악성 스크립트가 섞일 수 있어 노출·XSS 위험이 있다.
 * ============================================================================
 */
