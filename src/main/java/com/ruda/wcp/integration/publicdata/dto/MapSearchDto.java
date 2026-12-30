package com.ruda.wcp.integration.publicdata.dto;

import java.math.BigDecimal;
import java.util.List;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 지도 검색 요청·응답. status 는 OK, NOT_FOUND, UNAVAILABLE(설정·인증키 없음), ERROR 이다. */
public final class MapSearchDto {

    private MapSearchDto() {
    }

    /** 브라우저가 알려 준 WGS84 좌표. 국내 범위만 받는다. */
    public record LocationRequest(
            @NotNull @DecimalMin("32") @DecimalMax("40") BigDecimal lat,
            @NotNull @DecimalMin("123") @DecimalMax("133") BigDecimal lon) {
    }

    /** district 는 시·군·구(일반구 포함), region_code 는 법정동 코드 앞 5자리(실거래가 조회용). */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Region(String status, String sido, String district, String dong, String regionCode) {

        public static Region empty(String status) {
            return new Region(status, "", "", "", "");
        }
    }

    /** 기준 위치 검색어(시·군·구 이름). */
    public record PlaceRequest(@NotBlank @Size(min = 2, max = 30) @Pattern(regexp = "[가-힣0-9 ]+") String keyword) {}

    /** 기준 위치 후보 1건. lat, lon 은 행정구역 대표점, region_code 는 실거래가 조회용 코드 5자리. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Place(String sido, String district, BigDecimal lat, BigDecimal lon, String regionCode) {}

    public record Places(String status, List<Place> items) {}

    /** 시·군·구 경계. rings 는 선 목록이고 점은 [경도, 위도] 순서다. */
    public record Boundary(String status, List<List<double[]>> rings) {}
}
