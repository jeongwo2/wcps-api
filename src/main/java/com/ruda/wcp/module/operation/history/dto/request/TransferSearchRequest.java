package com.ruda.wcp.module.operation.history.dto.request;

import com.ruda.wcp.global.request.PageCondition;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.history.dto.request.TransferSearchRequest
 * 프로그램 목적: 부서 발령·이동 이력 검색 조건. 정렬은 시행일 최신순 고정
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class TransferSearchRequest extends PageCondition {

    @Size(max = 50)
    private String userName; // 이름 부분 일치

    @Pattern(regexp = "^(TRANSFER|CONCURRENT|DISPATCH)$")
    private String typeCode;

    @Pattern(regexp = "^(PLANNED|DONE)$")
    private String statusCode;
}
