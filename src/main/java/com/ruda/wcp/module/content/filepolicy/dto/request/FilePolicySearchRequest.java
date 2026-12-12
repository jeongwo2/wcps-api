package com.ruda.wcp.module.content.filepolicy.dto.request;

import com.ruda.wcp.global.request.PageCondition;
import com.ruda.wcp.global.validation.YesNo;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.filepolicy.dto.request.FilePolicySearchRequest
 * 프로그램 목적: 파일 정책 목록 검색 조건. 정렬은 정책 코드 고정
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class FilePolicySearchRequest extends PageCondition {

    @Size(max = 100)
    private String keyword; // 정책 코드·정책명 부분 일치

    @YesNo
    private String useYn;
}
