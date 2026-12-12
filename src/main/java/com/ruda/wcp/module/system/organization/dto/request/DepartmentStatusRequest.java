package com.ruda.wcp.module.system.organization.dto.request;

import com.ruda.wcp.global.validation.YesNo;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/** 부서 사용 상태 변경 요청 (미사용 = 소프트 삭제). */
@Getter
@Setter
public class DepartmentStatusRequest {

    @NotBlank
    @YesNo
    private String useYn;
}
