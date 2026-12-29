package com.ruda.wcp.module.devportal.catalog.dto;

import java.time.Instant;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

public final class InterfaceSpecDtos {
    private InterfaceSpecDtos() {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Row(long interfaceId, String ifCode, String ifNm, String envCode, String useYn) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Spec(String summary, String bodyMd, String sourcePath) {
    }

    public record Detail(Row base, Spec spec) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Run(long ifRunId, String directionCode, String statusCode, Instant startedAt, String traceId, String errorCode) {
    }
}
