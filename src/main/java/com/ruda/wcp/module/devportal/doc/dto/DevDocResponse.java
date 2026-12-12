package com.ruda.wcp.module.devportal.doc.dto;

import java.time.LocalDateTime;

import com.ruda.wcp.global.util.CamelHashMap;

/** 개발 문서 응답. 목록에서는 content(본문)를 비워 보내고, 상세에서만 채운다. */
public record DevDocResponse(Long id, String type, String code, String title, String summary, String content,
        String screenCode, String apiPath, String tableNames, String sourcePath, int sortOrder, LocalDateTime updatedAt) {

    /** Mapper 결과를 응답으로 변환한다. withContent 가 false 면 본문을 제외한다(목록). */
    public static DevDocResponse from(CamelHashMap row, boolean withContent) {
        return new DevDocResponse(row.getLong("docId"), row.getString("docTypeCode"), row.getString("docCode"),
                row.getString("title"), row.getString("summary"), withContent ? row.getString("content") : null,
                row.getString("screenCode"), row.getString("apiPath"), row.getString("tableNames"),
                row.getString("sourcePath"), row.getInt("sortOrdr", 0), row.getLocalDateTime("updatedAt"));
    }
}
