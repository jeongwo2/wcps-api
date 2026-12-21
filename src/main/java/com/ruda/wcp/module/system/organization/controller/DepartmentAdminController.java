package com.ruda.wcp.module.system.organization.controller;

import com.ruda.wcp.global.response.CommonResponse;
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

    @GetMapping("/tree")
    public CommonResponse<List<DepartmentAdminTreeResponse>> tree(@Valid @ModelAttribute DepartmentAdminSearchRequest search) {
        return CommonResponse.ok(departmentService.getAdminTree(search).stream()
                .map(DepartmentAdminTreeResponse::from).toList());
    }
}
