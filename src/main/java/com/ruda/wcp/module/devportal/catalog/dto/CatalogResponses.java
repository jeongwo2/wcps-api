package com.ruda.wcp.module.devportal.catalog.dto;

import java.util.List;

/**
 * DB 명세·API 명세 조회 응답 모음. 같은 화면 묶음에서만 쓰는 읽기 전용 응답이라 한 파일에 둔다.
 * (DB 메타데이터와 등록된 API 를 읽어 만드는 값이므로 별도 모델·테이블이 없다)
 */
public final class CatalogResponses {

    private CatalogResponses() {
    }

    /** 테이블 목록 1행. columnCount 는 컬럼 수. */
    public record DbTable(String name, String comment, int columnCount) {
    }

    /** 컬럼 정의. primaryKey 는 기본키 포함 여부, size 는 문자 길이 또는 숫자 정밀도. */
    public record DbColumn(String name, String type, int size, boolean nullable, boolean primaryKey,
            String defaultValue, String comment) {
    }

    /** 테이블 상세: 컬럼 목록과 인덱스 정의(이름: 컬럼 목록 문자열). */
    public record DbTableDetail(String name, String comment, List<DbColumn> columns, List<String> indexes) {
    }

    /** 표준 용어의 사용처: 같은 컬럼명을 가진 테이블. */
    public record ColumnUsage(String tableName, String columnName, String type, int size) {
    }

    /** API 1건. methods 는 HTTP 메서드, parameters 는 "구분 이름: 타입" 문자열 목록. */
    public record ApiEndpoint(List<String> methods, String path, String controller, String handler, String summary,
            List<String> parameters, String returnType) {
    }

    /** 오류 코드 1건. source 는 정의한 enum 이름. */
    public record ErrorCodeInfo(String code, int status, String message, String source) {
    }

    /** Swagger UI 연결 정보. enabled 가 false 면 이 환경에서는 문서가 꺼져 있다. */
    public record SwaggerInfo(boolean enabled, String url) {
    }
}
