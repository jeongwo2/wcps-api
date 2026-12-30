package com.ruda.wcp.module.devportal.support.service;

import java.time.Instant;
import java.util.Set;

import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;

import lombok.RequiredArgsConstructor;

/** 개발 화면이 조회할 수 있는 현재 서버 환경을 판정한다. */
@Component
@RequiredArgsConstructor
public class DevEnvironment {
    private final Environment environment;

    public String code() {
        if (environment.matchesProfiles("prod", "prd", "production")) {
            return "PRD";
        }
        return environment.matchesProfiles("stg", "stage", "staging") ? "STG" : "DEV";
    }

    public String requireCurrent(String requested) {
        String current = code();
        if (!Set.of("DEV", "STG").contains(current) || (requested != null && !current.equals(requested))) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN);
        }
        return current;
    }

    public Info info() {
        String code = requireCurrent(null);
        return new Info(code, "STG".equals(code) ? "검증" : "개발",
                environment.matchesProfiles("local", "test") ? "Y" : "N", Instant.now(), new Features(true));
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Info(String envCode, String envNm, String previewYn, Instant serverTime, Features features) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Features(boolean devLogApi) {
    }
}
