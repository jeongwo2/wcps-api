package com.ruda.wcp.global.util;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.regex.Pattern;

import org.apache.commons.lang3.StringUtils;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.util.KoreanValidationUtils
 * 프로그램 목적: 사업자·법인·주민등록번호, 전화번호, 이메일, 우편번호 등 국내 번호 형식을 검증한다.
 *  - 업무 설명: DTO 입력 검증은 Bean Validation 을 우선 쓰고, 이 유틸은 서비스·배치에서 재검증할 때 쓴다. 주민번호는 법령 근거가 있을 때만 처리한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 사업자·법인번호 검증번호 확인  2) 주민·외국인번호 형식·생년월일  3) 연락처·이메일·우편번호 형식
 * 코딩 순서 : ① 정규식 상수 → ② 형식 검사 → ③ 가중치 합으로 검증번호 계산
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 */
/**
 * 국내 식별번호·연락처 형식 검증. 하이픈은 있어도 없어도 된다.
 * <pre>
 * isValidBizNo("220-81-62517")       → 사업자등록번호 검증번호 확인
 * isValidCorpNo("110111-1234567")    → 법인등록번호 검증번호 확인
 * isValidResidentNo("900101-1234567") → 주민·외국인등록번호 형식·생년월일 확인
 * isValidMobile("010-1234-5678"), isValidTel("02-123-4567"), isValidEmail(...), isValidZipCode("06236")
 * </pre>
 * 주민등록번호는 법령 근거가 있는 경우에만 수집·처리하고, 저장 시 암호화(D'Amo) 한다.
 * DTO 입력 검증은 Bean Validation 을 우선 사용하고, 이 유틸은 서비스·배치 등에서 재검증할 때 쓴다.
 */
public final class KoreanValidationUtils {

    private static final Pattern MOBILE = Pattern.compile("^01[016789]-?\\d{3,4}-?\\d{4}$");
    /** 지역번호(02, 0xx), 인터넷전화(070), 안심번호(050x) */
    private static final Pattern TEL = Pattern.compile("^(02|0[3-6][1-5]|070|050\\d?)-?\\d{3,4}-?\\d{4}$");
    /** 전국 대표번호(15xx, 16xx, 18xx) */
    private static final Pattern REPRESENTATIVE_TEL = Pattern.compile("^1[5-9]\\d{2}-?\\d{4}$");
    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]{1,64}@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$");
    private static final Pattern ZIP_CODE = Pattern.compile("^\\d{5}$");
    private static final Pattern BIZ_NO = Pattern.compile("^\\d{3}-?\\d{2}-?\\d{5}$");
    private static final Pattern THIRTEEN_DIGITS = Pattern.compile("^\\d{6}-?\\d{7}$");

    private static final int EMAIL_MAX_LENGTH = 254;
    private static final int[] BIZ_NO_WEIGHTS = {1, 3, 7, 1, 3, 7, 1, 3, 5};
    private static final int CORP_NO_CHECK_INDEX = 12;

    private KoreanValidationUtils() {
    }

    /** 휴대전화번호 (010, 011, 016, 017, 018, 019). */
    public static boolean isValidMobile(String value) {
        return matches(MOBILE, value);
    }

    /** 일반·인터넷·대표 전화번호. */
    public static boolean isValidTel(String value) {
        return matches(TEL, value) || matches(REPRESENTATIVE_TEL, value);
    }

    /** 이메일 (최대 254자). */
    public static boolean isValidEmail(String value) {
        return value != null && value.length() <= EMAIL_MAX_LENGTH && matches(EMAIL, value);
    }

    /** 우편번호 (도로명 5자리). */
    public static boolean isValidZipCode(String value) {
        return matches(ZIP_CODE, value);
    }

    /** 사업자등록번호 (10자리, 국세청 검증번호). */
    public static boolean isValidBizNo(String value) {
        if (!matches(BIZ_NO, value)) {
            return false;
        }
        int[] d = digits(value);
        int sum = 0;
        for (int i = 0; i < BIZ_NO_WEIGHTS.length; i++) {
            sum += d[i] * BIZ_NO_WEIGHTS[i];
        }
        sum += d[8] * 5 / 10;
        return (10 - sum % 10) % 10 == d[9];
    }

    /** 법인등록번호 (13자리, 검증번호). */
    public static boolean isValidCorpNo(String value) {
        if (!matches(THIRTEEN_DIGITS, value)) {
            return false;
        }
        int[] d = digits(value);
        int sum = 0;
        for (int i = 0; i < CORP_NO_CHECK_INDEX; i++) {
            sum += d[i] * (i % 2 == 0 ? 1 : 2);
        }
        return (10 - sum % 10) % 10 == d[CORP_NO_CHECK_INDEX];
    }

    /**
     * 주민등록번호·외국인등록번호: 13자리 형식, 성별 자리(0~9), 생년월일 실존 여부.
     * 2020.10 이후 발급 번호는 검증번호 규칙이 없어 검증번호는 확인하지 않는다.
     */
    public static boolean isValidResidentNo(String value) {
        if (!matches(THIRTEEN_DIGITS, value)) {
            return false;
        }
        int[] d = digits(value);
        int century = switch (d[6]) {
            case 1, 2, 5, 6 -> 1900;
            case 3, 4, 7, 8 -> 2000;
            default -> 1800;
        };
        try {
            LocalDate.of(century + d[0] * 10 + d[1], d[2] * 10 + d[3], d[4] * 10 + d[5]);
            return true;
        } catch (DateTimeException e) {
            // 없는 생년월일 → 형식 오류로 판단 (번호는 로그에 남기지 않음)
            return false;
        }
    }

    private static boolean matches(Pattern pattern, String value) {
        return value != null && pattern.matcher(value.trim()).matches();
    }

    private static int[] digits(String value) {
        return StringUtils.getDigits(value).chars().map(c -> c - '0').toArray();
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : 1) 사업자·법인번호 검증번호 확인  2) 주민·외국인번호 형식·생년월일  3) 연락처·이메일·우편번호 형식
 * - 데이터 흐름 : 입력 → 형식(정규식) → 숫자 배열 → 검증번호 계산 → true/false.
 * - 개선 포인트 : 2020.10 이후 주민번호는 검증번호 규칙이 없어 형식·생년월일만 확인한다.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 검증번호(체크섬) : 마지막 자리를 앞 자리들의 가중치 합으로 정해 오타를 잡아낸다. 진짜 번호인지는 확인하지 못한다.
 * 2) Pattern 상수화 : 정규식은 컴파일 비용이 커서 static final 로 한 번만 만들어 재사용한다.
 * ============================================================================
 */
