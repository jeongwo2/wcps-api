package com.ruda.wcp.module.devportal.catalog.dto;

import java.time.Instant;
import java.util.List;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

/* ============================================================================
 * 파일명: DbSpecDtos.java
 * 프로그램 목적: 실제 DB에서 읽은 구조, 참조 관계와 검색 일치 정보를 전달한다.
 * 변경이력: 2026.12.28 테이블 검색에 일치 구분과 텍스트 추가
 * ============================================================================
 */
public final class DbSpecDtos {
    private DbSpecDtos() {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Table(String tableNm, String tableComment, int columnCnt, MatchKind matchedBy, String matchedText) {
    }

    public enum MatchKind { TABLE, KOR, COLUMN }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Ddl(String ddlText, String source, Instant generatedAt) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Node(String tableNm) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Usage(Long progId, String screenId, String screenNm, String screenUrl) {
    }

    public record Edge(String from, String to) {
    }

    public record Erd(List<Node> nodes, List<Edge> edges, String mermaid) {
    }
}

/*
 * [코드 리뷰] 테이블 검색 결과에 메타데이터에서 확인한 일치 정보만 담는다.
 * [핵심 개념] 1) MatchKind는 화면 강조 위치를 결정한다. 2) JsonNaming은 새 화면 응답의 snake_case 규칙을 적용한다.
 */
