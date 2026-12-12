package com.ruda.wcp.global.response;

import java.util.List;


import com.fasterxml.jackson.annotation.JsonInclude;
import com.ruda.wcp.global.exception.ErrorCode;
import com.ruda.wcp.global.logging.TraceIdFilter;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.response.CommonResponse
 * 프로그램 목적: 모든 REST API 응답을 같은 모양으로 맞춰, 화면이 성공·실패를 한 가지 방식으로 처리하게 한다.
 *  - 업무 설명:
 *    성공: { "success": true,  "code": "OK",      "data": {...},                         "traceId": "..." }
 *    실패: { "success": false, "code": "COM_400", "message": "...", "fieldErrors": [...], "traceId": "..." }
 *    traceId = 서버 로그 검색 키 (사용자 문의 시 전달받아 원인 추적)
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 성공 응답 생성(ok)  2) 실패 응답 생성(error)  3) traceId 자동 포함
 * 코딩 순서 : ① record 필드 정의 → ② 정적 생성 메서드 → ③ MDC 에서 traceId 조회
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 */
@JsonInclude(JsonInclude.Include.NON_NULL) // null 인 항목은 JSON 에서 제외 (성공 응답에 message·fieldErrors 미표시)
public record CommonResponse<T>(
        boolean success,
        String code,
        String message,
        T data,
        List<FieldErrorDetail> fieldErrors,
        String traceId) {

    private static final String SUCCESS_CODE = "OK";

    /**
     * 메소드명 : ok
     * 하는 일  : 성공 응답 생성
     * @param data 응답 데이터 (DTO·PageResponse 등)
     * @return success=true, code=OK
     */
    public static <T> CommonResponse<T> ok(T data) { // <T>: 어떤 타입의 data 든 받는 제네릭 메서드
        return new CommonResponse<>(true, SUCCESS_CODE, null, data, null, TraceIdFilter.currentTraceId());
    }

    /** 데이터 없는 성공 응답 (삭제 등). */
    public static CommonResponse<Void> ok() {
        return ok(null);
    }

    /** 실패 응답 (필드 오류 없음). */
    public static CommonResponse<Void> error(ErrorCode errorCode) {
        return error(errorCode, null);
    }

    /**
     * 메소드명 : error
     * 하는 일  : 실패 응답 생성 (GlobalExceptionHandler 전용)
     * @param errorCode   오류 코드
     * @param fieldErrors 입력 검증 오류 목록 (없으면 null → JSON 에서 제외)
     * @return success=false + 코드·메시지
     */
    public static CommonResponse<Void> error(ErrorCode errorCode, List<FieldErrorDetail> fieldErrors) {
        return ErrorResponse.withFieldErrors(errorCode, fieldErrors).toApiResponse();
    }

    /**
     * 입력값 검증 오류 1건. 입력값(rejectedValue)은 개인정보·XSS 위험이 있어 응답에 넣지 않는다.
     *
     * @param field   오류 필드명
     * @param message 오류 메시지
     */
    public record FieldErrorDetail(String field, String message) {
    }
}

/* ============================================================================
 * [코드 리뷰] 공통 응답 형식. 데이터 흐름: Controller → CommonResponse.ok(data) / 예외 처리기 → CommonResponse.error → Jackson → JSON.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) Generic(CommonResponse<T>) : data 의 타입을 사용하는 쪽에서 정한다. CommonResponse<CodeGroupResponse> 처럼 써서 타입 안전성을 지킨다.
 * 2) 정적 팩토리 메서드(ok, error) : new 로 6개 인자를 직접 넣는 실수를 막고, 성공·실패 의도를 이름으로 드러낸다.
 * ============================================================================
 */
