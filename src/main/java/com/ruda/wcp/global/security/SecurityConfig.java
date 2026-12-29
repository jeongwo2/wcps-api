package com.ruda.wcp.global.security;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.security.SecurityConfig
 * 프로그램 목적: 어떤 URL 을 누가 호출할 수 있는지(인증·인가), CSRF·보안 헤더를 한곳에서 정한다. 모든 API 요청이 이 규칙을 먼저 통과한다.
 *  - 업무 설명: 상태 확인·CSRF 발급·로그인만 공개, 내 정보·로그아웃은 인증 필요, 업무 API는 차단
 *               CSRF = 쿠키 XSRF-TOKEN 발급 → 프런트가 X-XSRF-TOKEN 헤더로 전송
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) URL 접근 규칙  2) CSRF 보호  3) 기본 로그인 화면·Basic 인증 비활성 + CSP 보안 헤더
 * 코딩 순서 : ① 공개 경로 상수 → ② SecurityFilterChain Bean (인가 → CSRF → 인증 방식 → 예외 → 헤더) → ③ 기본 사용자 비활성
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * 2026.11.12  WCPS    BCrypt 세션 인증 경로 및 업무 API 차단 적용
 * 2026.12.20  WCPS    서버 세션 → JWT(HttpOnly 쿠키) STATELESS 인증으로 전환, /api/auth/refresh 공개
 * ============================================================================
 * [주의] 공개 경로 추가·CSRF 해제 등 이 파일의 변경은 보안 검토·승인 후에만 한다.
 */
@Configuration // 설정 클래스: 안의 @Bean 메서드 결과를 Spring Bean 으로 등록
@EnableWebSecurity // Spring Security 웹 보안 활성화
@EnableConfigurationProperties(JwtProperties.class) // wcps.jwt.* 설정 바인딩
public class SecurityConfig {

    /** 인증 없이 호출 가능한 경로 (서버 상태 확인용). 추가 시 승인 필요 */
    private static final String[] PUBLIC_PATHS = {
            "/actuator/health",
            "/actuator/info"
    };

    /**
     * 메소드명 : securityFilterChain
     * 하는 일  : 요청이 Controller 에 닿기 전에 거치는 보안 필터 묶음을 구성한다
     * @param http 보안 설정 빌더 (Spring 이 주입)
     * @return 보안 필터 체인
     * @throws Exception 설정 오류
     */
    @Bean // 반환 객체를 Spring Bean 으로 등록
    public SecurityFilterChain securityFilterChain(HttpSecurity http, com.ruda.wcp.global.security.AdminAccessMapper accountMapper,
            JwtCookieService jwtCookieService) throws Exception {
        http
                // [0] 서버 세션을 만들지 않는다(STATELESS). 인증은 Access 쿠키의 JWT 하나만 사용하며 다중 AP 로 확장할 수 있다.
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(new JwtAuthenticationFilter(jwtCookieService), UsernamePasswordAuthenticationFilter.class)
                // [1] 인증 API 외 업무 API는 세션 인증 후 각 Service의 권한 검사를 다시 거친다.
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(PUBLIC_PATHS).permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/auth/csrf").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/account-requests").permitAll()
                        // 재발급·로그아웃은 Access 가 만료돼도 호출돼야 한다(Refresh 쿠키 검증·쿠키 삭제만 수행, CSRF 는 그대로 적용)
                        .requestMatchers(HttpMethod.POST, "/api/auth/refresh").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/logout").permitAll()
                        .requestMatchers("/api/**").access((supplier, context) -> {
                            var authentication = supplier.get();
                            if (authentication == null || !authentication.isAuthenticated()
                                    || authentication instanceof org.springframework.security.authentication.AnonymousAuthenticationToken)
                                return new org.springframework.security.authorization.AuthorizationDecision(false);
                            Long version = accountMapper.sessionVersion(authentication.getName());
                            long expected = authentication.getDetails() instanceof Long number ? number : 0L;
                            return new org.springframework.security.authorization.AuthorizationDecision(version != null && version == expected);
                        })
                        .anyRequest().denyAll())
                // [2] CSRF: 다른 사이트가 로그인된 사용자 브라우저로 몰래 POST 하는 공격을 막는다
                //     withHttpOnlyFalse: 프런트 JS 가 쿠키 토큰을 읽어 헤더로 보내야 하므로 HttpOnly 를 끈다(토큰 전용 쿠키라 안전)
                .csrf(csrf -> csrf
                        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
                // [3] 기본 로그인 화면·Basic 인증·기본 로그아웃 비활성: REST API 이므로 화면 리다이렉트 대신 401 로 응답
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                // [4] 미인증 요청 → 401 상태만 응답 (로그인 페이지로 이동하지 않음)
                // TODO:[개선안] 401/403 응답 본문도 CommonResponse(COM_401/COM_403) 형식으로 맞추는 EntryPoint·AccessDeniedHandler 추가 검토
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                // [5] CSP 헤더: 같은 출처 리소스만 허용, 다른 사이트의 iframe 삽입 금지(클릭재킹 방지)
                .headers(headers -> headers
                        .contentSecurityPolicy(csp -> csp.policyDirectives("default-src 'self'; frame-ancestors 'none'")));
        return http.build();
    }

    // [변경 2026.11.12] 신규: 사용자 등록 임시 비밀번호 BCrypt 해시용 (보안 설정 변경 승인 완료)
    /**
     * 메소드명 : passwordEncoder
     * 하는 일  : 비밀번호 단방향 해시(BCrypt, 솔트 자동 포함) Bean. MD5·SHA-1·SHA-256 직접 해시는 쓰지 않는다
     * @return BCrypt 인코더
     * <pre>
     *  [사용처] UserService.createUser (임시 비밀번호 해시 저장), 이후 로그인 인증
     * </pre>
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * 메소드명 : userDetailsService
     * 하는 일  : 빈 사용자 저장소 등록 → Spring Boot 가 기본 사용자(user/랜덤 비밀번호)를 만들어 로그에 출력하는 것을 막는다
     * @return 사용자가 없는 저장소
     */
    // 자격 증명은 AuthService의 DB 검증으로 처리하고, 토큰은 JwtCookieService 가 쿠키로 전달한다.
    @Bean
    public UserDetailsService userDetailsService() {
        return new InMemoryUserDetailsManager();
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : 인증 경로 허용·업무 API 차단, CSRF 쿠키 방식, 기본 로그인 비활성, CSP 헤더.
 * - 데이터 흐름 : 요청 → TraceIdFilter → Security 필터(CSRF 검사 → 인증 확인 → 인가) → Controller. 실패 시 401/403 즉시 응답.
 * - 개선 포인트 : 메뉴·API 권한 및 데이터 범위를 서버에서 검증하는 정책을 연동한다.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) SecurityFilterChain : Spring Security 는 필터 여러 개를 사슬처럼 연결해 요청을 검사한다. Controller 는 통과한 요청만 받는다.
 * 2) CSRF : 쿠키는 브라우저가 자동으로 보내므로, 악성 사이트도 사용자 권한으로 요청을 보낼 수 있다. 헤더 토큰 확인으로 진짜 화면의 요청만 허용한다.
 * ============================================================================
 */
