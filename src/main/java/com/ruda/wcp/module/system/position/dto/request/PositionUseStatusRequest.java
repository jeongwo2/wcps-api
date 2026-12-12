package com.ruda.wcp.module.system.position.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

import com.ruda.wcp.global.validation.YesNo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.position.dto.request.PositionUseStatusRequest
 * 프로그램 목적: 직급·직책 기준의 사용여부를 여러 건 한 번에 변경하는 요청을 받는다(목록 "사용여부 변경").
 *  - 업무 설명: 선택한 기준 ID 목록 전체를 같은 사용여부(Y/N)로 바꾼다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class PositionUseStatusRequest {

    /** 대상 기준 ID 목록 (1~100건) */
    @NotEmpty
    @Size(max = 100)
    private List<@NotNull @Positive Long> ids;

    /** 변경할 사용 여부 (Y/N) */
    @NotBlank
    @YesNo
    @JsonProperty("use_yn")
    private String useYn;

    /** 변경 사유 (감사 추적용) */
    @NotBlank
    @Size(max = 500)
    @JsonProperty("change_reason")
    private String changeReason;
}

/* ============================================================================
 * [코드 리뷰] 사용여부 일괄 변경 DTO. 데이터 흐름: PATCH JSON → DTO → @Valid → updateUseStatus(IN 절).
 * [초보 개발자 핵심 개념] 다건 PK 는 @Positive 원소 검증 + 최대 건수 제한으로 과도 요청을 막는다.
 * ============================================================================
 */
