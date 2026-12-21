package com.ruda.wcp.global.security;

import java.io.IOException;
import java.util.List;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.security.JwtAuthenticationFilter
 * 프로그램 목적: Access 쿠키의 JWT 를 검증해 요청 스레드의 인증 정보(SecurityContext)를 채운다.
 * 동작      : 유효하면 로그인 ID 를 name, 인증 버전(ver)을 details 로 담은 인증 객체를 저장한다.
 *             유효하지 않으면 아무것도 하지 않으므로 이후 인가 규칙이 401 로 처리한다. 세션은 만들지 않는다(STATELESS).
 * -----------------------------------------------------------------------
 * 변경이력
 * 2026.12.20  WCPS    최초작성
 * ============================================================================
 * [주의] Bean 으로 등록하지 않는다(서블릿 필터에 이중 등록됨). SecurityConfig 가 보안 필터 체인에만 직접 생성해 끼운다.
 *        인증 버전과 계정 상태의 DB 대조는 SecurityConfig 의 /api/** 인가 규칙이 수행한다.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtCookieService cookieService;

    public JwtAuthenticationFilter(JwtCookieService cookieService) {
        this.cookieService = cookieService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (SecurityContextHolder.getContext().getAuthentication() == null) {
            cookieService.readAccess(request).ifPresent(verified -> {
                var authentication = UsernamePasswordAuthenticationToken.authenticated(verified.loginId(), null, List.of());
                authentication.setDetails(verified.version());
                SecurityContext context = SecurityContextHolder.createEmptyContext();
                context.setAuthentication(authentication);
                SecurityContextHolder.setContext(context);
            });
        }
        chain.doFilter(request, response);
    }
}
