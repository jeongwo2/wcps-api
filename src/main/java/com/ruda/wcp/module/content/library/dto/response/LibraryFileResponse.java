package com.ruda.wcp.module.content.library.dto.response;

import java.time.LocalDateTime;

import com.ruda.wcp.global.util.CamelHashMap;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.library.dto.response.LibraryFileResponse
 * 프로그램 목적: 자료실 파일 1건 응답. 저장 경로·저장 파일명은 내려보내지 않는다
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
public record LibraryFileResponse(
        Long fileId,
        String name,
        String category,
        long sizeKb,
        String uploader,
        LocalDateTime createdAt) {

    private static final long BYTES_PER_KB = 1024L;

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(LibraryFileResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static LibraryFileResponse from(CamelHashMap row) {
        long bytes = row.getLong("fileSzCnt", 0L);
        return new LibraryFileResponse(
                row.getLong("fileId"),
                row.getString("orgnlFileNm"),
                row.getString("category"),
                (bytes + BYTES_PER_KB - 1) / BYTES_PER_KB, // 올림: 1바이트라도 있으면 1KB
                row.getString("createdBy"),
                row.getLocalDateTime("createdAt"));
    }
}
