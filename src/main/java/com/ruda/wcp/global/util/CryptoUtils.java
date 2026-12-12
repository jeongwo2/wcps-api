package com.ruda.wcp.global.util;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HexFormat;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.util.CryptoUtils
 * 프로그램 목적: KISA 권고 알고리즘(SHA-256, HMAC-SHA256, AES-256-GCM)으로 해시·서명·양방향 암호화를 공통 제공한다.
 *  - 업무 설명: 외부 연계 데이터 암호화, 토큰 서명 등에 사용. 비밀번호 저장은 PasswordEncoder, DB 개인정보 컬럼은 D'Amo 를 사용한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 해시(HashUtils 위임)  2) HMAC 서명·상수 시간 비교  3) AES-GCM 암·복호화
 * 코딩 순서 : ① 키 길이 검사 → ② IV 난수 생성 → ③ 암호화 → ④ IV+암호문 Base64
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 */
/**
 * 암호 유틸 (KISA 권고 알고리즘: SHA-256, HMAC-SHA256, AES-256-GCM).
 * <ul>
 *   <li>비밀번호 저장에는 사용하지 않는다 → Spring Security {@code PasswordEncoder}(BCrypt)</li>
 *   <li>DB 개인정보 컬럼 암호화는 D'Amo API 를 사용한다 (이 유틸로 대체 금지)</li>
 *   <li>키는 호출부가 환경변수·Jasypt 설정에서 주입한다 (하드코딩 금지)</li>
 * </ul>
 * AES 결과 형식: Base64( IV(12바이트) || 암호문+인증태그 ). IV 는 매번 SecureRandom 으로 생성한다.
 */
public final class CryptoUtils {

    private static final String HMAC_SHA_256 = "HmacSHA256";
    private static final String AES = "AES";
    private static final String AES_GCM = "AES/GCM/NoPadding";
    private static final int AES_256_KEY_BYTES = 32;
    private static final int GCM_IV_BYTES = 12;
    private static final int GCM_TAG_BITS = 128;

    private CryptoUtils() {
    }

    /** SHA-256 16진수 (무결성 확인·검색용 해시). null 은 허용하지 않는다. */
    public static String sha256Hex(String value) {
        // 해시 계산 로직은 HashUtils 한 곳에만 둔다 (중복 구현 방지)
        return HashUtils.sha256Hex(value);
    }

    /** HMAC-SHA256 16진수 (서명·위변조 확인). */
    public static String hmacSha256Hex(byte[] key, String value) {
        checkKey(key, 1);
        try {
            Mac mac = Mac.getInstance(HMAC_SHA_256);
            mac.init(new SecretKeySpec(key, HMAC_SHA_256));
            return HexFormat.of().formatHex(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HMAC 계산에 실패했습니다.", e);
        }
    }

    /** 시간 차 공격을 막는 문자열 비교 (토큰·서명 비교용). */
    public static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) {
            return false;
        }
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }

    /** AES-256-GCM 암호화. key 는 32바이트. */
    public static String encryptAes(byte[] key, String plainText) {
        checkKey(key, AES_256_KEY_BYTES);
        byte[] iv = SecureRandomUtils.randomBytes(GCM_IV_BYTES);
        try {
            Cipher cipher = Cipher.getInstance(AES_GCM);
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, AES), new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] encrypted = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(
                    ByteBuffer.allocate(iv.length + encrypted.length).put(iv).put(encrypted).array());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("암호화에 실패했습니다.", e);
        }
    }

    /** AES-256-GCM 복호화. 형식 오류·위변조·키 불일치는 IllegalArgumentException. */
    public static String decryptAes(byte[] key, String cipherText) {
        checkKey(key, AES_256_KEY_BYTES);
        byte[] data;
        try {
            data = Base64.getDecoder().decode(cipherText);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("암호문 형식이 올바르지 않습니다.", e);
        }
        if (data.length <= GCM_IV_BYTES) {
            throw new IllegalArgumentException("암호문 형식이 올바르지 않습니다.");
        }
        try {
            Cipher cipher = Cipher.getInstance(AES_GCM);
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, AES),
                    new GCMParameterSpec(GCM_TAG_BITS, data, 0, GCM_IV_BYTES));
            byte[] plain = cipher.doFinal(data, GCM_IV_BYTES, data.length - GCM_IV_BYTES);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException e) {
            throw new IllegalArgumentException("복호화에 실패했습니다.", e);
        }
    }

    private static void checkKey(byte[] key, int requiredLength) {
        boolean valid = key != null && (requiredLength == 1 ? key.length > 0 : key.length == requiredLength);
        if (!valid) {
            throw new IllegalArgumentException("암호 키 길이가 올바르지 않습니다.");
        }
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : 1) 해시(HashUtils 위임)  2) HMAC 서명·상수 시간 비교  3) AES-GCM 암·복호화
 * - 데이터 흐름 : 평문 → AES-GCM(키, 랜덤 IV) → Base64(IV||암호문+태그) / 복호화 시 태그로 위변조 확인.
 * - 개선 포인트 : 키 관리(교체 주기·보관)는 운영 정책으로 정하고 키는 환경변수·Jasypt 로 주입한다.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) IV(초기화 벡터) : 같은 평문도 매번 다른 암호문이 나오게 하는 난수. 재사용하면 GCM 보안이 깨지므로 매번 새로 만든다.
 * 2) 인증 암호화(GCM) : 암호화와 동시에 위변조 확인 태그를 만든다. 한 글자라도 바뀌면 복호화가 실패한다.
 * ============================================================================
 */
