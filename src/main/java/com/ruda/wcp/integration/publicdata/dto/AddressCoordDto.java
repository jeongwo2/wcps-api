package com.ruda.wcp.integration.publicdata.dto;

import java.math.BigDecimal;
import java.util.List;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 주소·좌표 요청·응답. status 값의 뜻은 MapSearchDto 와 같다. */
public final class AddressCoordDto {

    private AddressCoordDto() {
    }

    /** 찾을 도로명주소. 행안부 검색 API 가 거절하는 특수문자는 받지 않는다. */
    public record AddressRequest(
            @NotBlank @Size(min = 2, max = 100) @Pattern(regexp = "[가-힣A-Za-z0-9 ,.()·-]+") String keyword) {
    }

    public record AddressRegion(String roadAddress, String regionCode, String sido, String district) {}

    public record AddressRegions(String status, List<AddressRegion> items) {}

    /**
     * 검색 결과 첫 번째 건물의 출입구 좌표. x, y 는 원천 값(UTM-K, EPSG:5179), lat, lon 은 지도 표시용 WGS84 변환값.
     * total_count 가 1 보다 크면 주소가 모호할 수 있으므로 road_addr 를 화면에서 확인시킨다.
     */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Coordinate(String status, String roadAddr, String zipNo, String buildingName,
            BigDecimal x, BigDecimal y, BigDecimal lat, BigDecimal lon, int totalCount) {

        public static Coordinate empty(String status) {
            return new Coordinate(status, "", "", "", null, null, null, null, 0);
        }
    }
}
