package com.ruda.wcp.module.auth.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 관리자 계정 요청 처리 상태와 내부 메모.
 */
public record AccountRequestUpdateRequest(
        @JsonProperty("status_code")
        @NotBlank
        @Pattern(regexp = "IN_PROGRESS|COMPLETED|REJECTED")
        String statusCode,
        @JsonProperty("admin_comment")
        @Size(max = 500)
        String adminComment) {

    @Override
    public String toString() {
        return "AccountRequestUpdateRequest[redacted]";
    }
}
