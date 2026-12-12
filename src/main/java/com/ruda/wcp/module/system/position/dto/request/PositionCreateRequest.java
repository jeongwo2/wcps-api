package com.ruda.wcp.module.system.position.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.ruda.wcp.module.system.position.model.Position;

import jakarta.validation.constraints.AssertTrue;
import com.ruda.wcp.module.system.position.PositionPatterns;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.position.dto.request.PositionCreateRequest
 * 프로그램 목적: 직급·직책 기준 등록 요청 데이터를 받는다. 공통 항목은 부모(PositionBaseRequest), 여기에는 등록 시에만 받는 구분·코드를 둔다.
 *  - 업무 설명: PK(position_id)는 DB 가 발급하므로 받지 않는다(과다 할당 방지). 구분·코드는 업무 키라 수정 대상이 아니다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 구분·코드 검증  2) 등록용 DB 모델 변환
 * 코딩 순서 : ① 부모 상속 → ② 등록 전용 필드·검증 → ③ toModel()
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성
 * ============================================================================
 */
@Getter // getter 자동 생성
@Setter // setter 자동 생성 (JSON → DTO 변환용)
public class PositionCreateRequest extends PositionBaseRequest {

    /** 코드 접두가 선택한 구분과 맞아야 한다(직급 코드에 직책 접두를 쓰는 실수 방지). */
    @AssertTrue(message = "코드 접두가 기준 구분과 맞지 않습니다. (직급 GR, 직책 PO, 직무 JB, 직군 JG)")
    public boolean isCodePrefixMatched() {
        return stdType == null || posCode == null || stdType.isValidCode(posCode);
    }

    /** 기준 구분 (직급/직책/직무/직군) */
    @NotNull
    @JsonProperty("type")
    private PositionStandardType stdType;

    /** 기준 코드: 구분 접두 2자 + 숫자 5자리(총 7자). 직급 GR, 직책 PO, 직무 JB, 직군 JG (예: GR00001) */
    @NotBlank
    @Pattern(regexp = PositionPatterns.CODE, message = "코드는 구분 접두(GR·PO·JB·JG) + 숫자 5자리(7자리)로 입력해 주세요.")
    @JsonProperty("code")
    private String posCode;

    /**
     * 메소드명 : toModel
     * 하는 일  : 등록용 DB 모델 생성 (PK 는 null → INSERT 후 DB 가 발급)
     * @return 구분·코드까지 채워진 Position
     */
    public Position toModel() {
        Position position = toModel(null);
        position.setStdTypeCode(stdType.name());
        position.setPosCode(posCode);
        return position;
    }
}

/* ============================================================================
 * [코드 리뷰] 등록 전용 DTO. 데이터 흐름: POST JSON → DTO → @Valid → toModel() → insertPosition.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 업무 키 분리 : 구분·코드는 등록 시에만 받고 수정 DTO 에는 두지 않아, 키 변경을 원천 차단한다.
 * 2) 요청 전용 DTO : DB 모델을 직접 받지 않고 받을 항목만 DTO 에 둔다(PK·감사 컬럼 조작 방지).
 * ============================================================================
 */
