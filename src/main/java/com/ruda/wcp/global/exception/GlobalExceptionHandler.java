package com.ruda.wcp.global.exception;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.core.NestedExceptionUtils;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BindException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.ruda.wcp.global.api.CommonResponse.FieldErrorDetail;
import com.ruda.wcp.global.api.ErrorResponse;
import com.ruda.wcp.global.util.StringUtils;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.exception.GlobalExceptionHandler
 * 프로그램 목적: Controller·Service 에서 발생한 모든 예외를 한곳에서 잡아 공통 응답(ErrorResponse) 형식으로 바꾼다.
 *               내부 정보(스택트레이스·SQL·예외 메시지)가 화면에 노출되지 않게 막는 보안 관문이기도 하다.
 *  - 업무 설명: 응답 = 오류 코드 + 사용자 메시지 + traceId. 원인 분석은 traceId 로 서버 로그를 검색한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 업무 예외 → ErrorCode 응답  2) 입력 검증 실패 → 400 + 필드 오류  3) 그 밖의 예외 → 상태별 공통 코드, 미처리 예외 → 500
 * 코딩 순서 : ① @RestControllerAdvice 선언 → ② 예외 종류별 @ExceptionHandler → ③ 공통 변환(toResponse)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * 2026.11.12  WCPS    500 예외를 시스템 로그로 전달
 * ============================================================================
 * [보안] 로그에 입력값을 남기지 않는다 (개인정보 노출 방지). 새 @RestControllerAdvice 를 추가하지 말고 이 클래스에 추가한다.
 */
@Slf4j // log 필드 자동 생성 (SLF4J 로거)
@RestControllerAdvice // 모든 @RestController 의 예외를 가로채 JSON 으로 응답하는 전역 처리기 Bean
public class GlobalExceptionHandler {

    // [변경 2026.11.12] 요청 속성 이름을 global 에 둔다 → shared.log.SysLogInterceptor 가 읽음 (global → shared 참조 제거)
    /** 500 으로 처리한 예외를 요청 로그 인터셉터에 넘기는 요청 속성 이름 */
    public static final String UNHANDLED_EXCEPTION_ATTRIBUTE = GlobalExceptionHandler.class.getName() + ".UNHANDLED";

    /** MyBatis 예외 메시지에서 매퍼 XML 위치를 찾는 정규식 ("The error may exist in file [경로]"). */
    private static final Pattern MAPPER_FILE = Pattern.compile("The error may exist in file \\[([^\\]]{1,300})\\]");

    /**
     * 메소드명 : handleBusiness
     * 하는 일  : 업무 예외 → ErrorCode 의 상태·코드·메시지로 응답
     * @param ex Service 가 던진 BusinessException
     * @return ErrorCode 에 정의된 HTTP 상태 + 오류 응답
     */
    @ExceptionHandler(BusinessException.class) // 이 예외 타입이 발생하면 이 메서드가 처리
    public ResponseEntity<ErrorResponse> handleBusiness(BusinessException ex) {
        ErrorCode errorCode = ex.getErrorCode();
        // 예상한 업무 오류이므로 WARN, 코드만 기록 (입력값·개인정보 제외)
        log.warn("Business exception: code={}", errorCode.getCode());
        return toResponse(errorCode, null);
    }

    /**
     * 메소드명 : handleBind
     * 하는 일  : @RequestBody(@Valid)·@ModelAttribute(@Valid) 검증 실패 → 400 + 필드별 오류 목록
     * @param ex 검증 실패 예외 (MethodArgumentNotValidException 포함)
     * @return 400 + fieldErrors[{field, message}]
     */
    @ExceptionHandler(BindException.class)
    public ResponseEntity<ErrorResponse> handleBind(BindException ex) {
        // Stream: 오류 목록을 (필드명, 메시지) 쌍으로 변환. 입력값(rejectedValue)은 XSS·개인정보 위험이 있어 담지 않는다
        return ResponseEntity.status(CommonErrorCode.INVALID_INPUT.getStatus())
                .contentType(MediaType.APPLICATION_JSON)
                .body(ErrorResponse.of(CommonErrorCode.INVALID_INPUT, ex.getBindingResult()));
    }

    /**
     * 메소드명 : handleMethodValidation
     * 하는 일  : @PathVariable·@RequestParam 에 붙인 제약(@Positive, @Pattern 등) 검증 실패 → 400 + 필드 오류
     * @param ex 메서드 파라미터 검증 실패 예외
     * @return 400 + fieldErrors (field = 파라미터 이름)
     */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorResponse> handleMethodValidation(HandlerMethodValidationException ex) {
        // flatMap: "파라미터별 오류 목록"의 목록을 하나의 평평한 목록으로 펼친다
        List<FieldErrorDetail> fieldErrors = ex.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(error -> FieldErrorDetail.from(result.getMethodParameter().getParameterName(), error)))
                .toList();
        return toResponse(CommonErrorCode.INVALID_INPUT, fieldErrors);
    }

    /**
     * 메소드명 : handleBadRequest
     * 하는 일  : 형식 오류(JSON 파싱 실패, 타입 불일치 "abc"→Long, 필수 파라미터 누락) → 400
     * @param ex 요청 형식 관련 예외
     * @return 400 (상세 원인은 노출하지 않음)
     */
    @ExceptionHandler({ // 여러 예외를 한 메서드로 처리
            ConstraintViolationException.class,
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class})
    public ResponseEntity<ErrorResponse> handleBadRequest(Exception ex) {
        // [주의] ex.getMessage() 에는 입력값 일부가 들어 있을 수 있어 클래스 이름만 기록한다
        log.debug("Bad request: {}", ex.getClass().getSimpleName());
        return toResponse(CommonErrorCode.INVALID_INPUT, null);
    }

    /** 존재하지 않는 URL → 404. */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(NoResourceFoundException ex) {
        return toResponse(CommonErrorCode.NOT_FOUND, null);
    }

    /** 지원하지 않는 HTTP 메서드 (예: GET 전용 URL 에 POST) → 405. */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethodNotAllowed(HttpRequestMethodNotSupportedException ex) {
        return toResponse(CommonErrorCode.METHOD_NOT_ALLOWED, null);
    }

    /** 지원하지 않는 Content-Type (예: JSON API 에 form 전송) → 415. */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMediaType(HttpMediaTypeNotSupportedException ex) {
        return toResponse(CommonErrorCode.UNSUPPORTED_MEDIA_TYPE, null);
    }

    /** 메서드 보안(@PreAuthorize) 거부 → 403. URL 단위 거부는 Spring Security 필터가 처리한다. */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) {
        return toResponse(CommonErrorCode.FORBIDDEN, null);
    }

    /**
     * 메소드명 : handleDataIntegrity
     * 하는 일  : DB 무결성 제약 위반(동시 등록 UNIQUE 중복, 동시 삭제 FK 위반 등) → 409
     * @param ex DB 제약 위반 예외
     * @return 409 (테이블·제약조건명·값은 노출하지 않음)
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataIntegrity(DataIntegrityViolationException ex) {
        // [주의] 예외 메시지에 SQL·제약조건명·입력값이 들어 있다 → 응답·로그 모두 클래스 이름만 사용
        log.warn("Data integrity violation: {}", ex.getClass().getSimpleName());
        return toResponse(CommonErrorCode.CONFLICT, null);
    }

    /**
     * 메소드명 : handleSchemaMismatch
     * 하는 일  : SQL 문법·컬럼·테이블 오류(BadSqlGrammarException) → 503 + 일반 안내.
     *            대부분 DB 구조 변경(DDL)이 서버보다 늦게 반영된 배포 순서 문제라서 일반 500 과 구분하고, 원인을 한 줄 로그로 요약한다.
     * @param ex      SQL 문법 오류 예외 (원인: Unknown column / Table doesn't exist 등)
     * @param request 현재 요청 (시스템 로그 인터셉터에 예외 전달)
     * @return 503 + 서비스 점검 필요 안내 (DB·테이블 정보는 응답에 넣지 않음)
     */
    @ExceptionHandler(BadSqlGrammarException.class)
    public ResponseEntity<ErrorResponse> handleSchemaMismatch(BadSqlGrammarException ex, HttpServletRequest request) {
        request.setAttribute(UNHANDLED_EXCEPTION_ATTRIBUTE, ex); // tb_sys_log ERROR 행 기록용 (handleUnexpected 와 동일)
        // [주의] 원인(DB 메시지)과 매퍼 XML 위치만 한 줄로 남긴다. SQL 본문·바인딩 값은 남기지 않는다(개인정보 방지). 전체 스택은 DEBUG
        log.error("[DB 스키마 불일치] 서버 코드와 DB 구조가 다릅니다. database/seed/CHANGESQL_*.sql 의 미적용 DDL 섹션을 확인하세요. 원인={}, 매퍼={}",
                StringUtils.sanitizeForLog(NestedExceptionUtils.getMostSpecificCause(ex).getMessage()), mapperFile(ex));
        log.debug("DB schema mismatch stack", ex);
        return toResponse(CommonErrorCode.SCHEMA_MISMATCH, null);
    }

    /** MyBatis 오류 메시지의 "The error may exist in file [...]" 에서 매퍼 XML 경로를 꺼낸다. 없으면 "알 수 없음". */
    private static String mapperFile(BadSqlGrammarException ex) {
        Matcher matcher = MAPPER_FILE.matcher(String.valueOf(ex.getMessage()));
        return matcher.find() ? StringUtils.sanitizeForLog(matcher.group(1)) : "알 수 없음";
    }

    /**
     * 메소드명 : handleUnexpected
     * 하는 일  : 위에서 처리하지 못한 모든 예외 → 500 (최후 방어선)
     * @param ex      예상하지 못한 예외
     * @param request 현재 요청 (시스템 로그 인터셉터에 예외 전달)
     * @return 500 + 일반 안내 메시지
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex, HttpServletRequest request) {
        // [변경 2026.11.12] HttpServletRequest 파라미터 추가 + 요청 속성 설정 (tb_sys_log ERROR 행 기록용)
        // 처리된 예외는 인터셉터 afterCompletion 에 전달되지 않으므로 요청 속성으로 넘겨 tb_sys_log ERROR 행을 남긴다
        request.setAttribute(UNHANDLED_EXCEPTION_ATTRIBUTE, ex);
        // 원인 분석을 위해 스택트레이스는 서버 로그에만 남긴다 (응답에는 절대 포함하지 않음)
        // TODO:[개선안] 예외 메시지에 개인정보가 섞일 수 있으므로 운영 로그 마스킹 정책(logback) 적용을 검토한다
        log.error("Unhandled exception", ex);
        return toResponse(CommonErrorCode.INTERNAL_ERROR, null);
    }

    /**
     * 메소드명 : toResponse
     * 하는 일  : ErrorCode 와 필드 오류 목록을 HTTP 상태가 담긴 ResponseEntity 로 변환 (모든 핸들러의 공통 출구)
     * @param errorCode   오류 코드 (HTTP 상태·코드·메시지)
     * @param fieldErrors 입력 검증 오류 목록 (없으면 null)
     * @return ErrorCode 의 HTTP 상태 + ErrorResponse 본문
     */
    private ResponseEntity<ErrorResponse> toResponse(ErrorCode errorCode, List<FieldErrorDetail> fieldErrors) {
        // 파일 다운로드가 바이너리만 요청해도 업무 오류는 공통 JSON 형식으로 전달한다.
        return ResponseEntity.status(errorCode.getStatus()).contentType(MediaType.APPLICATION_JSON)
                .body(ErrorResponse.withFieldErrors(errorCode, fieldErrors));
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : 예외 → 공통 오류 응답 변환 (업무 오류, 입력 검증 400, 404/405/415, 403, 409, 500).
 * - 데이터 흐름 : Controller/Service 예외 → Spring 이 타입에 맞는 @ExceptionHandler 선택 → ErrorResponse(코드, 메시지, traceId) → JSON.
 * - 개선 포인트 : 인증 실패(401)·CSRF 실패(403)는 Security 필터 단계에서 발생해 여기까지 오지 않는다 → SecurityConfig 의 진입점에서 같은 형식으로 응답.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) AOP 방식의 예외 처리 : 각 Controller 에 try-catch 를 쓰지 않아도 @RestControllerAdvice 가 모든 예외를 가로챈다. 처리 방식이 한곳에 모인다.
 * 2) 구체적인 예외 우선 : Spring 은 발생한 예외와 가장 가까운 타입의 핸들러를 고른다. 그래서 Exception.class 핸들러는 마지막 안전망 역할만 한다.
 * ============================================================================
 */
