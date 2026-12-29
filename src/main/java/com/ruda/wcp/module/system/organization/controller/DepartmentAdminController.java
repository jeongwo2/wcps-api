package com.ruda.wcp.module.system.organization.controller;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.module.system.organization.dto.request.DepartmentBaseRequest;
import com.ruda.wcp.module.system.organization.dto.request.DepartmentMemberSearch;
import com.ruda.wcp.module.system.organization.dto.request.DepartmentOrderRequest;
import com.ruda.wcp.module.system.organization.dto.request.DepartmentUpdateRequest;
import com.ruda.wcp.module.system.organization.dto.response.DepartmentDeactivationResponse;
import com.ruda.wcp.module.system.organization.dto.response.DepartmentDetailResponse;
import com.ruda.wcp.module.system.organization.dto.response.DepartmentMemberResponse;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import com.ruda.wcp.module.system.organization.dto.request.DepartmentAdminSearchRequest;
import com.ruda.wcp.module.system.organization.dto.response.DepartmentAdminTreeResponse;
import com.ruda.wcp.module.system.organization.service.DepartmentService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 부서 관리 화면의 관리자 API. */
@RestController
@RequestMapping("/api/admin/departments")
@RequiredArgsConstructor
public class DepartmentAdminController {
    private final DepartmentService departmentService;

    @GetMapping("/{deptId}")
    public CommonResponse<DepartmentDetailResponse> getDepartment(@PathVariable @Positive Long deptId) {
        return CommonResponse.ok(departmentService.getDepartment(deptId));
    }

    @GetMapping("/{deptId}/members")
    public CommonResponse<PageResponse<DepartmentMemberResponse>> getMembers(
            @PathVariable @Positive Long deptId, @Valid @ModelAttribute DepartmentMemberSearch search) {
        return CommonResponse.ok(departmentService.members(deptId, search));
    }

    @GetMapping("/{deptId}/deactivation-check")
    public CommonResponse<DepartmentDeactivationResponse> checkDeactivation(@PathVariable @Positive Long deptId) {
        return CommonResponse.ok(departmentService.checkDeactivation(deptId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<DepartmentDetailResponse> createDepartment(@Valid @RequestBody DepartmentBaseRequest request) {
        return CommonResponse.ok(departmentService.createDepartment(request));
    }

    @PutMapping("/{deptId}")
    public CommonResponse<DepartmentDetailResponse> updateDepartment(
            @PathVariable @Positive Long deptId, @Valid @RequestBody DepartmentUpdateRequest request) {
        return CommonResponse.ok(departmentService.updateDepartment(deptId, request));
    }

    @PatchMapping("/order")
    public CommonResponse<Void> saveOrder(@Valid @RequestBody DepartmentOrderRequest request) {
        departmentService.saveOrder(request);
        return CommonResponse.ok();
    }

    @GetMapping("/tree")
    public CommonResponse<List<DepartmentAdminTreeResponse>> tree(@Valid @ModelAttribute DepartmentAdminSearchRequest search) {
        return CommonResponse.ok(departmentService.getAdminTree(search).stream()
                .map(DepartmentAdminTreeResponse::from).toList());
    }
}
