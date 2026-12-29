package com.ruda.wcp.module.system.organization.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.module.system.organization.dto.response.DirectoryDepartmentResponse;
import com.ruda.wcp.module.system.organization.service.DirectoryService;
import com.ruda.wcp.module.system.organization.service.DirectoryService.PositionOption;
import com.ruda.wcp.module.system.position.dto.request.PositionSearchRequest.AdminPositionType;

import lombok.RequiredArgsConstructor;

/**
 * 포털 조직 선택과 임직원 찾기에 공개 조직 트리 및 직급·직책 선택값을 제공한다.
 * 변경이력: 2026.12.28 직급·직책 조회 추가. 직원 검색 메뉴 권한은 서비스에서 판정한다.
 */
@RestController
@RequestMapping("/api/portal/org")
@RequiredArgsConstructor
public class PortalOrganizationController {
    private final DirectoryService directoryService;

    @GetMapping("/tree")
    public CommonResponse<List<DirectoryDepartmentResponse>> tree() {
        return CommonResponse.ok(directoryService.getApprovalDepartments());
    }

    /** type은 RANK 또는 DUTY로 제한하고 실제 선택값은 인사 기준정보에서 읽는다. */
    @GetMapping("/positions")
    public CommonResponse<List<PositionOption>> positions(@RequestParam AdminPositionType type) {
        return CommonResponse.ok(directoryService.getPositions(type));
    }
}

/*
 * [코드 리뷰] 조직 트리는 기안에서도 재사용한다. 직급·직책 선택값은 디렉터리 메뉴 권한을 확인한다.
 * [핵심 개념] 1) Enum으로 조회 구분을 제한한다. 2) 공개 범위 판단은 서비스가 맡는다.
 */
