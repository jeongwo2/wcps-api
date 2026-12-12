package com.ruda.wcp.module.system.position.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Positive;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.position.dto.request.PositionDeleteRequest
 * 프로그램 목적: 직급·직책 기준 삭제 요청 본문(변경 사유 + 동시 수정 확인 version)을 받는다.
 *  - 업무 설명: PK 는 URL 경로. 하위 기준이 있으면 삭제할 수 없다(Service 검증 + DB FK).
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class PositionDeleteRequest {

    /** 동시 수정 확인 값 = 조회 시 받은 updated_at. 불일치 시 409 */
    @NotNull
    @Positive
    private Long version;

    /** 변경 사유 (감사 추적용). 별도 이력 테이블은 두지 않는다. */
    @NotBlank
    @Size(max = 500)
    @JsonProperty("change_reason")
    private String changeReason;
}

/* ============================================================================
 * [코드 리뷰] 삭제 요청 본문 DTO. 데이터 흐름: DELETE JSON → DTO → @Valid → deletePosition(낙관적 잠금 + 하위 확인).
 * [초보 개발자 핵심 개념] 삭제도 사유·버전을 받아 감사 추적과 동시성 충돌을 함께 처리한다.
 * ============================================================================
 */
