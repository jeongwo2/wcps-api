package com.ruda.wcp.module.access.menu.dto.request;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/** 메뉴 수정 요청 = 공통 항목(MenuBaseRequest) + 버전값(상세 조회 때 받은 updatedAt). */
@Getter
@Setter
public class MenuUpdateRequest extends MenuBaseRequest {

    /** 낙관적 잠금 버전 (상세 응답의 version 그대로) */
    @NotNull
    private LocalDateTime version;
}
