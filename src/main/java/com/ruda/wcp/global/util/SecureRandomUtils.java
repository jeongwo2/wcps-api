package com.ruda.wcp.global.util;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.util.SecureRandomUtils
 * 프로그램 목적: 인증번호·임시 비밀번호·토큰 등 보안용 난수를 예측 불가능하게 생성한다.
 *  - 업무 설명: java.util.Random·Math.random 은 예측 가능해 보안 용도로 금지(KISA). 모든 보안 난수는 이 유틸을 쓴다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 숫자 인증번호  2) 임시 비밀번호(4종 문자 포함)  3) 토큰·난수 바이트
 * 코딩 순서 : ① SecureRandom 단일 인스턴스 → ② 길이 검증 → ③ 문자 선택·섞기
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 */
/**
 * 보안 난수 유틸 (java.util.Random·Math.random 사용 금지 → 이 유틸 사용).
 * <pre>
 * numericCode(6)          → "048213"  (본인확인·OTP 인증번호)
 * temporaryPassword(12)   → 영대·영소·숫자·특수문자 각 1자 이상 포함
 * urlSafeToken(32)        → Base64URL 토큰 (비밀번호 재설정 링크 등)
 * randomHex(16)           → 32자리 16진수
 * </pre>
 */
public final class SecureRandomUtils {

    private static final SecureRandom RANDOM = new SecureRandom();

    private static final String UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String LOWER = "abcdefghijkmnopqrstuvwxyz";
    private static final String DIGIT = "23456789";
    private static final String SPECIAL = "!@#$%^&*";
    private static final String ALL = UPPER + LOWER + DIGIT + SPECIAL;
    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int MAX_LENGTH = 1024;

    private SecureRandomUtils() {
    }

    /** 0~9 로 구성된 length 자리 숫자 (앞자리 0 허용). */
    public static String numericCode(int length) {
        checkLength(length, 1);
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(RANDOM.nextInt(10));
        }
        return sb.toString();
    }

    /** 임시 비밀번호 (최소 8자, 영대·영소·숫자·특수문자 각 1자 이상, 혼동 문자 0/O/1/l/I 제외). */
    public static String temporaryPassword(int length) {
        checkLength(length, MIN_PASSWORD_LENGTH);
        List<Character> chars = new ArrayList<>(length);
        chars.add(pick(UPPER));
        chars.add(pick(LOWER));
        chars.add(pick(DIGIT));
        chars.add(pick(SPECIAL));
        while (chars.size() < length) {
            chars.add(pick(ALL));
        }
        Collections.shuffle(chars, RANDOM);
        StringBuilder sb = new StringBuilder(length);
        chars.forEach(sb::append);
        return sb.toString();
    }

    /** byteLength 바이트 난수 → Base64URL(패딩 없음). */
    public static String urlSafeToken(int byteLength) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes(byteLength));
    }

    /** byteLength 바이트 난수 → 16진수 문자열. */
    public static String randomHex(int byteLength) {
        return HexFormat.of().formatHex(randomBytes(byteLength));
    }

    /** byteLength 바이트 난수 (IV·salt 등). */
    public static byte[] randomBytes(int byteLength) {
        checkLength(byteLength, 1);
        byte[] bytes = new byte[byteLength];
        RANDOM.nextBytes(bytes);
        return bytes;
    }

    private static char pick(String source) {
        return source.charAt(RANDOM.nextInt(source.length()));
    }

    private static void checkLength(int length, int min) {
        if (length < min || length > MAX_LENGTH) {
            throw new IllegalArgumentException("길이는 " + min + " ~ " + MAX_LENGTH + " 사이여야 합니다.");
        }
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : 1) 숫자 인증번호  2) 임시 비밀번호(4종 문자 포함)  3) 토큰·난수 바이트
 * - 데이터 흐름 : 길이 → SecureRandom → 문자/바이트 → 문자열(Base64URL·16진수).
 * - 개선 포인트 : 임시 비밀번호는 발급 후 첫 로그인 시 변경을 강제하는 정책과 함께 쓴다.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) SecureRandom vs Random : Random 은 시작값을 알면 다음 값을 계산할 수 있다. SecureRandom 은 운영체제 엔트로피를 써서 예측할 수 없다.
 * 2) Collections.shuffle : 필수 문자를 앞에 넣은 뒤 섞어서, 문자 종류의 위치를 예측할 수 없게 만든다.
 * ============================================================================
 */
