package com.ruda.wcp.module.master.category.dto.request;

import com.ruda.wcp.global.validation.UpperSnakeCode;
import com.ruda.wcp.global.validation.YesNo;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.category.dto.request.CategorySaveRequest
 * 프로그램 목적: 분류 등록·수정 요청. 두 요청의 항목이 같아 DTO 하나를 공용한다
 *  - 업무 설명: 상위 분류는 PK 가 아니라 분류 코드로 지정한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class CategorySaveRequest {

    @UpperSnakeCode // 등록 시 필수, 수정에서는 URL 경로의 PK 로 대상을 정하므로 값을 무시한다
    @Size(max = 30)
    private String categoryCode;

    @UpperSnakeCode
    @Size(max = 30)
    private String parentCode; // 최상위는 비움

    @NotBlank
    @Size(max = 100)
    private String categoryNm;

    @NotNull
    @Min(0)
    @Max(99999)
    private Integer sortOrdr;

    @NotBlank
    @YesNo
    private String useYn;
}
