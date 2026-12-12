package com.ruda.wcp.module.operation.log.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.log.dto.request.ErrorLogStatusRequest
 * 프로그램 목적: 오류 로그의 조치 상태 변경 요청을 받는다. PK 는 URL 경로로 받는다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class ErrorLogStatusRequest {

    @NotBlank
    @Pattern(regexp = "^(OPEN|IN_PROGRESS|CLOSED)$") // tb_sys_log.process_status_code 허용 값
    private String processStatusCode;
}
