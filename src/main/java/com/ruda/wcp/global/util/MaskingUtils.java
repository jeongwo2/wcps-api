package com.ruda.wcp.global.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.util.MaskingUtils
 * 프로그램 목적: 개인정보(이름·전화·이메일·주민번호·카드번호·IP)를 일부 가려 화면·로그 노출을 최소화한다.
 *  - 업무 설명: 개인정보 표시 제한 가이드에 따라 목록 화면·로그·엑셀 다운로드에서 원문 대신 마스킹 값을 쓴다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 이름·전화·이메일 마스킹  2) 주민번호·카드번호 마스킹  3) IP 마스킹
 * 코딩 순서 : ① 형식 정규식 → ② 형식 일치 시 일부 가림 → ③ 불일치 시 전체 마스킹
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 */
/**
 * 개인정보 마스킹 유틸. 로그 출력, 목록 화면 응답 등 원문이 필요 없는 곳에 사용한다.
 * <pre>
 * maskName("홍길동")              → 홍*동
 * maskPhone("010-1234-5678")      → 010-****-5678
 * maskEmail("hong@example.com")   → ho**@example.com
 * maskResidentNo("9001011234567") → 900101-1******
 * maskCardNo("1234567812345678")  → 1234-****-****-5678
 * maskIp("192.168.0.10")          → 192.168.0.***
 * </pre>
 */
public final class MaskingUtils {

    private static final char MASK = '*';
    private static final String MASK_ALL = "****";
    private static final int EMAIL_VISIBLE_LENGTH = 2;
    private static final Pattern PHONE_PATTERN = Pattern.compile("^(\\d{2,3})-?(\\d{3,4})-?(\\d{4})$");
    private static final Pattern RESIDENT_NO_PATTERN = Pattern.compile("^(\\d{6})-?(\\d)\\d{6}$");
    private static final Pattern CARD_NO_PATTERN = Pattern.compile("^(\\d{4})-?(\\d{4})-?(\\d{4})-?(\\d{4})$");
    private static final Pattern IPV4_PATTERN = Pattern.compile("^\\d{1,3}(\\.\\d{1,3}){3}$");

    private MaskingUtils() {
    }

    /** 이름: 첫 글자와 마지막 글자만 표시 (2글자는 첫 글자만). */
    public static String maskName(String name) {
        if (isBlank(name)) {
            return name;
        }
        int length = name.length();
        if (length == 1) {
            return String.valueOf(MASK);
        }
        if (length == 2) {
            return name.charAt(0) + String.valueOf(MASK);
        }
        return name.charAt(0) + String.valueOf(MASK).repeat(length - 2) + name.charAt(length - 1);
    }

    /** 전화번호: 가운데 자리 마스킹. 형식이 다르면 전체 마스킹. */
    public static String maskPhone(String phone) {
        if (isBlank(phone)) {
            return phone;
        }
        Matcher matcher = PHONE_PATTERN.matcher(phone.trim());
        if (!matcher.matches()) {
            return MASK_ALL;
        }
        return matcher.group(1) + "-" + String.valueOf(MASK).repeat(matcher.group(2).length()) + "-"
                + matcher.group(3);
    }

    /** 이메일: 아이디 앞 2글자만 표시. 형식이 다르면 전체 마스킹. */
    public static String maskEmail(String email) {
        if (isBlank(email)) {
            return email;
        }
        int at = email.indexOf('@');
        if (at <= 0) {
            return MASK_ALL;
        }
        String local = email.substring(0, at);
        int visible = Math.min(EMAIL_VISIBLE_LENGTH, local.length());
        return local.substring(0, visible) + String.valueOf(MASK).repeat(local.length() - visible)
                + email.substring(at);
    }

    /** 주민·외국인등록번호: 뒤 6자리 마스킹 (900101-1******). 형식이 다르면 전체 마스킹. */
    public static String maskResidentNo(String residentNo) {
        if (isBlank(residentNo)) {
            return residentNo;
        }
        Matcher matcher = RESIDENT_NO_PATTERN.matcher(residentNo.trim());
        if (!matcher.matches()) {
            return MASK_ALL;
        }
        return matcher.group(1) + "-" + matcher.group(2) + String.valueOf(MASK).repeat(6);
    }

    /** 카드번호: 앞 4자리·뒤 4자리만 표시 (1234-****-****-3456). 형식이 다르면 전체 마스킹. */
    public static String maskCardNo(String cardNo) {
        if (isBlank(cardNo)) {
            return cardNo;
        }
        Matcher matcher = CARD_NO_PATTERN.matcher(cardNo.trim());
        if (!matcher.matches()) {
            return MASK_ALL;
        }
        return matcher.group(1) + "-****-****-" + matcher.group(4);
    }

    /** IP: IPv4 는 마지막 자리(192.168.0.***), IPv6 는 마지막 그룹 마스킹. 형식이 다르면 전체 마스킹. */
    public static String maskIp(String ip) {
        if (isBlank(ip)) {
            return ip;
        }
        String value = ip.trim();
        if (IPV4_PATTERN.matcher(value).matches()) {
            return value.substring(0, value.lastIndexOf('.') + 1) + "***";
        }
        int lastColon = value.lastIndexOf(':');
        if (lastColon > 0) {
            return value.substring(0, lastColon + 1) + MASK_ALL;
        }
        return MASK_ALL;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : 1) 이름·전화·이메일 마스킹  2) 주민번호·카드번호 마스킹  3) IP 마스킹
 * - 데이터 흐름 : 원문 → 형식 확인 → 일부 * 처리 → 표시 문자열.
 * - 개선 포인트 : 형식이 다르면 원문을 돌려주지 않고 전체 마스킹(****)해 노출을 막는다.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 안전한 기본값 : 형식을 알 수 없을 때 원문을 그대로 두면 개인정보가 새어 나간다. 모르면 전부 가린다.
 * 2) Matcher.group : 정규식의 괄호 ( ) 부분을 번호로 꺼낸다. 앞자리·뒷자리만 남기고 가운데를 가릴 때 쓴다.
 * ============================================================================
 */
