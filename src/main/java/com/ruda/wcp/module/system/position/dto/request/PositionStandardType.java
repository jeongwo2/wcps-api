package com.ruda.wcp.module.system.position.dto.request;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.position.dto.request.PositionStandardType
 * 프로그램 목적: 직급·직책 기준의 "구분"을 화이트리스트로 정의한다. 화면 탭(직급/직책/직무/직군)과 1:1.
 *  - 업무 설명: enum 이름이 DB std_type_code 값과 동일. 정의되지 않은 값은 바인딩 단계에서 400 으로 거부된다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 구분 4종 정의  2) 화면 표시 명칭 제공
 * 코딩 순서 : ① 화면 탭 확인 → ② enum 상수·라벨 → ③ DTO/응답에서 사용
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성
 * ============================================================================
 */
@Getter
@RequiredArgsConstructor
public enum PositionStandardType {
    /** 직급 */
    GRADE("직급", "GR"),
    /** 직책 */
    POSITION("직책", "PO"),
    /** 직무 */
    JOB("직무", "JB"),
    /** 직군 */
    JOB_GROUP("직군", "JG");

    /** 화면 표시 명칭 */
    private final String label;

    /** 기준 코드 접두 2자. 코드는 접두 + 숫자 5자리(총 7자)다. 예) 직급 GR00001 */
    private final String codePrefix;

    /** 이 구분의 코드 형식(접두 + 숫자 5자리)인지 확인한다. */
    public boolean isValidCode(String code) {
        return code != null && code.matches(codePrefix + "[0-9]{5}");
    }

    /**
     * 메소드명 : getGroupCode
     * 하는 일  : GroupCode 값을 돌려준다.
     * @return String
     */
    public String getGroupCode() {
        return switch (this) {
            case GRADE -> "POSI_CODE";
            case POSITION -> "DUTY_CODE";
            case JOB -> "JOB_CODE";
            case JOB_GROUP -> "JOB_GRP_CODE";
        };
    }
}

/* ============================================================================
 * [코드 리뷰] 기준 구분 화이트리스트. 데이터 흐름: 요청 문자열 → enum 변환(없으면 400) → DB std_type_code.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) Enum 화이트리스트 : 임의 문자열을 DB·SQL 에 바로 넣지 않고, 허용 값만 enum 으로 받는다.
 * 2) 라벨 보관 : 코드(GRADE)와 표시명(직급)을 한곳에 묶어 화면·엑셀에서 재사용한다.
 * ============================================================================
 */
