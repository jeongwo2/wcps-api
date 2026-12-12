package com.ruda.wcp.module.system.organization.dto.request;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/** 부서 수정 요청 = 공통 항목(DepartmentBaseRequest) + 버전값(상세 조회 때 받은 version). */
@Getter
@Setter
public class DepartmentUpdateRequest extends DepartmentBaseRequest {

    /** 낙관적 잠금 버전 (상세 응답의 version 그대로) */
    @NotNull
    private LocalDateTime version;
}
