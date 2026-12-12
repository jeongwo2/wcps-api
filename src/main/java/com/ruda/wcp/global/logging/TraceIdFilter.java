package com.ruda.wcp.global.logging;

import java.io.IOException;
import java.util.UUID;

import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.logging.TraceIdFilter
 * 프로그램 목적: 요청마다 고유 추적 번호(traceId)를 만들어 로그와 응답 헤더에 남겨, 사용자가 본 오류와 서버 로그를 바로 연결한다.
 *  - 업무 설명: 로그 패턴 [%X{traceId}] 로 모든 로그에 자동 출력, 응답 헤더 X-Trace-Id, 응답 본문 traceId.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) traceId 생성  2) MDC 저장(로그 자동 출력)  3) 응답 헤더 설정 + 요청 종료 시 정리
 * 코딩 순서 : ① OncePerRequestFilter 상속 → ② 가장 먼저 실행되도록 순서 지정 → ③ try-finally 로 MDC 정리
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 * [보안] 클라이언트가 보낸 traceId 는 쓰지 않는다: 줄바꿈 등을 넣어 로그를 위조(Log Injection)할 수 있기 때문에 서버에서 새로 만든다.
 */
@Component // Spring Bean 등록 → 서블릿 필터로 자동 적용
@Order(Ordered.HIGHEST_PRECEDENCE) // 가장 먼저 실행: 보안 필터의 401/403 응답에도 traceId 가 붙게 한다
public class TraceIdFilter extends OncePerRequestFilter { // 요청 1건당 정확히 1번만 실행되는 필터

    public static final String MDC_KEY = "traceId";
    public static final String RESPONSE_HEADER = "X-Trace-Id";

    /**
     * 메소드명 : doFilterInternal
     * 하는 일  : traceId 생성 → MDC·응답 헤더 설정 → 다음 필터 실행 → MDC 정리
     * @param request     HTTP 요청
     * @param response    HTTP 응답
     * @param filterChain 다음 필터·Controller 로 넘기는 체인
     * @throws ServletException 서블릿 처리 오류
     * @throws IOException      입출력 오류
     */
    @Override // OncePerRequestFilter 의 추상 메서드 구현
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String traceId = UUID.randomUUID().toString().replace("-", "");
        MDC.put(MDC_KEY, traceId);
        response.setHeader(RESPONSE_HEADER, traceId);
        try {
            filterChain.doFilter(request, response);
        } finally {
            // [주의] 반드시 제거: 서버는 스레드를 재사용(스레드 풀)하므로 지우지 않으면 다음 요청 로그에 이전 traceId 가 찍힌다
            MDC.remove(MDC_KEY);
        }
    }

    // [변경 2026.11.12] 신규: MDC.get(MDC_KEY) 직접 호출을 한 곳으로 모음 (CommonResponse·shared.log 공용)
    /**
     * 메소드명 : currentTraceId
     * 하는 일  : 현재 요청(스레드)의 traceId 반환. 요청 밖(배치·테스트)이면 null
     * @return traceId 또는 null
     */
    public static String currentTraceId() {
        return MDC.get(MDC_KEY);
    }
}

/* ============================================================================
 * [코드 리뷰] 요청 추적 필터. 데이터 흐름: 요청 → TraceIdFilter(MDC 저장) → Security → Controller → 로그·응답에 traceId → finally 정리.
 * - TODO:[개선안] @Async·별도 스레드 작업에서는 MDC 가 자동 전달되지 않는다 → TaskDecorator 로 MDC 복사 필요.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) Filter : Controller 보다 앞에서 모든 요청을 가로채는 관문. 인증·로깅·인코딩 같은 공통 처리를 한다.
 * 2) MDC(ThreadLocal) : 스레드마다 따로 보관되는 저장소. 동시에 여러 요청이 와도 각자의 traceId 가 섞이지 않는다.
 * ============================================================================
 */
