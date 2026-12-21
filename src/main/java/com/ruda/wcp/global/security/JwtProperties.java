package com.ruda.wcp.global.security;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.security.JwtProperties
 * 프로그램 목적: JWT 쿠키 인증 설정값(비밀키, 토큰 수명, Secure 쿠키 여부)을 application*.yml 에서 읽는다.
 * -----------------------------------------------------------------------
 * 변경이력
 * 2026.12.20  WCPS    최초작성 (SpringBoot_JS_개발환경 표준: JWT + HttpOnly 쿠키)
 * ============================================================================
 * [보안] secret 은 환경변수 WCP_JWT_SECRET 또는 Jasypt ENC(...) 로만 주입한다. 소스·yml 평문 하드코딩 금지.
 *        local/dev 에서 비어 있으면 기동마다 무작위 키를 만든다(재기동 시 기존 토큰 무효). prod 는 비어 있으면 기동을 중단한다.
 */
@ConfigurationProperties(prefix = "wcps.jwt")
public record JwtProperties(String secret, Duration accessTtl, Duration refreshTtl, boolean cookieSecure) {

    /** 설정이 없을 때의 기본값: Access 30분, Refresh 8시간, Secure 쿠키 사용 */
    public JwtProperties {
        accessTtl = accessTtl == null ? Duration.ofMinutes(30) : accessTtl;
        refreshTtl = refreshTtl == null ? Duration.ofHours(8) : refreshTtl;
    }
}
