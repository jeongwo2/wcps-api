package com.ruda.wcp.shared.code;

import java.util.List;

/* ============================================================================
 * 파일명: com.ruda.wcp.shared.code.CodeItem
 * 프로그램 목적: 공통코드 상세 1건(값·이름·정렬·확장속성 5개)을 담는 조회 결과. 콤보박스·코드명 변환·검증에서 공통으로 쓴다.
 *  - 책임      : 코드 상세 조회 결과 값 객체 (불변)
 *  - 허용 의존 : JDK 만
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.25  WCPS    최초작성
 * ============================================================================
 * @param value     코드값 (tb_cmmn_code.code_val)
 * @param name      코드명 (tb_cmmn_code.code_nm)
 * @param sortOrder 정렬 순서
 * @param attrs     확장속성 attr_1~5 (길이 5, 없으면 null 요소)
 */
public record CodeItem(String value, String name, int sortOrder, List<String> attrs) {

    private static final int ATTR_COUNT = 5;

    public CodeItem {
        // List.copyOf 는 null 원소를 허용하지 않아(확장속성은 비어 있는 경우가 많다) 복사 후 수정 불가 목록으로 감싼다
        attrs = java.util.Collections.unmodifiableList(new java.util.ArrayList<>(attrs == null ? java.util.Arrays.asList(new String[ATTR_COUNT]) : attrs));
    }

    /**
     * 메소드명 : attr
     * 하는 일  : 확장속성 값을 번호(1~5)로 꺼낸다.
     * @param no 확장속성 번호 (1~5)
     * @return 속성 값 (없으면 null)
     */
    public String attr(int no) {
        return no >= 1 && no <= attrs.size() ? attrs.get(no - 1) : null;
    }
}
