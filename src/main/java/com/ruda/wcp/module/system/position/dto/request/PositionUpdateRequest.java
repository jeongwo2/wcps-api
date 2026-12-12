package com.ruda.wcp.module.system.position.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.ruda.wcp.module.system.position.PositionPatterns;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import com.ruda.wcp.module.system.position.model.Position;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.position.dto.request.PositionUpdateRequest
 * 프로그램 목적: 직급·직책 기준 수정 요청 데이터를 받는다. 항목·검증은 부모(PositionBaseRequest)를 사용하고, 동시 수정 확인용 version 을 추가한다.
 *  - 업무 설명: PK 는 URL 경로로 받고, 구분·코드(업무 키)는 수정 대상이 아니다. version = 최종 변경 일시(updated_at).
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) version(낙관적 잠금) 수신  2) 수정용 DB 모델 변환
 * 코딩 순서 : ① 부모 상속 → ② version 필드 → ③ toModel(PK) 공개
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class PositionUpdateRequest extends PositionBaseRequest {

    /** 동시 수정 확인 값 = 화면이 조회 시 받은 updated_at. 불일치 시 409 */
    @NotNull
    @Positive
    private Long version;

    /** 코드는 참조 사용자가 없는 경우만 변경 가능하다. 생략하면 기존 코드를 유지한다. */
    @Pattern(regexp = PositionPatterns.CODE, message = "코드는 구분 접두(GR·PO·JB·JG) + 숫자 5자리(7자리)로 입력해 주세요.")
    @Size(max = 20)
    @JsonProperty("code")
    private String posCode;

    /**
     * 메소드명 : toModel
     * 하는 일  : 수정용 DB 모델 생성 (부모 protected 메서드를 Service 가 호출하도록 public 공개)
     * @param positionId URL 경로의 기준 PK
     * @return 수정 항목이 채워진 Position
     */
    @Override
    public Position toModel(Long positionId) {
        return super.toModel(positionId);
    }
}

/* ============================================================================
 * [코드 리뷰] 수정 전용 DTO. 데이터 흐름: PUT JSON → DTO → @Valid → toModel(PK) + version → updatePosition(낙관적 잠금).
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 낙관적 잠금 : 화면이 받은 version(updated_at)을 되돌려주고, DB 값과 다르면 "다른 사람이 먼저 변경"으로 보고 409.
 * 2) @Override 접근 확대 : 부모 protected 를 public 으로 재정의해 Service 가 호출하게 한다.
 * ============================================================================
 */
