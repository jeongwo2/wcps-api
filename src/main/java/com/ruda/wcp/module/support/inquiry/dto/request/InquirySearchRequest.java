package com.ruda.wcp.module.support.inquiry.dto.request;

import com.ruda.wcp.global.api.PageCondition;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.support.inquiry.dto.request.InquirySearchRequest
 * 프로그램 목적: 본인 문의 검색·페이지 입력 검증. 소유자는 입력받지 않는다.
 * 주요 기능: 제목·유형·상태 검색 / 코딩 순서: 바인딩 → 검증 → SQL
 * 변경이력: 2026.11.19 WCPS 최초작성
 * ============================================================================
 */
@Getter
@Setter
public class InquirySearchRequest extends PageCondition {
    @Size(max = 100)
    private String keyword;

    @Pattern(regexp = "^(|QUESTION|ERROR|IMPROVEMENT)$")
    private String typeCode;

    @Pattern(regexp = "^(|RECEIVED|IN_PROGRESS|ANSWERED|CLOSED|CANCELED)$")
    private String statusCode;

    /** 메소드명: setKeyword / 하는 일: 검색어 공백 제거 / @param keyword 제목 검색어 */
    public void setKeyword(String keyword) {
        this.keyword = keyword == null ? null : keyword.trim();
    }
}

/* [코드 리뷰] PageCondition의 범위 제한을 그대로 적용한다.
 * [초보자 핵심 개념] null은 선택 입력이다. COUNT와 목록은 동일한 조건을 사용해야 한다. */
