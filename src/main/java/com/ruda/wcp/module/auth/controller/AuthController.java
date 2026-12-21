package com.ruda.wcp.module.auth.controller;

import lombok.extern.slf4j.Slf4j;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.global.security.JwtCookieService;
import com.ruda.wcp.global.security.JwtTokenProvider;
import com.ruda.wcp.module.auth.dto.request.LoginRequest;
import com.ruda.wcp.module.auth.dto.response.AuthProfile;
import com.ruda.wcp.module.auth.service.AuthService;
import com.ruda.wcp.shared.auth.CurrentUserProvider;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.auth.controller.AuthController
 * 프로그램 목적: CSRF 보호된 JWT(HttpOnly 쿠키) 로그인·재발급·로그아웃을 제공한다. 서버 세션은 만들지 않는다.
 * 주요 기능 : 토큰 발급(CSRF), 로그인, 재발급(refresh), 현재 사용자, 로그아웃
 * 코딩 순서 : 요청 검증 → Service 인증 → 쿠키 기록 → 응답
 * 변경이력 : 2026.11.12 WCPS 최초작성
 *            2026.12.20 WCPS 서버 세션 → JWT 쿠키 전환, refresh 추가 (SpringBoot_JS_개발환경 표준)
 * ============================================================================
 */
@Slf4j
@RestController // 인증 API를 JSON으로 반환한다
@RequestMapping("/api/auth") // 인증 전용 경로
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final CurrentUserProvider currentUserProvider;
    private final JwtCookieService jwtCookieService;
    private final CookieCsrfTokenRepository csrfRepository = CookieCsrfTokenRepository.withHttpOnlyFalse();

    /** CSRF 쿠키 발급을 위해 지연된 토큰을 읽는다. */
    @GetMapping("/csrf")
    public ResponseEntity<CommonResponse<Void>> csrf(CsrfToken token) {
        log.info("[Controller] AuthController.csrf request");
        token.getToken();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(CommonResponse.ok());
    }

    /** 비밀번호 검증 후 Access/Refresh 토큰을 HttpOnly 쿠키로 내려주고 CSRF 토큰을 새로 발급한다. */
    @PostMapping("/login")
    public CommonResponse<AuthProfile> login(@Valid @RequestBody LoginRequest credentials,
            HttpServletRequest request, HttpServletResponse response) {
        log.info("[Controller] AuthController.login request");
        var authenticated = authService.authenticateResult(credentials.loginId(), credentials.password(), com.ruda.wcp.global.util.WebRequestUtils.getClientIp(request));
        AuthProfile profile = authenticated.profile();
        jwtCookieService.writeLoginCookies(request, response, profile.loginId(), authenticated.version(), credentials.rememberMe());
        csrfRepository.saveToken(csrfRepository.generateToken(request), request, response);
        return CommonResponse.ok(profile);
    }

    /**
     * Refresh 쿠키를 검증해 Access/Refresh 를 모두 새로 발급한다(Refresh Token Rotation).
     * 쿠키가 없거나 위조·만료·버전 불일치이면 COM_401 로 응답하고 화면은 로그인으로 이동한다.
     */
    @PostMapping("/refresh")
    public CommonResponse<AuthProfile> refresh(HttpServletRequest request, HttpServletResponse response) {
        log.info("[Controller] AuthController.refresh request");
        JwtTokenProvider.Verified refresh = jwtCookieService.readRefresh(request)
                .orElseThrow(() -> new BusinessException(CommonErrorCode.UNAUTHORIZED));
        var refreshed = authService.refresh(refresh.loginId(), refresh.version());
        jwtCookieService.writeLoginCookies(request, response, refreshed.profile().loginId(), refreshed.version(), refresh.remember());
        return CommonResponse.ok(refreshed.profile());
    }

    /** 현재 로그인 사용자를 조회한다. */
    @GetMapping("/me")
    public CommonResponse<AuthProfile> me() {
        log.info("[Controller] AuthController.me request");
        return CommonResponse.ok(authService.currentProfile(currentUserProvider.getLoginId()));
    }

    /** 토큰 쿠키와 CSRF 쿠키를 폐기한다. */
    @PostMapping("/logout")
    public CommonResponse<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        log.info("[Controller] AuthController.logout request");
        jwtCookieService.clear(request, response);
        csrfRepository.saveToken(null, request, response);
        return CommonResponse.ok();
    }
}

/* [코드 리뷰] 자격 증명을 검증한 다음 JWT 쿠키와 CSRF 토큰을 발급한다.
 * 핵심 개념: HttpOnly 쿠키는 스크립트가 읽지 못해 XSS 로 토큰이 탈취되지 않는다. CSRF 토큰은 쿠키 자동 전송을 악용하는 요청을 막는다. */
