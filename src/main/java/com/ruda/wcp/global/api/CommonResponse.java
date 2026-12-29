package com.ruda.wcp.global.api;

import java.util.List;

import org.springframework.context.MessageSourceResolvable;


import com.fasterxml.jackson.annotation.JsonInclude;
import com.ruda.wcp.global.exception.ErrorCode;
import com.ruda.wcp.global.logging.TraceIdFilter;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.api.CommonResponse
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

        /** 제약 조건별 사용자용 기본 문구. Spring 기본 문구는 영문이고 정규식 원문이 섞여 화면에 그대로 보이면 안 된다. */
        private static final java.util.Map<String, String> CONSTRAINT_MESSAGES = java.util.Map.ofEntries(
                java.util.Map.entry("NotBlank", "필수 입력 항목입니다."),
                java.util.Map.entry("NotNull", "필수 입력 항목입니다."),
                java.util.Map.entry("NotEmpty", "필수 입력 항목입니다."),
                java.util.Map.entry("Pattern", "허용되지 않는 값입니다."),
                java.util.Map.entry("Size", "허용 길이를 확인해 주세요."),
                java.util.Map.entry("Min", "허용 범위보다 작습니다."),
                java.util.Map.entry("Max", "허용 범위보다 큽니다."),
                java.util.Map.entry("Positive", "1 이상이어야 합니다."),
                java.util.Map.entry("PositiveOrZero", "0 이상이어야 합니다."),
                java.util.Map.entry("Email", "이메일 형식이 아닙니다."),
                java.util.Map.entry("typeMismatch", "형식이 올바르지 않습니다."));

        /** 제약을 알 수 없을 때 쓰는 문구 */
        private static final String DEFAULT_MESSAGE = "올바르지 않은 값입니다.";

        /**
         * 메소드명 : from
         * 하는 일  : 검증 실패 1건을 사용자용 한글 문구로 변환한다. 개발자가 한글 message 를 직접 지정했으면 그대로 쓰고,
         *            Spring 기본(영문·정규식 포함) 문구는 제약 이름(Pattern, Size …)별 문구로 바꾼다.
         * @param field 오류 필드(파라미터)명
         * @param error 검증 실패 정보 (FieldError 또는 파라미터 검증 결과)
         * @return 입력값(rejectedValue)을 담지 않은 오류 1건
         */
        public static FieldErrorDetail from(String field, MessageSourceResolvable error) {
            String own = error.getDefaultMessage();
            if (own != null && own.codePoints().anyMatch(cp -> Character.UnicodeScript.of(cp) == Character.UnicodeScript.HANGUL)
                    && !own.contains("{")) {
                return new FieldErrorDetail(field, own);
            }
            String[] codes = error.getCodes();
            // codes 는 구체적인 것부터 나열된다("Pattern.faqSearch.category" … "Pattern"). 제약 이름은 첫 항목의 앞부분이다.
            String constraint = codes == null || codes.length == 0 ? "" : codes[codes.length - 1];
            if (constraint.contains(".")) {
                constraint = constraint.substring(0, constraint.indexOf('.'));
            }
            return new FieldErrorDetail(field, CONSTRAINT_MESSAGES.getOrDefault(constraint, DEFAULT_MESSAGE));
        }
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
