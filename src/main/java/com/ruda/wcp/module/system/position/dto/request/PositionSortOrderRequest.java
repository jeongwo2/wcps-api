package com.ruda.wcp.module.system.position.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.position.dto.request.PositionSortOrderRequest
 * 프로그램 목적: 같은 구분 안에서 정렬순서를 여러 건 한 번에 저장하는 요청을 받는다("정렬순서 편집").
 *  - 업무 설명: 구분(stdType)과 (기준 ID, 정렬순서, version) 목록을 받아 각 건을 낙관적 잠금으로 갱신한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class PositionSortOrderRequest {

    /** 정렬 대상 구분 (같은 구분 안에서만 순서를 저장) */
    @NotNull
    @JsonProperty("type")
    private PositionStandardType stdType;

    /** 정렬 항목 목록 (1~200건) */
    @NotEmpty
    @Size(max = 200)
    @Valid // 원소(Item) 내부 검증도 수행
    private List<Item> items;

    /** 정렬 항목 1건 (기준 ID, 새 정렬순서, 동시 수정 확인 version). */
    @Getter
    @Setter
    public static class Item {

        @NotNull
        @Positive
        private Long id;

        @NotNull
        @jakarta.validation.constraints.PositiveOrZero
        @JsonProperty("sort_order")
        private Integer sortOrdr;

        /** 동시 수정 확인 값 = 조회 시 받은 updated_at */
        @NotNull
        @Positive
        private Long version;
    }
}

/* ============================================================================
 * [코드 리뷰] 정렬순서 일괄 저장 DTO. 데이터 흐름: PUT JSON → DTO → @Valid(@Valid 로 원소까지) → 각 건 updateSortOrder(낙관적 잠금).
 * [초보 개발자 핵심 개념] 중첩 목록 검증은 필드에 @Valid 를 붙여야 원소(Item)의 제약까지 검사된다.
 * ============================================================================
 */
