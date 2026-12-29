package com.ruda.wcp.module.devportal.catalog.dto;

import java.time.Instant;
import java.util.List;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

public final class ApiSpecDtos {
    private ApiSpecDtos() {
    }

    public enum MapState { MAPPED, UNMAPPED, NOT_IMPL, DISABLED }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Route(Long apiId, String httpMethod, String apiPath, String apiNm, String moduleCode,
            String actionCode, String progCode, String specStatusCode, MapState mapState, String useYn) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Program(Long progId, String progCode, String progNm) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Spec(String summaryTxt, String status) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Operation(String operationId, String tag) {
    }

    public record Fields(List<String> fields) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Detail(Route route, Program prog, Spec spec, Fields request, Fields response, Operation openapi,
            String suggestedAction) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Module(String moduleCode, long apiCnt) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Drift(long unmapped, long notImpl, long noSpec, long disabled) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Modules(String envCode, Instant generatedAt, List<Module> modules, Drift drift) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Swagger(boolean enabled, String envCode, String uiPath, String apiDocsPath, boolean tryItOut, String url) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Error(String code, int httpStatus, String message, String source) {
    }
}
