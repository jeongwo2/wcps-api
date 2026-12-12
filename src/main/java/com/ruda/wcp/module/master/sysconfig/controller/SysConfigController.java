package com.ruda.wcp.module.master.sysconfig.controller;

import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.module.master.sysconfig.dto.request.SysConfigSaveRequest;
import com.ruda.wcp.module.master.sysconfig.dto.request.SysConfigSearchRequest;
import com.ruda.wcp.module.master.sysconfig.dto.response.SysConfigResponse;
import com.ruda.wcp.module.master.sysconfig.service.SysConfigService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.sysconfig.controller.SysConfigController
 * 프로그램 목적: 시스템 환경설정 REST API (/api/master/system-configs). 업무 로직·try-catch 없이 Service 에 위임
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "시스템 환경설정")
@Slf4j
@RestController
@RequestMapping("/api/master/system-configs")
@RequiredArgsConstructor
public class SysConfigController {

    private final SysConfigService sysConfigService;

    /**
     * 메소드명 : getConfigs
     * 하는 일  : GET /api/master/system-configs 요청을 받아 sysConfigService.getConfigs 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<SysConfigResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/master/system-configs 호출
     * </pre>
     */
    @Operation(summary = "환경설정 목록 조회")
    @GetMapping
    public CommonResponse<PageResponse<SysConfigResponse>> getConfigs(@Valid @ModelAttribute SysConfigSearchRequest condition) {
        log.info("[Controller] SysConfigController.getConfigs request");
        return CommonResponse.ok(sysConfigService.getConfigs(condition));
    }

    /**
     * 메소드명 : createConfig
     * 하는 일  : POST /api/master/system-configs 요청을 받아 sysConfigService.createConfig 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - SysConfigResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/master/system-configs 호출
     * </pre>
     */
    @Operation(summary = "환경설정 등록")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<SysConfigResponse> createConfig(@Valid @RequestBody SysConfigSaveRequest request) {
        log.info("[Controller] SysConfigController.createConfig request");
        return CommonResponse.ok(sysConfigService.createConfig(request));
    }

    /**
     * 메소드명 : updateConfig
     * 하는 일  : PUT /api/master/system-configs/{configId} 요청을 받아 sysConfigService.updateConfig 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param configId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - SysConfigResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 PUT /api/master/system-configs/{configId} 호출
     * </pre>
     */
    @Operation(summary = "환경설정 수정")
    @PutMapping("/{configId}")
    public CommonResponse<SysConfigResponse> updateConfig(@PathVariable @Positive Long configId,
            @Valid @RequestBody SysConfigSaveRequest request) {
        log.info("[Controller] SysConfigController.updateConfig request");
        return CommonResponse.ok(sysConfigService.updateConfig(configId, request));
    }

    /**
     * 메소드명 : deleteConfig
     * 하는 일  : DELETE /api/master/system-configs/{configId} 요청을 받아 sysConfigService.deleteConfig 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param configId 경로 변수
     * @return 공통 응답(CommonResponse) - Void
     * <pre>
     *  [사용처] 화면(프런트)에서 DELETE /api/master/system-configs/{configId} 호출
     * </pre>
     */
    @Operation(summary = "환경설정 삭제")
    @DeleteMapping("/{configId}")
    public CommonResponse<Void> deleteConfig(@PathVariable @Positive Long configId) {
        log.info("[Controller] SysConfigController.deleteConfig request");
        sysConfigService.deleteConfig(configId);
        return CommonResponse.ok();
    }
}

/* ============================================================================
 * [코드 리뷰] 시스템 환경설정 컨트롤러(/api/master/system-configs). 목록·등록·수정·삭제.
 * - 사용처: 환경설정 관리 화면. 인가(관리자·작성자·소유자)는 Service 가 서버에서 판단한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 컨트롤러는 얇게: 요청 검증(@Valid·@Positive)과 응답 변환만 하고 업무 판단은 Service 에 둔다.
 * 2) @Valid 와 서버 검증: 화면 검증이 있어도 서버에서 Bean Validation 으로 다시 검사한다(우회 방지).
 * ============================================================================
 */
