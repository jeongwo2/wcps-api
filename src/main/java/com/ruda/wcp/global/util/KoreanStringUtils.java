package com.ruda.wcp.global.util;

import java.nio.charset.Charset;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.util.KoreanStringUtils
 * 프로그램 목적: 초성 검색, 조사 자동 선택, 바이트 길이 제한 등 한글 전용 문자열 처리를 제공한다.
 *  - 업무 설명: 초성 검색(ㅎㄱㄷ), 메시지 조사(을/를), EUC-KR·UTF-8 바이트 제한 컬럼 저장, 전각 문자 정리에 사용한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 초성 추출  2) 조사 자동 선택  3) 바이트 길이·자르기·전각→반각
 * 코딩 순서 : ① 한글 유니코드 범위 상수 → ② 음절 분해 계산 → ③ 코드포인트 단위 처리
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 */
/**
 * 한글 문자열 유틸 (초성 검색, 조사 자동 선택, 바이트 길이 제한, 전각→반각).
 * 일반 문자열 처리(공백·null·패딩 등)는 commons-lang3 {@code StringUtils} 를 사용한다.
 * <pre>
 * getChosung("홍길동")                         → "ㅎㄱㄷ"
 * withJosa("사과", Josa.EUL_REUL)              → "사과를"
 * byteLength("가a", UTF_8)                     → 4
 * truncateByBytes("가나다", 7, UTF_8)          → "가나"   (글자 중간에서 자르지 않음)
 * toHalfWidth("ＡＢＣ１２３")                   → "ABC123"
 * </pre>
 */
public final class KoreanStringUtils {

    private static final char HANGUL_BEGIN = '가';
    private static final char HANGUL_END = '힣';
    private static final int JONGSEONG_COUNT = 28;
    private static final int JUNGSEONG_JONGSEONG_COUNT = 21 * JONGSEONG_COUNT;
    /** 종성 ㄹ 의 인덱스 ('으로/로' 판단용) */
    private static final int JONGSEONG_RIEUL = 8;
    private static final char[] CHOSUNG = {
        'ㄱ', 'ㄲ', 'ㄴ', 'ㄷ', 'ㄸ', 'ㄹ', 'ㅁ', 'ㅂ', 'ㅃ', 'ㅅ',
        'ㅆ', 'ㅇ', 'ㅈ', 'ㅉ', 'ㅊ', 'ㅋ', 'ㅌ', 'ㅍ', 'ㅎ'
    };
    private static final char FULL_WIDTH_BEGIN = '！';
    private static final char FULL_WIDTH_END = '～';
    private static final int FULL_TO_HALF_OFFSET = 0xFEE0;
    private static final char IDEOGRAPHIC_SPACE = '　';

    /** 받침 유무로 선택하는 조사. */
    public enum Josa {
        EUL_REUL("을", "를"),
        I_GA("이", "가"),
        EUN_NEUN("은", "는"),
        GWA_WA("과", "와"),
        A_YA("아", "야"),
        EURO_RO("으로", "로");

        private final String withJongseong;
        private final String withoutJongseong;

        Josa(String withJongseong, String withoutJongseong) {
            this.withJongseong = withJongseong;
            this.withoutJongseong = withoutJongseong;
        }
    }

    private KoreanStringUtils() {
    }

    /** 한글 음절은 초성으로, 나머지 문자는 그대로. 초성 검색(ㅎㄱㄷ) 비교용. */
    public static String getChosung(String value) {
        if (value == null) {
            return null;
        }
        StringBuilder sb = new StringBuilder(value.length());
        for (char c : value.toCharArray()) {
            sb.append(isHangulSyllable(c) ? CHOSUNG[(c - HANGUL_BEGIN) / JUNGSEONG_JONGSEONG_COUNT] : c);
        }
        return sb.toString();
    }

    /** 마지막 글자 받침에 맞춰 조사를 붙인다. 마지막 글자가 한글이 아니면 "을(를)" 처럼 병기. */
    public static String withJosa(String word, Josa josa) {
        if (word == null || word.isEmpty()) {
            return word;
        }
        char last = word.charAt(word.length() - 1);
        if (!isHangulSyllable(last)) {
            return word + josa.withJongseong + "(" + josa.withoutJongseong + ")";
        }
        int jongseong = (last - HANGUL_BEGIN) % JONGSEONG_COUNT;
        boolean useWithJongseong = jongseong != 0 && !(josa == Josa.EURO_RO && jongseong == JONGSEONG_RIEUL);
        return word + (useWithJongseong ? josa.withJongseong : josa.withoutJongseong);
    }

    /** 문자셋 기준 바이트 길이 (UTF-8 한글 3바이트, EUC-KR/MS949 2바이트). null 은 0. */
    public static int byteLength(String value, Charset charset) {
        return value == null ? 0 : value.getBytes(charset).length;
    }

    /** 최대 바이트 이내로 자른다. 글자(서로게이트 쌍 포함) 중간에서 자르지 않는다. */
    public static String truncateByBytes(String value, int maxBytes, Charset charset) {
        if (value == null || byteLength(value, charset) <= maxBytes) {
            return value;
        }
        StringBuilder sb = new StringBuilder();
        int total = 0;
        int index = 0;
        while (index < value.length()) {
            int codePoint = value.codePointAt(index);
            String ch = new String(Character.toChars(codePoint));
            int size = ch.getBytes(charset).length;
            if (total + size > maxBytes) {
                break;
            }
            sb.append(ch);
            total += size;
            index += Character.charCount(codePoint);
        }
        return sb.toString();
    }

    /** 전각 영문·숫자·기호·공백 → 반각. 한글은 그대로. */
    public static String toHalfWidth(String value) {
        if (value == null) {
            return null;
        }
        StringBuilder sb = new StringBuilder(value.length());
        for (char c : value.toCharArray()) {
            if (c >= FULL_WIDTH_BEGIN && c <= FULL_WIDTH_END) {
                sb.append((char) (c - FULL_TO_HALF_OFFSET));
            } else if (c == IDEOGRAPHIC_SPACE) {
                sb.append(' ');
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    /** 완성형 한글 음절(가~힣) 여부. */
    public static boolean isHangulSyllable(char c) {
        return c >= HANGUL_BEGIN && c <= HANGUL_END;
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : 1) 초성 추출  2) 조사 자동 선택  3) 바이트 길이·자르기·전각→반각
 * - 데이터 흐름 : 문자열 → 문자 단위(유니코드 계산) → 변환 문자열.
 * - 개선 포인트 : 일반 문자열 처리는 commons-lang3 StringUtils 를 사용한다.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 한글 유니코드 구조 : 가(AC00)부터 초성 19 × 중성 21 × 종성 28 순서로 배치되어, 계산만으로 초성·받침을 알 수 있다.
 * 2) 문자 vs 바이트 : 한글 1자는 UTF-8 3바이트, EUC-KR 2바이트. DB 길이가 바이트 기준이면 글자 수가 아닌 바이트로 잘라야 한다.
 * ============================================================================
 */
