package com.ruda.wcp.module.system.appointment.dto.request;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.system.appointment.ApptType;
import com.ruda.wcp.module.system.appointment.model.Appointment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.appointment.dto.request.AppointmentBaseRequest
 * 프로그램 목적: 발령 등록·사전검증·수정 요청의 공통 항목과 형식 검증, toModel 변환
 *  - 업무 설명: 유형별 필수 항목(이동은 부서, 겸직은 종료예정일 등)은 형식 검증이 아니라 AppointmentValidator 가 판단한다.
 *  - 보안      : PK·감사 컬럼·상태·원천은 요청으로 받지 않는다(과다 할당 방지). 길이 상한은 DB 컬럼과 같다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.12.13  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class) // 설계서 계약: JSON 필드는 snake_case
public abstract class AppointmentBaseRequest { // abstract: 등록/수정 DTO 가 상속

    private static final String CODE_REGEXP = "^[A-Za-z0-9_]{1,20}$";

    @NotNull
    @Positive
    private Long userId;

    @NotNull
    private ApptType apptType;

    @NotNull
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate applyDate;

    @Positive
    private Long afterDeptId;

    @YesNo
    private String mainYn;

    @Pattern(regexp = CODE_REGEXP, message = "직급 코드 형식이 올바르지 않습니다.")
    private String afterPositionCode;

    @Pattern(regexp = CODE_REGEXP, message = "직책 코드 형식이 올바르지 않습니다.")
    private String afterDutyCode;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate concEndDate;

    @Size(max = 50)
    private String docNo;

    @NotBlank
    @Size(max = 200)
    private String reason;

    /** 겸직 유형은 항상 N, 그 외에는 요청값(없으면 Y). 서버가 확정하므로 클라이언트가 겸직을 원소속으로 속일 수 없다. */
    public String resolveMainYn() {
        if (apptType != null && apptType.isConcurrent()) {
            return YesNo.N;
        }
        return mainYn == null ? YesNo.Y : mainYn;
    }

    /** 신규 발령(적용대기) INSERT 모델. 변경 전 값·번호·감사 컬럼은 Service 가 채운다. */
    public Appointment toModel() {
        Appointment model = new Appointment();
        model.setUserId(userId);
        model.setTransferTypeCode(apptType.name());
        model.setEffectiveDate(applyDate);
        model.setToDeptId(afterDeptId);
        model.setToPositionCode(afterPositionCode);
        model.setToDutyCode(afterDutyCode);
        model.setMainYn(resolveMainYn());
        model.setConcEndDate(concEndDate);
        model.setDocNo(docNo);
        model.setReason(reason);
        return model;
    }
}
