package com.ruda.wcp.module.master.commoncode.dto.response;

import com.ruda.wcp.module.master.commoncode.model.Code;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.commoncode.dto.response.CodeResponse
 * 프로그램 목적: 상세 코드 1건을 화면에 돌려줄 데이터 구조 (상세 화면의 코드 표 한 줄).
 *  - 업무 설명: 코드 값·코드명·정렬 순서·사용 여부
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 응답 항목 정의  2) DB 모델 → 응답 변환(from)
 * 코딩 순서 : ① 표시 항목 확인 → ② record 선언 → ③ from()
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 */
public record CodeResponse(Long cmmnCodeId, String codeVal, String codeNm, Integer sortOrdr, String useYn,
        java.time.LocalDateTime updatedAt, java.time.LocalDate validFrom, java.time.LocalDate validTo, java.util.List<String> attrs) {

    /**
     * 메소드명 : from
     * 하는 일  : 상세 코드 DB 모델 → 응답 DTO
     * @param code DB 조회 결과
     * @return 응답 DTO
     */
    /** DB 의 "무제한" 기본값(1900-01-01 / 9999-12-31)은 화면에 빈 값(null)으로 돌려준다 */
    private static java.time.LocalDate unbounded(java.time.LocalDate value, java.time.LocalDate sentinel) {
        return sentinel.equals(value) ? null : value;
    }

    public static CodeResponse from(Code code) {
        return new CodeResponse(code.getCmmnCodeId(), code.getCodeVal(), code.getCodeNm(), code.getSortOrdr(),
                code.getUseYn(), code.getUpdatedAt(), unbounded(code.getValidFrom(), java.time.LocalDate.of(1900, 1, 1)), unbounded(code.getValidTo(), java.time.LocalDate.of(9999, 12, 31)),
                java.util.Arrays.asList(code.getAttr1(), code.getAttr2(), code.getAttr3(), code.getAttr4(), code.getAttr5()));
    }
}

/* ============================================================================
 * [코드 리뷰] 상세 코드 응답 DTO. 감사 컬럼은 상세 화면 표에 필요 없어 내보내지 않는다.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 정적 팩토리 메서드(from) : new 대신 이름 있는 메서드로 객체를 만든다. "모델에서 만든다"는 의도가 이름에 드러난다.
 * 2) 래퍼 타입(Integer) : int 와 달리 null 을 담을 수 있다. DB 값이 NULL 일 수 있는 컬럼은 래퍼 타입을 쓴다.
 * ============================================================================
 */
