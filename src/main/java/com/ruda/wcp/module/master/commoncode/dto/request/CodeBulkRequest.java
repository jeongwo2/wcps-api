package com.ruda.wcp.module.master.commoncode.dto.request;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.commoncode.dto.request.CodeBulkRequest
 * 프로그램 목적: 상세 코드 여러 건 처리(선택 삭제·정렬 순서 저장) 요청을 받는다. 두 요청 모두 "코드 PK 목록"이라 하나로 공용한다.
 *  - 업무 설명: 삭제는 items 의 cmmnCodeId 만, 정렬 저장은 sortOrdr 까지 사용한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter // getter 자동 생성
@Setter // setter 자동 생성 (JSON → DTO 변환용)
public class CodeBulkRequest {

    @NotEmpty // 비어 있으면 400
    @Size(max = 500) // 한 번에 처리할 최대 건수
    @Valid // 목록 안의 각 항목도 검증
    private List<Item> items;

    @Getter
    @Setter
    public static class Item {

        @NotNull
        @Positive
        private Long cmmnCodeId;

        @Min(0)
        @Max(99999)
        private Integer sortOrdr; // 삭제 요청에서는 사용하지 않는다
    }
}
