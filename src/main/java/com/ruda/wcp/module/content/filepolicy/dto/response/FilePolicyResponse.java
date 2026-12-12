package com.ruda.wcp.module.content.filepolicy.dto.response;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import com.ruda.wcp.global.util.CamelHashMap;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.filepolicy.dto.response.FilePolicyResponse
 * 프로그램 목적: 파일 정책 1건 응답. 허용 확장자 목록을 함께 내려보낸다
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
public record FilePolicyResponse(
        Long filePolicyId,
        String policyCode,
        String policyNm,
        List<String> extensions,
        long maxFileSizeMb,
        Integer maxFileCount,
        String useYn,
        LocalDateTime updatedAt) {

    private static final long BYTES_PER_MB = 1024L * 1024L;

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(FilePolicyResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static FilePolicyResponse from(CamelHashMap row) {
        String joined = row.getString("extensions");
        List<String> extensions = joined == null || joined.isBlank() ? List.of() : Arrays.asList(joined.split(","));
        return new FilePolicyResponse(
                row.getLong("filePolicyId"),
                row.getString("policyCode"),
                row.getString("policyNm"),
                extensions,
                row.getLong("maxFileSizeBytes", 0L) / BYTES_PER_MB,
                row.getInteger("maxFileCount"),
                row.getString("useYn"),
                row.getLocalDateTime("updatedAt"));
    }
}
