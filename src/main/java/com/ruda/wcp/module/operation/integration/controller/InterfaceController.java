package com.ruda.wcp.module.operation.integration.controller;

import lombok.extern.slf4j.Slf4j;

import java.util.List;
import org.springframework.web.bind.annotation.*;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import com.ruda.wcp.global.response.*;
import com.ruda.wcp.module.operation.integration.dto.InterfaceDtos.*;
import com.ruda.wcp.module.operation.integration.service.InterfaceService;
import lombok.RequiredArgsConstructor;

/** 연계 조회와 실행 접수 전용. 외부 URL·전문·인증정보는 요청 입력으로 받지 않는다. */
@Slf4j
@RestController @RequestMapping("/api/operation/interfaces") @Validated @RequiredArgsConstructor
public class InterfaceController {
    private final InterfaceService service;
    @GetMapping("/systems") public CommonResponse<List<Source>> sources() {
        log.info("[Controller] InterfaceController.sources request"); return CommonResponse.ok(service.sources()); }
    @GetMapping("/runs") public CommonResponse<PageResponse<Run>> runs(@Valid @ModelAttribute Search search) {
        log.info("[Controller] InterfaceController.runs request"); return CommonResponse.ok(service.search(search)); }
    @GetMapping("/runs/{id}") public CommonResponse<Detail> detail(@PathVariable @Positive long id) {
        log.info("[Controller] InterfaceController.detail request"); return CommonResponse.ok(service.detail(id)); }
    @PostMapping("/retries") public CommonResponse<Receipt> retry(@Valid @RequestBody Retry body) {
        log.info("[Controller] InterfaceController.retry request"); return CommonResponse.ok(service.retry(body)); }
    @PostMapping("/systems/{code}/sync") public CommonResponse<Receipt> sync(@PathVariable @Pattern(regexp="HR|GW|ATT|ERP|SSO") String code, @Valid @RequestBody Trigger body) {
        log.info("[Controller] InterfaceController.sync request"); return CommonResponse.ok(service.sync(code, body)); }
    @PostMapping("/systems/{code}/connection-test") public CommonResponse<Connection> test(@PathVariable @Pattern(regexp="HR|GW|ATT|ERP|SSO") String code) {
        log.info("[Controller] InterfaceController.test request"); return CommonResponse.ok(service.test(code)); }
}
