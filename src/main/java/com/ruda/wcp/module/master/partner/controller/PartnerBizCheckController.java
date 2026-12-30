package com.ruda.wcp.module.master.partner.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.module.master.partner.dto.PartnerRequests;
import com.ruda.wcp.integration.publicdata.dto.PublicDataDto.BizResult;
import com.ruda.wcp.integration.publicdata.service.PublicDataService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * 거래처 화면(MYW_BP_INQ·CIM_BP_MGT)의 사업자 진위확인·상태조회. 로그인한 사용자만 호출한다.
 * 번호가 주소(접속 로그)에 남지 않게 둘 다 POST 를 쓰고 결과는 저장하지 않는다.
 */
@Tag(name = "거래처 사업자 확인")
@RestController // JSON 응답 Controller
@RequestMapping("/api/com/partners/biz-check")
@RequiredArgsConstructor // final 필드 생성자 주입
public class PartnerBizCheckController {

    private final PublicDataService service;

    @Operation(summary = "사업자 진위확인")
    @PostMapping("/verify")
    public CommonResponse<BizResult> verify(@Valid @RequestBody PartnerRequests.BizVerify request) {
        return CommonResponse.ok(service.verify(request.bizRegNo(), request.openDt(), request.ceoNm().trim()));
    }

    @Operation(summary = "사업자 상태조회")
    @PostMapping("/status")
    public CommonResponse<BizResult> status(@Valid @RequestBody PartnerRequests.BizStatus request) {
        return CommonResponse.ok(service.status(request.bizRegNo()));
    }
}
