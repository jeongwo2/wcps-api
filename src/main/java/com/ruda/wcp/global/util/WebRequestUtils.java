package com.ruda.wcp.global.util;

import java.util.regex.Pattern;

import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpHeaders;

import jakarta.servlet.http.HttpServletRequest;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.util.WebRequestUtils
 * 프로그램 목적: 접속 이력·개인정보 접근 이력에 남길 클라이언트 IP·User-Agent 를 안전하게 꺼낸다.
 *  - 업무 설명: Filter·Interceptor·Controller 에서만 사용한다(Service 에 HttpServletRequest 전달 금지).
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 클라이언트 IP(루프백 통일, 길이 제한)  2) User-Agent(제어 문자 제거, 길이 제한)  3) AJAX 여부
 * 코딩 순서 : ① DB 컬럼 길이 상수 → ② 요청에서 값 추출 → ③ 정리·자르기
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 */
/**
 * 요청 정보 유틸 (접속 이력·개인정보 접근 이력의 IP, User-Agent).
 * Filter·Interceptor·Controller 에서만 사용한다 (Service 에 HttpServletRequest 전달 금지).
 * <p>
 * X-Forwarded-For 를 직접 읽지 않는다 (클라이언트가 위조 가능).
 * Nginx 등 프록시 뒤에서 실제 IP 가 필요하면 {@code server.forward-headers-strategy} 와
 * 신뢰 프록시(internal-proxies) 설정으로 처리하면 {@code getRemoteAddr()} 에 반영된다.
 */
public final class WebRequestUtils {

    /** DB 컬럼 길이: tb_user_lgn_his.connect_ip VARCHAR(45) */
    public static final int IP_MAX_LENGTH = 45;
    /** DB 컬럼 길이: tb_user_lgn_his.user_agent VARCHAR(500) */
    public static final int USER_AGENT_MAX_LENGTH = 500;

    private static final String IPV6_LOOPBACK = "0:0:0:0:0:0:0:1";
    private static final String IPV6_LOOPBACK_SHORT = "::1";
    private static final String IPV4_LOOPBACK = "127.0.0.1";
    private static final String AJAX_HEADER = "X-Requested-With";
    private static final String AJAX_VALUE = "XMLHttpRequest";
    private static final Pattern MOBILE_USER_AGENT = Pattern.compile(
            "Android|iPhone|iPad|iPod|Windows Phone|IEMobile|BlackBerry|webOS|Opera Mini|Opera Mobi",
            Pattern.CASE_INSENSITIVE);

    private WebRequestUtils() {
    }

    /** 클라이언트 IP (IPv6 루프백은 127.0.0.1 로 통일, 최대 45자). */
    public static String getClientIp(HttpServletRequest request) {
        String ip = request.getRemoteAddr();
        if (IPV6_LOOPBACK.equals(ip) || IPV6_LOOPBACK_SHORT.equals(ip)) {
            return IPV4_LOOPBACK;
        }
        return StringUtils.left(ip, IP_MAX_LENGTH);
    }

    /** User-Agent (제어 문자 제거, 최대 500자). 없으면 null. */
    public static String getUserAgent(HttpServletRequest request) {
        String userAgent = request.getHeader(HttpHeaders.USER_AGENT);
        if (StringUtils.isBlank(userAgent)) {
            return null;
        }
        // 로그 위조(CRLF) 방지
        return StringUtils.left(userAgent.replaceAll("\\p{Cntrl}", " "), USER_AGENT_MAX_LENGTH);
    }

    /** AJAX(fetch/XMLHttpRequest) 요청 여부. */
    public static boolean isAjax(HttpServletRequest request) {
        return AJAX_VALUE.equalsIgnoreCase(request.getHeader(AJAX_HEADER));
    }

    /** User-Agent를 기준으로 모바일 브라우저 여부를 판별한다. */
    public static boolean isMobile(HttpServletRequest request) {
        if (request == null) {
            return false;
        }
        String userAgent = getUserAgent(request);
        return userAgent != null && MOBILE_USER_AGENT.matcher(userAgent).find();
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : 1) 클라이언트 IP(루프백 통일, 길이 제한)  2) User-Agent(제어 문자 제거, 길이 제한)  3) AJAX 여부
 * - 데이터 흐름 : HttpServletRequest → IP·UA → 이력 테이블(connect_ip VARCHAR(45), user_agent VARCHAR(500)).
 * - 개선 포인트 : 프록시 뒤 실제 IP 는 server.forward-headers-strategy·신뢰 프록시 설정으로 처리한다(승인 필요).
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) X-Forwarded-For 위조 : 클라이언트가 이 헤더를 마음대로 보낼 수 있다. 신뢰하는 프록시가 설정한 값만 써야 한다.
 * 2) 입력값 길이 제한 : 헤더 값은 사용자가 조작할 수 있어 매우 길 수 있다. DB 컬럼 길이에 맞춰 잘라야 저장 오류를 막는다.
 * ============================================================================
 */
