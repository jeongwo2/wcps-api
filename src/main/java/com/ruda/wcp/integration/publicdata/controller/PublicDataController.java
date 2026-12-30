package com.ruda.wcp.integration.publicdata.controller;

import java.util.List;
import java.util.Map;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.integration.publicdata.dto.AddressCoordDto.AddressRegions;
import com.ruda.wcp.integration.publicdata.dto.AddressCoordDto.AddressRequest;
import com.ruda.wcp.integration.publicdata.dto.AddressCoordDto.Coordinate;
import com.ruda.wcp.integration.publicdata.dto.MapSearchDto.Boundary;
import com.ruda.wcp.integration.publicdata.dto.MapSearchDto.LocationRequest;
import com.ruda.wcp.integration.publicdata.dto.MapSearchDto.PlaceRequest;
import com.ruda.wcp.integration.publicdata.dto.MapSearchDto.Places;
import com.ruda.wcp.integration.publicdata.dto.MapSearchDto.Region;
import com.ruda.wcp.integration.publicdata.dto.PublicDataDto.Card;
import com.ruda.wcp.integration.publicdata.service.AddressCoordService;
import com.ruda.wcp.integration.publicdata.service.MapSearchService;
import com.ruda.wcp.integration.publicdata.service.PublicDataService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;

/** 외부 기관을 바로 조회하는 API(위치·지도·주소, 현재 날씨·대기, 실거래가). 화면이 쓰던 주소(/api/portal/info)를 그대로 유지한다. */
@Tag(name = "공공데이터 연계")
@RestController // JSON 응답 Controller
@RequestMapping("/api/portal/info")
@Validated // 요청 파라미터 검증 활성화
@RequiredArgsConstructor // final 필드 생성자 주입
public class PublicDataController {

    private final PublicDataService publicDataService;
    private final MapSearchService mapSearchService;
    private final AddressCoordService addressCoordService;

    // [주의] 좌표·주소는 개인정보가 될 수 있어 접속 로그에 남는 주소(GET)가 아니라 본문(POST)으로 받는다.
    @Operation(summary = "내 위치의 시·구 이름")
    @PostMapping("/my-location")
    public CommonResponse<Region> myLocation(@Valid @RequestBody LocationRequest request) {
        return CommonResponse.ok(mapSearchService.findRegion(request.lat(), request.lon()));
    }

    @Operation(summary = "기준 위치 후보(시·군·구)")
    @PostMapping("/places")
    public CommonResponse<Places> places(@Valid @RequestBody PlaceRequest request) {
        return CommonResponse.ok(mapSearchService.findPlaces(request.keyword()));
    }

    @Operation(summary = "지도에 그릴 시·군·구 경계")
    @GetMapping("/boundary")
    public CommonResponse<Boundary> boundary(@RequestParam("region") @Pattern(regexp = "[1-9][0-9]{4}") String region) {
        return CommonResponse.ok(mapSearchService.findBoundary(region));
    }

    @Operation(summary = "도로명주소 후보와 실거래가 지역 코드")
    @PostMapping("/address-regions")
    public CommonResponse<AddressRegions> addressRegions(@Valid @RequestBody AddressRequest request) {
        return CommonResponse.ok(addressCoordService.findAddressRegions(request.keyword()));
    }

    @Operation(summary = "도로명주소의 건물 좌표")
    @PostMapping("/address-coordinate")
    public CommonResponse<Coordinate> addressCoordinate(@Valid @RequestBody AddressRequest request) {
        return CommonResponse.ok(addressCoordService.findCoordinate(request.keyword()));
    }

    @Operation(summary = "현재 위치 격자 날씨와 선택 측정소 대기질")
    @GetMapping("/local-conditions")
    public CommonResponse<List<Card>> localConditions(
            @RequestParam("nx") @Min(1) @Max(149) int nx,
            @RequestParam("ny") @Min(1) @Max(253) int ny,
            @RequestParam(name = "station", required = false) @Pattern(regexp = "[가-힣A-Za-z0-9 ()·-]{1,40}") String station,
            @RequestParam(name = "sido", required = false) @Pattern(regexp = "[가-힣]{2,20}") String sido,
            @RequestParam(name = "district", required = false) @Pattern(regexp = "[가-힣0-9 ]{1,30}") String district) {
        return CommonResponse.ok(publicDataService.getLocalConditions(nx, ny, station, sido, district));
    }

    @Operation(summary = "거주 지역 아파트 매매 실거래가")
    @GetMapping("/apartment-trades")
    public CommonResponse<Map<String, Object>> apartmentTrades(
            @RequestParam("region") @Pattern(regexp = "[1-9][0-9]{4}") String region) {
        return CommonResponse.ok(publicDataService.getApartmentTrades(region));
    }
}
