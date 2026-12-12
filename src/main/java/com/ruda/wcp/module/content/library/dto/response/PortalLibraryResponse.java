package com.ruda.wcp.module.content.library.dto.response;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.JsonUtils;
import com.ruda.wcp.global.validation.YesNo;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.library.dto.response.PortalLibraryResponse
 * 프로그램 목적: 사용자 포털 사내 자료실 목록 응답. 저장 경로(storageKey)는 내려주지 않고 화면에 필요한 값만 담는다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.23  WCPS    최초작성
 * ============================================================================
 */
public record PortalLibraryResponse(
        Long id,
        String category,
        String name,
        String file,
        long size,
        LocalDate updatedAt,
        String documentNo,
        String ownerDept,
        String version,
        String effectiveAt,
        boolean required,
        String description,
        List<String> tags,
        List<Map<String, Object>> versions) {

    private static final String YES = YesNo.Y;

    /**
     * 메소드명 : from
     * 하는 일  : 게시물 행(meta_json 포함)을 화면 응답으로 변환한다. meta_json 이 비었거나 깨졌으면 빈 값으로 처리한다.
     * @param row selectPortalDocs 조회 행
     * @return 응답 DTO
     */
    public static PortalLibraryResponse from(CamelHashMap row) {
        Map<String, Object> meta = meta(row.getString("metaJson"));
        Object size = meta.get("size");
        return new PortalLibraryResponse(
                row.getLong("postId"),
                text(meta, "category"),
                row.getString("postTitle", ""),
                text(meta, "fileName"),
                size instanceof Number number ? number.longValue() : 0L,
                row.getLocalDateTime("updatedAt") == null ? null : row.getLocalDateTime("updatedAt").toLocalDate(),
                text(meta, "documentNo"),
                text(meta, "ownerDept"),
                text(meta, "version"),
                text(meta, "effectiveAt"),
                YES.equals(meta.get("requiredYn")),
                row.getString("postCntnt", ""),
                list(meta.get("tags")),
                versions(meta.get("versions")));
    }

    private static Map<String, Object> meta(String json) {
        if (json == null || json.isBlank() || !JsonUtils.isValidJson(json)) {
            return Map.of();
        }
        return JsonUtils.toMap(json);
    }

    private static String text(Map<String, Object> meta, String key) {
        Object value = meta.get(key);
        return value == null ? "" : String.valueOf(value);
    }

    private static List<String> list(Object value) {
        return value instanceof List<?> items ? items.stream().map(String::valueOf).toList() : List.of();
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> versions(Object value) {
        return value instanceof List<?> items
                ? items.stream().filter(Map.class::isInstance).map(item -> (Map<String, Object>) item).toList()
                : List.of();
    }
}
