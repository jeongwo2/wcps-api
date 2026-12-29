package com.ruda.wcp.module.access.program.dto.request;

import com.ruda.wcp.global.api.PageCondition;

import com.ruda.wcp.module.access.program.ProgramPatterns;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.program.dto.request.ProgramSearchRequest
 * 프로그램 목적: 프로그램·API 목록 검색 조건. 정렬은 API 코드 고정
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class ProgramSearchRequest extends PageCondition {

    @Size(max = 50)
    private String progCode; // API 코드 부분 일치

    @Size(max = 255)
    private String progUrl; // 경로 부분 일치

    @Pattern(regexp = ProgramPatterns.HTTP_METHOD)
    private String httpMethod;

    @Size(max = 100)
    private String keyword;

    @Pattern(regexp = ProgramPatterns.PROG_TYPE)
    private String progType;

    @Pattern(regexp = ProgramPatterns.BIZ_CODE)
    private String bizCd;

    @com.ruda.wcp.global.validation.YesNo
    private String useYn;
}
