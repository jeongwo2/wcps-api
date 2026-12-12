package com.ruda.wcp.module.access.usergroup.dto.request;

import java.time.LocalDateTime;

import com.ruda.wcp.global.validation.YesNo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.usergroup.dto.request.UserGroupStatusRequest
 * 프로그램 목적: 그룹 사용여부(사용중지/재개) 변경 요청. 사유 + 동시 수정 확인 version.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class UserGroupStatusRequest {

    @NotBlank
    @YesNo
    private String useYn;

    @NotBlank
    @Size(max = 500)
    private String changeReason;

    /** 동시 수정 확인 값 = 조회 시 받은 updated_at */
    @NotNull
    private LocalDateTime version;
}
