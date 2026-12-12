package com.ruda.wcp.module.auth.dto.request;

import com.ruda.wcp.global.request.PageCondition;

import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

/**
 * 관리자 계정 요청 목록 검색 조건.
 */
@Getter
@Setter
public class AccountRequestSearchRequest extends PageCondition {
    @Pattern(regexp = "^(REQUESTED|IN_PROGRESS|COMPLETED|REJECTED)?$")
    private String statusCode;

    @Pattern(regexp = "^(SIGNUP|ID_RECOVERY|PASSWORD_RESET)?$")
    private String requestTypeCode;
}
