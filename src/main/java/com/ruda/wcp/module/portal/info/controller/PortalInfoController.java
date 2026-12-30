package com.ruda.wcp.module.portal.info.controller;

import java.util.List;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.integration.publicdata.dto.PublicDataDto.Card;
import com.ruda.wcp.module.portal.info.dto.PortalInfoDtos.Rates;
import com.ruda.wcp.module.portal.info.dto.PortalInfoDtos.SearchItem;
import com.ruda.wcp.module.portal.info.dto.PortalInfoDtos.Weather;
import com.ruda.wcp.module.portal.info.service.ExtSearchService;
import com.ruda.wcp.module.portal.info.service.PortalInfoService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

/** 홈 '오늘의 정보' API. 로그인 사용자만 호출한다. */
@Tag(name = "포털 홈 오늘의 정보")
@RestController // JSON 응답 Controller
@RequestMapping("/api/portal/info")
@Validated // 요청 파라미터 검증 활성화
@RequiredArgsConstructor // final 필드 생성자 주입
public class PortalInfoController {

    private final PortalInfoService infoService;
    private final ExtSearchService searchService;

    @Operation(summary = "오늘의 정보 카드 목록")
    @GetMapping("/summary")
    public CommonResponse<List<Card>> summary() {
        return CommonResponse.ok(infoService.getSummary());
    }

    @Operation(summary = "기준 사업장 날씨·미세먼지")
    @GetMapping("/weather")
    public CommonResponse<Weather> weather() {
        return CommonResponse.ok(infoService.getWeather());
    }

    @Operation(summary = "환율(매매기준율)")
    @GetMapping("/exchange-rates")
    public CommonResponse<Rates> exchangeRates(
            @RequestParam(name = "cur_units", required = false) @Size(max = 4) List<String> curUnits) {
        return CommonResponse.ok(infoService.getRates(curUnits));
    }

    @Operation(summary = "외부 검색")
    @GetMapping("/search")
    public CommonResponse<List<SearchItem>> search(
            @RequestParam("type") @Pattern(regexp = "news|blog|webkr|kin") String type,
            @RequestParam("q") @Size(min = 2, max = 50) String query) {
        return CommonResponse.ok(searchService.search(type, query));
    }
}
