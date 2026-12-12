package com.ruda.wcp.module.access.program.dto.request;

import java.util.List;

import com.ruda.wcp.global.validation.YesNo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.program.dto.request.ApiPermissionSaveRequest
 * 프로그램 목적: 권한그룹별 API 호출 허용 일괄 저장 요청
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class ApiPermissionSaveRequest {

    @NotNull
    @Size(max = 1000)
    @Valid
    private List<Item> permissions;

    @Getter
    @Setter
    public static class Item {

        @NotNull
        @Positive
        private Long progId;

        @NotBlank
        @YesNo
        private String accessYn;
    }
}
