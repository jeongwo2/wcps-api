package com.ruda.wcp.global.util;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.time.Instant;
import java.util.Date;
import java.util.Map;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.util.JwtTokenUtils
 * 프로그램 목적: HMAC-SHA256 비밀키로 JWT 를 만들고 검증해, 토큰 서명·만료·비밀키 길이 규칙을 한곳에서 강제한다.
 *  - 업무 설명: JWT = 로그인 사용자 정보(subject)와 만료 시각을 담고 서명한 문자열. 서버는 서명으로 위조 여부를 확인한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 토큰 생성(createToken)  2) 상태 검증(VALID/EXPIRED/INVALID)  3) Claims·subject 조회
 * 코딩 순서 : ① 비밀키 길이 검사 → ② 서명 키 생성 → ③ 생성(subject·발급·만료 시각 + HS256 서명) → ④ 파싱·검증
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성 (ACRS JwtTokenUtil 참조)
 * ============================================================================
 * [보안]
 * - 비밀키는 환경변수(${WCP_JWT_SECRET}) 또는 Jasypt ENC(...) 로 주입한다. 소스·yml 평문 하드코딩 금지.
 * - 토큰에 개인정보·권한 원문 등 민감정보를 넣지 않는다 (JWT 본문은 암호화가 아니라 Base64 인코딩이라 누구나 읽을 수 있다).
 * - 토큰 값은 로그에 남기지 않는다.
 * - 인증 방식(세션 vs JWT)과 SecurityConfig 연결은 승인 후 적용한다. 이 클래스는 생성·검증 기능만 제공한다.
 */
public final class JwtTokenUtils {

    /** HS256 최소 키 길이 32바이트(256비트). 짧은 키는 무차별 대입으로 서명 위조가 가능해진다 */
    private static final int MIN_HMAC_SECRET_BYTES = 32;

    /** 토큰 검증 결과. EXPIRED 와 INVALID 를 나눠 화면이 재발급(refresh)과 재로그인을 구분할 수 있게 한다 */
    public enum TokenStatus {
        VALID,
        EXPIRED,
        INVALID
    }

    private JwtTokenUtils() {
    }

    /**
     * 메소드명 : createToken
     * 하는 일  : subject(로그인 ID 등)만 담은 토큰을 생성한다
     * @param secret           HMAC 비밀키 (UTF-8 32바이트 이상)
     * @param subject          토큰 주인 식별값 (예: 로그인 ID)
     * @param expirationMillis 유효 시간(밀리초, 1 이상)
     * @return 서명된 JWT 문자열
     * @throws IllegalArgumentException 비밀키가 짧거나 유효 시간이 0 이하
     */
    public static String createToken(String secret, String subject, long expirationMillis) {
        return createToken(secret, subject, Map.of(), expirationMillis);
    }

    /**
     * 메소드명 : createToken
     * 하는 일  : 추가 Claims 를 포함한 토큰을 생성한다. sub·iat·exp 는 이 메서드가 정하므로 claims 의 같은 키는 덮어쓴다.
     * @param secret           HMAC 비밀키
     * @param subject          토큰 주인 식별값
     * @param claims           추가 정보 (민감정보 금지)
     * @param expirationMillis 유효 시간(밀리초, 1 이상)
     * @return 서명된 JWT 문자열
     * @throws IllegalArgumentException 비밀키가 짧거나 유효 시간이 0 이하
     * <pre>
     *  [사용처] 로그인 성공 처리(module/auth) - 인증 방식 확정 후
     * </pre>
     */
    public static String createToken(String secret, String subject, Map<String, Object> claims, long expirationMillis) {
        if (expirationMillis <= 0) {
            throw new IllegalArgumentException("토큰 유효 시간은 0보다 커야 합니다.");
        }
        Instant now = Instant.now();
        // [주의] setClaims 는 기존 값을 통째로 바꾸므로 반드시 subject·시각 설정보다 먼저 호출한다 (순서가 바뀌면 sub·exp 가 사라짐)
        return Jwts.builder()
                .setClaims(claims)
                .setSubject(subject)
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(now.plusMillis(expirationMillis)))
                .signWith(signingKey(secret), SignatureAlgorithm.HS256) // 알고리즘을 명시해 키 길이에 따라 바뀌지 않게 고정
                .compact();
    }

    /**
     * 메소드명 : validate
     * 하는 일  : 토큰 상태를 확인한다 (서명·형식·만료)
     * @param secret HMAC 비밀키
     * @param token  검사할 토큰 (null·빈 값은 INVALID)
     * @return VALID / EXPIRED(만료) / INVALID(위조·형식 오류)
     * @throws IllegalArgumentException 비밀키 설정 오류 (토큰 문제가 아니라 서버 설정 문제이므로 숨기지 않는다)
     */
    public static TokenStatus validate(String secret, String token) {
        Key key = signingKey(secret);
        if (token == null || token.isBlank()) {
            return TokenStatus.INVALID;
        }
        try {
            parse(key, token);
            return TokenStatus.VALID;
        } catch (ExpiredJwtException e) {
            // 서명은 맞지만 만료됨 → 재발급 대상
            return TokenStatus.EXPIRED;
        } catch (JwtException | IllegalArgumentException e) {
            // 서명 불일치·형식 오류·서명 없는 토큰(alg=none) → 위조 가능성. 토큰 값은 로그에 남기지 않는다
            return TokenStatus.INVALID;
        }
    }

    /**
     * 메소드명 : validateToken
     * 하는 일  : 사용할 수 있는 토큰인지 (VALID 일 때만 true)
     * @param secret HMAC 비밀키
     * @param token  검사할 토큰
     * @return 유효하면 true
     */
    public static boolean validateToken(String secret, String token) {
        return validate(secret, token) == TokenStatus.VALID;
    }

    /**
     * 메소드명 : parseClaims
     * 하는 일  : 토큰을 검증하고 본문(Claims)을 꺼낸다
     * @param secret HMAC 비밀키
     * @param token  토큰
     * @return Claims (sub, iat, exp, 추가 정보)
     * @throws ExpiredJwtException 만료
     * @throws JwtException        서명 불일치·형식 오류
     */
    public static Claims parseClaims(String secret, String token) {
        return parse(signingKey(secret), token);
    }

    /**
     * 메소드명 : getSubject
     * 하는 일  : 토큰 주인 식별값(sub)을 꺼낸다
     * @param secret HMAC 비밀키
     * @param token  토큰
     * @return subject
     * @throws JwtException 검증 실패
     */
    public static String getSubject(String secret, String token) {
        return parseClaims(secret, token).getSubject();
    }

    private static Claims parse(Key key, String token) {
        // parseClaimsJws: 서명된 토큰(JWS)만 허용 → 서명 없는 토큰은 예외로 거부된다
        return Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    private static Key signingKey(String secret) {
        byte[] secretBytes = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
        // 약한(짧은)·기본 비밀키는 서명·검증 전에 거부한다
        if (secretBytes.length < MIN_HMAC_SECRET_BYTES) {
            throw new IllegalArgumentException("JWT 비밀키는 32바이트 이상이어야 합니다.");
        }
        return Keys.hmacShaKeyFor(secretBytes);
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : JWT 생성·검증·조회. 데이터 흐름: 로그인 성공 → createToken → 응답 → 이후 요청 헤더의 토큰 → validate → subject 로 사용자 식별.
 * - 개선 포인트(ACRS 원본 대비) :
 *   1) validateToken 이 RuntimeException 전체를 삼키던 것을 JwtException·IllegalArgumentException 으로 좁힘 (비밀키 설정 오류는 숨기지 않음)
 *   2) 만료(EXPIRED)와 위조(INVALID) 구분, 서명 알고리즘 HS256 고정, 유효 시간 0 이하 거부
 * - TODO:[개선안] 로그아웃·강제 만료가 필요하면 토큰 블랙리스트(Redis 등) 또는 서버 세션 방식이 필요하다 (JWT 는 만료 전 취소 불가).
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) JWT 구조 : "헤더.본문.서명" 3부분. 본문은 누구나 디코딩해 읽을 수 있고, 서명만 비밀키로 만든다 → 위조는 막지만 내용은 숨기지 못한다.
 * 2) 예외 계층(catch 범위) : 넓은 예외(RuntimeException)를 잡으면 설정 오류·버그까지 "토큰 오류"로 숨겨진다. 예상한 예외만 좁게 잡는다.
 * ============================================================================
 */
