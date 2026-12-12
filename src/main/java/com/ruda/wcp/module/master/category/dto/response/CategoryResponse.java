package com.ruda.wcp.module.master.category.dto.response;

import java.time.LocalDateTime;

import com.ruda.wcp.global.util.CamelHashMap;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.category.dto.response.CategoryResponse
 * 프로그램 목적: 분류 1건 응답(상위 분류 코드 포함)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
public record CategoryResponse(
        Long categoryId,
        String categoryCode,
        String parentCode,
        String categoryNm,
        Integer sortOrdr,
        String useYn,
        LocalDateTime updatedAt) {

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(CategoryResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static CategoryResponse from(CamelHashMap row) {
        return new CategoryResponse(row.getLong("categoryId"), row.getString("categoryCode"), row.getString("parentCode"),
                row.getString("categoryNm"), row.getInteger("sortOrdr"), row.getString("useYn"), row.getLocalDateTime("updatedAt"));
    }
}
