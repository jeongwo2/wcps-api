package com.ruda.wcp.module.auth.controller;

import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.util.List;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import jakarta.servlet.SessionCookieConfig;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.module.auth.dto.request.LoginRequest;
import com.ruda.wcp.module.auth.dto.response.AuthProfile;
import com.ruda.wcp.module.auth.service.AuthService;
import com.ruda.wcp.shared.auth.CurrentUserProvider;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.auth.controller.AuthController
 * 프로그램 목적: CSRF 보호된 세션 로그인과 로그아웃을 제공한다.
 * 주요 기능 : 토큰 발급, 로그인, 현재 사용자, 로그아웃
 * 코딩 순서 : 요청 검증 → Service 인증 → 세션 저장 → 응답
 * 변경이력 : 2026.11.12 WCPS 최초작성
 * ============================================================================
 */
@Slf4j
@RestController // 인증 API를 JSON으로 반환한다
@RequestMapping("/api/auth") // 인증 전용 경로
@RequiredArgsConstructor
public class AuthController {
    private static final Duration REMEMBERED_SESSION_DURATION = Duration.ofHours(8);
    private static final int REMEMBERED_SESSION_MAX_INACTIVE_SECONDS = 8 * 60 * 60;
    private static final String DEFAULT_SESSION_COOKIE_NAME = "JSESSIONID";

    private final AuthService authService;
    private final CurrentUserProvider currentUserProvider;
    private final CookieCsrfTokenRepository csrfRepository = CookieCsrfTokenRepository.withHttpOnlyFalse();
    private final HttpSessionSecurityContextRepository contextRepository = new HttpSessionSecurityContextRepository();

    /** CSRF 쿠키 발급을 위해 지연된 토큰을 읽는다. */
    @GetMapping("/csrf")
    public ResponseEntity<CommonResponse<Void>> csrf(CsrfToken token) {
        log.info("[Controller] AuthController.csrf request");
        token.getToken();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(CommonResponse.ok());
    }

    /** 비밀번호 검증 후 세션 식별자를 교체하고 인증 정보를 저장한다. */
    @PostMapping("/login")
    public CommonResponse<AuthProfile> login(@Valid @RequestBody LoginRequest credentials,
            HttpServletRequest request, HttpServletResponse response) {
        log.info("[Controller] AuthController.login request");
        var authenticated = authService.authenticateResult(credentials.loginId(), credentials.password(), com.ruda.wcp.global.util.WebRequestUtils.getClientIp(request));
        AuthProfile profile = authenticated.profile();
        if (request.getSession(false) != null) {
            request.changeSessionId();
        }
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        var authentication = UsernamePasswordAuthenticationToken.authenticated(profile.loginId(), null, java.util.List.of());
        authentication.setDetails(authenticated.version());
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        contextRepository.saveContext(context, request, response);
        csrfRepository.saveToken(csrfRepository.generateToken(request), request, response);
        if (credentials.rememberMe()) {
            persistRememberedSession(request, response);
        }
        return CommonResponse.ok(profile);
    }

    /**
     * 로그인 유지가 선택된 경우에만 브라우저 쿠키와 서버 세션을 8시간으로 제한한다.
     * @param request 인증 세션과 쿠키 정책을 제공하는 요청
     * @param response 세션 쿠키를 기록할 응답
     */
    private void persistRememberedSession(HttpServletRequest request, HttpServletResponse response) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            throw new IllegalStateException("인증 세션을 생성하지 못했습니다.");
        }
        session.setMaxInactiveInterval(REMEMBERED_SESSION_MAX_INACTIVE_SECONDS);

        SessionCookieConfig cookieConfig = request.getServletContext().getSessionCookieConfig();
        String configuredName = cookieConfig.getName();
        String cookieName = configuredName == null || configuredName.isBlank()
                ? DEFAULT_SESSION_COOKIE_NAME
                : configuredName;
        String configuredPath = cookieConfig.getPath();
        String cookiePath = configuredPath == null || configuredPath.isBlank()
                ? request.getContextPath().isBlank() ? "/" : request.getContextPath()
                : configuredPath;

        ResponseCookie.ResponseCookieBuilder cookieBuilder = ResponseCookie.from(cookieName, session.getId())
                .path(cookiePath)
                .httpOnly(true)
                .secure(cookieConfig.isSecure() || request.isSecure())
                .sameSite("Lax")
                .maxAge(REMEMBERED_SESSION_DURATION);
        if (cookieConfig.getDomain() != null && !cookieConfig.getDomain().isBlank()) {
            cookieBuilder.domain(cookieConfig.getDomain());
        }

        String sessionCookie = cookieBuilder.build().toString();
        List<String> otherCookies = response.getHeaders(HttpHeaders.SET_COOKIE).stream()
                .filter(header -> !header.startsWith(cookieName + "="))
                .toList();
        response.setHeader(HttpHeaders.SET_COOKIE, sessionCookie);
        otherCookies.forEach(header -> response.addHeader(HttpHeaders.SET_COOKIE, header));
    }

    /** 현재 세션 사용자를 조회한다. */
    @GetMapping("/me")
    public CommonResponse<AuthProfile> me() {
        log.info("[Controller] AuthController.me request");
        return CommonResponse.ok(authService.currentProfile(currentUserProvider.getLoginId()));
    }

    /** 세션과 CSRF 쿠키를 폐기한다. */
    @PostMapping("/logout")
    public CommonResponse<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        log.info("[Controller] AuthController.logout request");
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
        csrfRepository.saveToken(null, request, response);
        return CommonResponse.ok();
    }
}

/* [코드 리뷰] 자격 증명을 검증한 다음 인증 세션과 CSRF 토큰을 교체한다.
 * 핵심 개념: 세션 ID 교체는 고정 공격을 방지한다. CSRF 토큰은 쿠키 자동 전송을 악용하는 요청을 막는다. */
