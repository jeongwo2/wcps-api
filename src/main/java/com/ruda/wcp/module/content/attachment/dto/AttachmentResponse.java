/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.attachment.dto.AttachmentResponse
 * 프로그램 목적: 첨부파일 1건 표시 정보.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 파일 식별 2) 크기·확장자 3) 미리보기 가능 여부
 * 코딩 순서 : from(row)
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    게시판·공지 포털 설계 구현
 * ============================================================================
 */
package com.ruda.wcp.module.content.attachment.dto;

import java.util.Set;

import com.ruda.wcp.global.util.CamelHashMap;

/** [주의] 서버 저장 경로·저장 파일명은 화면에 보내지 않는다. */
public record AttachmentResponse(Long fileId, Long fileGrpId, String name, long size, String extension,
        boolean previewable, String scanStatus) {

    private static final Set<String> PREVIEW_EXTENSIONS = Set.of("pdf", "png", "jpg");

    public static AttachmentResponse from(CamelHashMap row) {
        String extension = row.getString("fileExtn");
        return new AttachmentResponse(row.getLong("fileId"), row.getLong("fileGrpId"), row.getString("orgnlFileNm"),
                row.getLong("fileSzCnt"), extension, isPreviewable(extension), row.getString("scanStatusCode"));
    }

    public static boolean isPreviewable(String extension) {
        return extension != null && PREVIEW_EXTENSIONS.contains(extension);
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 첨부 응답. 데이터 흐름: tb_file → record.
 *
 * [초보자 핵심 개념]
 * 1) 화이트리스트 : 미리보기는 pdf·이미지만 허용한다.
 * 2) 응답 최소화 : 내부 경로는 숨긴다.
 * ============================================================================
 */
