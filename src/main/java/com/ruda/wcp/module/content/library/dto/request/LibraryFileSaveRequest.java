package com.ruda.wcp.module.content.library.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.library.dto.request.LibraryFileSaveRequest
 * 프로그램 목적: 자료실 파일 등록·수정 요청. 두 요청의 항목이 같아 DTO 하나를 공용한다
 *  - 업무 설명: 저장 경로·저장 파일명은 서버가 만든다(요청으로 받지 않는다). 허용 확장자 검증은 Service 에서 파일 정책 기준으로 한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class LibraryFileSaveRequest {

    @NotBlank
    @Size(max = 100) // 화면 입력 상한 (컬럼은 255)
    private String name;

    @NotBlank
    @Size(max = 50) // tb_file_grp.ref_id 길이 이내
    private String category;

    @NotNull
    @Min(1)
    @Max(10240)
    private Integer sizeKb;
}
