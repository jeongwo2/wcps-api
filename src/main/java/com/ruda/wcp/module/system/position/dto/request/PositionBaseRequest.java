package com.ruda.wcp.module.system.position.dto.request;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.ruda.wcp.global.validation.UpperSnakeCode;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.system.position.model.Position;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.position.dto.request.PositionBaseRequest
 * 프로그램 목적: 직급·직책 기준 등록·수정 요청의 공통 항목과 검증 규칙을 한곳에 두어, 등록/수정 DTO 에 중복 선언하지 않게 한다.
 *  - 업무 설명: 길이 상한은 tb_position 컬럼 길이와 같다. 적용시스템(목록)은 콤마 문자열로 변환해 저장한다.
 *               구분(stdTypeCode)·코드(posCode)는 업무 키라 등록 시에만 받는다(여기서 다루지 않음).
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 공통 필드 선언  2) 입력 검증 규칙  3) DB 모델 변환(toModel)
 * 코딩 순서 : ① 테이블 컬럼 확인 → ② 필드·검증 어노테이션 → ③ toModel 변환
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성
 * ============================================================================
 */
@Getter // getter 자동 생성
@Setter // setter 자동 생성 (JSON → DTO 변환 시 Jackson 이 사용)
public abstract class PositionBaseRequest { // abstract: 등록/수정 DTO 가 상속

    @NotBlank
    @Size(max = 100) // pos_nm 컬럼 길이
    @JsonProperty("name")
    private String posNm;

    @Size(max = 100) // pos_nm_en 컬럼 길이
    @JsonProperty("name_en")
    private String posNmEn;

    /** 상위 기준 ID (최상위는 null) */
    @Positive
    @JsonProperty("parent_id")
    private Long parentPosId;

    @NotNull
    @PositiveOrZero // 0 이상
    @JsonProperty("sort_order")
    private Integer sortOrdr;

    @NotNull // 적용 시작일 필수(화면 * 항목)
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    @JsonProperty("valid_from")
    private LocalDate validFrom;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    @JsonProperty("valid_to")
    private LocalDate validTo;

    /** 적용 시스템 코드 목록 (최대 10개, 각 20자). 저장 시 콤마로 합친다. */
    @Size(max = 10)
    @NotEmpty
    @JsonProperty("system_codes")
    private List<@NotBlank @UpperSnakeCode @Size(max = 20) String> applySysCodes;

    @NotBlank
    @YesNo
    @JsonProperty("use_yn")
    private String useYn;

    /** 임시저장만 별도 저장 상태이고, 적용 상태는 기간과 기준일로 계산한다. */
    private boolean draft;

    @Size(max = 500)
    private String remark;

    /** 변경 사유 (화면 * 항목). 감사 추적용으로 받는다(별도 이력 테이블은 두지 않음). */
    @NotBlank
    @Size(max = 500)
    @JsonProperty("change_reason")
    private String changeReason;

    /**
     * 메소드명 : toModel
     * 하는 일  : 공통 항목을 DB 모델로 옮긴다. 감사 컬럼(등록자·수정자)은 Service 에서 로그인 정보로 설정한다.
     * @param positionId 기준 PK (등록은 null - DB 가 발급, 수정은 URL 경로 값)
     * @return 공통 항목이 채워진 Position
     */
    protected Position toModel(Long positionId) {
        Position position = new Position();
        position.setPositionId(positionId);
        position.setPosNm(posNm);
        position.setPosNmEn(posNmEn);
        position.setParentPosId(parentPosId);
        position.setSortOrdr(sortOrdr);
        position.setValidFrom(validFrom);
        position.setValidTo(validTo);
        position.setApplySysCodes(joinApplySysCodes());
        position.setUseYn(useYn);
        position.setRemark(remark);
        position.setDraft(draft);
        position.setChangeReason(changeReason);
        return position;
    }

    /** 적용 시스템 목록을 콤마 구분 문자열로 합친다(빈 목록은 null). */
    private String joinApplySysCodes() {
        if (applySysCodes == null || applySysCodes.isEmpty()) {
            return null;
        }
        return String.join(",", applySysCodes);
    }
}

/* ============================================================================
 * [코드 리뷰] 등록·수정 공통 항목의 단일 원본. 데이터 흐름: JSON → DTO → @Valid → toModel → Mapper.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 컨테이너 원소 검증 : List<@UpperSnakeCode String> 처럼 목록 안 각 값에도 규칙을 적용한다.
 * 2) 저장 형태 변환 : 화면은 목록, DB 는 1컬럼(콤마 문자열). 변환을 toModel 한곳에서만 수행한다.
 * ============================================================================
 */
