package com.ruda.wcp.module.operation.check.dto.request;

import com.ruda.wcp.global.request.PageCondition;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.check.dto.request.OpsCheckSearchRequest
 * 프로그램 목적: 점검 항목 검색 조건. 정렬은 구분·점검 코드 고정
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class OpsCheckSearchRequest extends PageCondition {

    @Size(max = 100)
    private String name; // 점검명 부분 일치

    @Pattern(regexp = "^(BACKUP|INTEGRITY)$")
    private String typeCode;

    @Pattern(regexp = "^(OK|WARN|NG|NONE)$")
    private String resultCode;
}
