package com.ruda.wcp.module.system.employee.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 사원 목록 엑셀 다운로드 조건과 개인정보 접근 이력에 남길 사유. */
@Getter
@Setter
public class EmployeeExportRequest extends EmployeeSearchRequest {

    @NotBlank
    @Size(max = 200)
    private String downloadReason;
}
