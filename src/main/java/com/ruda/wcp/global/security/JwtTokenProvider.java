package com.ruda.wcp.global.security;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

import com.ruda.wcp.global.util.JwtTokenUtils;
import com.ruda.wcp.global.util.SecureRandomUtils;

import io.jsonwebtoken.Claims;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.security.JwtTokenProvider
 * 프로그램 목적: Access/Refresh 토큰을 발급하고 검증한다. 토큰 종류(typ)를 구분해 Refresh 토큰이 Access 로 쓰이지 않게 한다.
 * 주요 기능 : 1) 비밀키 확정(환경변수, local/dev 는 무작위)  2) 토큰 발급  3) 종류까지 확인한 검증
 * -----------------------------------------------------------------------
 * 변경이력
 * 2026.12.20  WCPS    최초작성
 * ============================================================================
 * [보안] 토큰에는 로그인 ID(sub), 종류(typ), 계정 인증 버전(ver), 로그인 유지 여부(rm)만 담는다. 권한·개인정보는 담지 않는다.
 *        ver 가 DB 의 auth_version 과 다르면(비밀번호 변경·잠금) 서버가 요청을 거부하므로 발급된 토큰을 일괄 무효화할 수 있다.
 */
@Component
public class JwtTokenProvider {

    private static final Logger log = LoggerFactory.getLogger(JwtTokenProvider.class);
    private static final int MIN_SECRET_BYTES = 32;

    static final String CLAIM_TYPE = "typ";
    static final String CLAIM_VERSION = "ver";
    static final String CLAIM_REMEMBER = "rm";

    /** 토큰 종류. 같은 비밀키로 서명하므로 종류 클레임으로 용도를 분리한다 */
    public enum TokenType {
        ACCESS,
        REFRESH
    }

    /** 검증된 토큰의 내용 */
    public record Verified(String loginId, long version, boolean remember) {
    }

    private final JwtProperties properties;
    private final String secret;

    public JwtTokenProvider(JwtProperties properties, Environment environment) {
        this.properties = properties;
        String configured = properties.secret();
        if (configured == null || configured.isBlank()) {
            if (!environment.acceptsProfiles(Profiles.of("local", "dev", "default"))) {
                throw new IllegalStateException("JWT 비밀키(WCP_JWT_SECRET)가 설정되지 않았습니다. 운영 환경에서는 필수입니다.");
            }
            configured = SecureRandomUtils.urlSafeToken(48);
            log.warn("[JWT] 비밀키가 설정되지 않아 기동용 무작위 키를 사용합니다. 재기동하면 로그인이 해제됩니다.");
        }
        if (configured.getBytes(java.nio.charset.StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("JWT 비밀키는 32바이트 이상이어야 합니다.");
        }
        this.secret = configured;
    }

    public JwtProperties properties() {
        return properties;
    }

    /**
     * 메소드명 : issue
     * 하는 일  : 지정한 종류의 토큰을 발급한다. Refresh 는 properties.refreshTtl, Access 는 accessTtl 만큼 유효하다.
     * @param type     ACCESS 또는 REFRESH
     * @param loginId  로그인 ID
     * @param version  계정 인증 버전(auth_version)
     * @param remember 로그인 유지 여부(Refresh 재발급 때 쿠키 수명 유지에 사용)
     * @return 서명된 JWT 문자열
     */
    public String issue(TokenType type, String loginId, long version, boolean remember) {
        Map<String, Object> claims = new HashMap<>();
        claims.put(CLAIM_TYPE, type.name());
        claims.put(CLAIM_VERSION, version);
        claims.put(CLAIM_REMEMBER, remember);
        long ttl = (type == TokenType.ACCESS ? properties.accessTtl() : properties.refreshTtl()).toMillis();
        return JwtTokenUtils.createToken(secret, loginId, claims, ttl);
    }

    /**
     * 메소드명 : verify
     * 하는 일  : 서명·만료·종류를 확인한다. 하나라도 어긋나면 빈 값을 돌려준다(원인은 클라이언트에 구분해 알리지 않는다).
     * @param type  기대하는 종류
     * @param token 쿠키에서 읽은 토큰(null 가능)
     * @return 검증된 내용 또는 빈 값
     */
    public Optional<Verified> verify(TokenType type, String token) {
        if (JwtTokenUtils.validate(secret, token) != JwtTokenUtils.TokenStatus.VALID) {
            return Optional.empty();
        }
        Claims claims = JwtTokenUtils.parseClaims(secret, token);
        if (!type.name().equals(claims.get(CLAIM_TYPE, String.class)) || claims.getSubject() == null) {
            return Optional.empty();
        }
        Number version = claims.get(CLAIM_VERSION, Number.class);
        boolean remember = Boolean.TRUE.equals(claims.get(CLAIM_REMEMBER, Boolean.class));
        return Optional.of(new Verified(claims.getSubject(), version == null ? 0L : version.longValue(), remember));
    }
}
