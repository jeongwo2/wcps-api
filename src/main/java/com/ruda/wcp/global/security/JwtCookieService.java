package com.ruda.wcp.global.security;

import java.time.Duration;
import java.util.Optional;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.security.JwtCookieService
 * 프로그램 목적: JWT 를 HttpOnly 쿠키로 내려주고 읽고 지운다. 쿠키 속성 정책을 한곳에서 강제한다.
 * 정책      : HttpOnly=true, Secure=설정(운영 true), SameSite=Lax, Domain 미지정(Host-Only)
 *             Access 쿠키 Path=컨텍스트 루트, Refresh 쿠키 Path=재발급 엔드포인트로 제한(노출 범위 최소화)
 * -----------------------------------------------------------------------
 * 변경이력
 * 2026.12.20  WCPS    최초작성
 * ============================================================================
 * [보안] 토큰 값은 로그에 남기지 않는다. LocalStorage·SessionStorage 에는 저장하지 않는다.
 */
@Component
public class JwtCookieService {

    public static final String ACCESS_COOKIE = "WCP_AT";
    public static final String REFRESH_COOKIE = "WCP_RT";
    private static final String REFRESH_PATH = "/api/auth/refresh";
    private static final String SAME_SITE = "Lax";

    private final JwtTokenProvider tokenProvider;

    public JwtCookieService(JwtTokenProvider tokenProvider) {
        this.tokenProvider = tokenProvider;
    }

    /**
     * 메소드명 : writeLoginCookies
     * 하는 일  : Access/Refresh 쿠키를 응답에 기록한다. 로그인 유지가 아니면 Refresh 쿠키는 브라우저 종료 시 사라지는 세션 쿠키로 만든다.
     */
    public void writeLoginCookies(HttpServletRequest request, HttpServletResponse response,
            String loginId, long version, boolean remember) {
        JwtProperties props = tokenProvider.properties();
        String access = tokenProvider.issue(JwtTokenProvider.TokenType.ACCESS, loginId, version, remember);
        String refresh = tokenProvider.issue(JwtTokenProvider.TokenType.REFRESH, loginId, version, remember);
        add(response, build(ACCESS_COOKIE, access, contextPath(request), props.accessTtl(), props));
        add(response, build(REFRESH_COOKIE, refresh, contextPath(request) + REFRESH_PATH,
                remember ? props.refreshTtl() : null, props));
    }

    /** 두 쿠키를 즉시 만료시킨다(Max-Age=0). 로그아웃·재발급 실패 시 사용 */
    public void clear(HttpServletRequest request, HttpServletResponse response) {
        JwtProperties props = tokenProvider.properties();
        add(response, build(ACCESS_COOKIE, "", contextPath(request), Duration.ZERO, props));
        add(response, build(REFRESH_COOKIE, "", contextPath(request) + REFRESH_PATH, Duration.ZERO, props));
    }

    public Optional<JwtTokenProvider.Verified> readAccess(HttpServletRequest request) {
        return tokenProvider.verify(JwtTokenProvider.TokenType.ACCESS, cookieValue(request, ACCESS_COOKIE));
    }

    public Optional<JwtTokenProvider.Verified> readRefresh(HttpServletRequest request) {
        return tokenProvider.verify(JwtTokenProvider.TokenType.REFRESH, cookieValue(request, REFRESH_COOKIE));
    }

    private static String cookieValue(HttpServletRequest request, String name) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (name.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private static String contextPath(HttpServletRequest request) {
        String path = request.getContextPath();
        return path == null || path.isBlank() ? "/" : path;
    }

    private static ResponseCookie build(String name, String value, String path, Duration maxAge, JwtProperties props) {
        ResponseCookie.ResponseCookieBuilder builder = ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(props.cookieSecure())
                .sameSite(SAME_SITE)
                .path(path);
        if (maxAge != null) {
            builder.maxAge(maxAge);
        }
        return builder.build();
    }

    private static void add(HttpServletResponse response, ResponseCookie cookie) {
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
