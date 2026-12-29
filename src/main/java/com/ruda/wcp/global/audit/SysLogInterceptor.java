package com.ruda.wcp.global.audit;

import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.exception.GlobalExceptionHandler;
import com.ruda.wcp.global.logging.TraceIdFilter;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.WebRequestUtils;
import com.ruda.wcp.global.security.CurrentUserProvider;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.audit.SysLogInterceptor
 * 프로그램 목적: API 요청의 시작·종료(처리하지 못한 예외는 오류)를 시스템 로그(tb_sys_log)에 남긴다.
 *  - 업무 설명: 요청 1건 = START + END (+ ERROR). 같은 요청은 trace_id(TraceIdFilter)로 묶어 조회한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) preHandle: START 기록, 시작 시각 보관  2) afterCompletion: END 기록, 500 오류면 ERROR 추가 기록
 * 코딩 순서 : ① 시작 시각 → ② 요청 정보(URL·메서드·IP·로그인 ID) → ③ 종료 시 상태·처리 시간 → ④ 예외 정보
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.12  WCPS    최초작성
 * 2026.11.12  WCPS    global.logging → shared.log 이동 (global ⇄ shared 순환 참조 제거)
 * ============================================================================
 *  - 책임      : /api/** 요청의 시작·종료·오류를 시스템 로그로 남긴다 (기록 자체는 LogRecorder)
 *  - 허용 의존 : global(exception·logging·util), global.security.CurrentUserProvider, global.audit.LogRecorder / module 참조 금지
 *  - 변경 영향 : 모든 API 요청 (요청당 INSERT 2회), tb_sys_log 데이터, GlobalExceptionHandler 500 처리
 */
@RequiredArgsConstructor // final 필드 생성자 주입 (SysLogConfig 에서 생성)
public class SysLogInterceptor implements HandlerInterceptor {

    private static final String START_NANOS_ATTRIBUTE = SysLogInterceptor.class.getName() + ".START";
    /** 컬럼 길이 (DDL 과 일치) */
    private static final int REQ_URL_MAX_LENGTH = 255;
    private static final int EXCEPTION_CLASS_MAX_LENGTH = 255;
    /** TEXT(65,535 byte) 안에 들어가도록 문자 수 제한 (UTF-8 한글 3byte 기준) */
    private static final int LOG_CONTENT_MAX_LENGTH = 20_000;
    private static final int SERVER_ERROR_STATUS = 500;
    private static final long NANOS_PER_MILLI = 1_000_000L;

    private final LogRecorder logRecorder;
    private final CurrentUserProvider currentUserProvider;

    /**
     * 메소드명 : preHandle
     * 하는 일  : 요청 시작 기록 + 처리 시간 계산용 시작 시각 보관
     * @return 항상 true (요청을 막지 않음)
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        request.setAttribute(START_NANOS_ATTRIBUTE, System.nanoTime());
        logRecorder.recordSysLog(base(request, LogRecorder.SYS_LOG_START));
        return true;
    }

    /**
     * 메소드명 : afterCompletion
     * 하는 일  : 요청 종료 기록(응답 상태·처리 시간). 처리하지 못한 예외가 있으면 오류 행을 먼저 기록
     */
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        Long elapsedMs = elapsedMs(request);
        int status = response.getStatus();

        // [1] 오류: GlobalExceptionHandler 가 500 으로 처리한 예외(요청 속성) 또는 처리되지 않고 올라온 예외
        Throwable error = ex != null ? ex : (Throwable) request.getAttribute(GlobalExceptionHandler.UNHANDLED_EXCEPTION_ATTRIBUTE);
        if (error != null) {
            logRecorder.recordSysLog(base(request, LogRecorder.SYS_LOG_ERROR)
                    .set("httpStatus", ex != null ? SERVER_ERROR_STATUS : status)
                    .set("elapsedMs", elapsedMs)
                    .set("errorCode", CommonErrorCode.INTERNAL_ERROR.getCode())
                    .set("exceptionClass", StringUtils.left(error.getClass().getName(), EXCEPTION_CLASS_MAX_LENGTH))
                    // [주의] 스택트레이스는 DB(관리자 조회용)에만 저장하고 응답에는 절대 넣지 않는다
                    .set("logCntnt", StringUtils.left(ExceptionUtils.getStackTrace(error), LOG_CONTENT_MAX_LENGTH))
                    .set("processStatusCode", LogRecorder.PROCESS_OPEN));
        }

        // [2] 종료
        logRecorder.recordSysLog(base(request, LogRecorder.SYS_LOG_END)
                .set("httpStatus", status)
                .set("elapsedMs", elapsedMs));
    }

    // [변경 2026.11.12] 전용 모델(SysLog Builder) → CamelHashMap.set 체이닝, 기록은 shared LogRecorder 로 통합
    /** 공통 항목: traceId·구분·URL(쿼리스트링 제외)·메서드·IP·로그인 ID. */
    private CamelHashMap base(HttpServletRequest request, String logTypeCode) {
        return new CamelHashMap()
                .set("traceId", TraceIdFilter.currentTraceId())
                .set("logTypeCode", logTypeCode)
                // getRequestURI 는 쿼리스트링을 포함하지 않는다 → 검색어 등 개인정보가 로그로 들어가지 않음
                .set("reqUrl", StringUtils.left(request.getRequestURI(), REQ_URL_MAX_LENGTH))
                .set("httpMethod", request.getMethod())
                .set("connectIp", WebRequestUtils.getClientIp(request))
                .set("createdBy", currentUserProvider.findLoginId().orElse(null));
    }

    /** 시작 시각이 없으면(preHandle 미실행) NULL. */
    private static Long elapsedMs(HttpServletRequest request) {
        Object start = request.getAttribute(START_NANOS_ATTRIBUTE);
        if (!(start instanceof Long startNanos)) {
            return null;
        }
        return (System.nanoTime() - startNanos) / NANOS_PER_MILLI;
    }
}

/* ============================================================================
 * [코드 리뷰] API 요청 로그 인터셉터. 데이터 흐름: 요청 → TraceIdFilter → Security → preHandle(START) → Controller
 *             → (예외 시 GlobalExceptionHandler 가 요청 속성에 예외 저장) → afterCompletion(ERROR·END) → tb_sys_log.
 * - Security 필터 뒤에서 동작하므로 인증 실패(401)·CSRF 거부(403)처럼 Controller 에 닿지 않은 요청은 기록되지 않는다.
 *   → 로그인 실패 등은 tb_user_lgn_his 로 기록 (로그인 API 구현 시).
 * - TODO:[개선안] 대량 트래픽 시 비동기 기록·보관 기간(예: 1년) 삭제 배치 필요.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) HandlerInterceptor : Controller 실행 전(preHandle)·후(afterCompletion)에 공통 처리를 끼워 넣는 Spring MVC 장치.
 *    afterCompletion 은 예외가 나도 호출되므로 종료 기록에 적합하다.
 * 2) System.nanoTime : 경과 시간 측정 전용 시계. 서버 시각 변경의 영향을 받지 않아 처리 시간 계산에 쓴다.
 * ============================================================================
 */
