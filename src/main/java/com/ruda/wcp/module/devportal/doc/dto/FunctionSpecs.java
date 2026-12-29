package com.ruda.wcp.module.devportal.doc.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.ruda.wcp.global.util.CamelHashMap;

/* ============================================================================
 * 파일명: FunctionSpecs.java
 * 프로그램 목적: 기능·화면 명세 조회와 추적표 내보내기에서 사용할 DTO를 정의한다.
 * 변경이력: 2026.12.28 추적표에 저장된 소스 경로와 API·테이블 연결 수 추가
 * ============================================================================
 */
public final class FunctionSpecs {
    private FunctionSpecs() {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Row(Long progId, String screenId, String screenNm, String screenUrl, String bizMod, String useYn,
            String title, String specStatusCode, LocalDateTime updatedAt) {
        public static Row from(CamelHashMap row) {
            return new Row(row.getLong("progId"), row.getString("progCode"), row.getString("progNm"),
                    row.getString("progUrl"), row.getString("bizCd"), row.getString("useYn"), row.getString("title"),
                    row.getLong("docId") == null ? "NONE" : "DRAFT", row.getLocalDateTime("updatedAt"));
        }
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Detail(Row header, String summary, String bizRuleMd, String sourcePath) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Api(String httpMethod, String apiPath, String actionCode, String auditYn) {
        public static Api from(CamelHashMap row) {
            return new Api(row.getString("httpMethod"), row.getString("apiPath"), row.getString("actionCd"), row.getString("auditYn"));
        }
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Table(String tableNm) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Sources(List<String> sourcePaths) {
    }

    public record Items<T>(List<T> list) {
    }

    /** 추적표는 실제 저장된 연관 정보의 건수를 포함한다. */
    public record TraceRow(Row screen, String sourcePath, long apiCount, long tableCount) {
        public static TraceRow from(CamelHashMap row) {
            return new TraceRow(Row.from(row), row.getString("sourcePath"),
                    row.getLong("apiCount", 0), row.getLong("tableCount", 0));
        }
    }
}

/*
 * [코드 리뷰] 화면 응답 필드를 재사용하고 추적표 전용 소스·연관 정보는 TraceRow에 둔다.
 * [핵심 개념] 1) record는 조회 응답 값을 묶는다. 2) TraceRow는 화면 목록의 공개 JSON 계약과 독립적이다.
 */
