package com.ruda.wcp.module.system.application.dto.request;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/** 시스템 수정 요청 = 공통 항목(SystemBaseRequest) + 버전값(상세 조회 때 받은 version = updated_at). */
@Getter
@Setter
public class SystemUpdateRequest extends SystemBaseRequest {

    /** 낙관적 잠금 버전 (상세 응답의 version 그대로) */
    @NotNull
    private LocalDateTime version;
}
