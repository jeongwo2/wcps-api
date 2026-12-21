package com.ruda.wcp.module.system.appointment.dto.request;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

import java.time.LocalDate;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.springframework.format.annotation.DateTimeFormat;

import com.ruda.wcp.global.request.PageCondition;
import com.ruda.wcp.module.system.appointment.ApptStatus;
import com.ruda.wcp.module.system.appointment.ApptType;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.appointment.dto.request.AppointmentSearchRequest
 * 프로그램 목적: 발령 목록·상태 요약·엑셀의 조회 조건. 페이징은 PageCondition 을 상속한다(엑셀은 page/size 무시).
 *  - 업무 설명: API 값(RESERVED 등)을 DB 저장값으로 바꾸는 getter 를 제공해 Mapper 는 DB 값만 다룬다.
 * 변경이력: 2026.12.13  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class) // 설계서 계약: JSON 필드는 snake_case
public class AppointmentSearchRequest extends PageCondition {

    private static final String SRC_REGEXP = "^(HR|LOCAL)$";

    @NotNull
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate applyFrom;

    @NotNull
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate applyTo;

    @Size(max = 9)
    private List<ApptType> apptTypes;

    @Positive
    private Long deptId;

    private boolean includeChild;

    @Pattern(regexp = SRC_REGEXP, message = "원천은 HR 또는 LOCAL 만 입력할 수 있습니다.")
    private String srcTypeCode;

    private ApptStatus statusCode;

    @Size(max = 50)
    private String keyword;

    /** Mapper 용: 유형 이름 목록 (비어 있으면 null → 조건 없음) */
    public List<String> getApptTypeNames() {
        return apptTypes == null || apptTypes.isEmpty() ? null : apptTypes.stream().map(ApptType::name).toList();
    }

    /** Mapper 용: 상태의 DB 저장값 */
    public String getStatusDbCode() {
        return statusCode == null ? null : statusCode.getDbCode();
    }

    // ---- 설계서 계약의 snake_case 쿼리 파라미터 별칭 (Spring 쿼리 바인딩은 camelCase 만 기본 지원) ----
    @JsonIgnore // JSON 본문은 @JsonNaming 이 처리하므로 쿼리 파라미터 별칭은 Jackson 에서 제외
    public void setApply_from(LocalDate value) {
        this.applyFrom = value;
    }

    @JsonIgnore // JSON 본문은 @JsonNaming 이 처리하므로 쿼리 파라미터 별칭은 Jackson 에서 제외
    public void setApply_to(LocalDate value) {
        this.applyTo = value;
    }

    @JsonIgnore // JSON 본문은 @JsonNaming 이 처리하므로 쿼리 파라미터 별칭은 Jackson 에서 제외
    public void setAppt_types(List<ApptType> value) {
        this.apptTypes = value;
    }

    @JsonIgnore // JSON 본문은 @JsonNaming 이 처리하므로 쿼리 파라미터 별칭은 Jackson 에서 제외
    public void setDept_id(Long value) {
        this.deptId = value;
    }

    @JsonIgnore // JSON 본문은 @JsonNaming 이 처리하므로 쿼리 파라미터 별칭은 Jackson 에서 제외
    public void setInclude_child(boolean value) {
        this.includeChild = value;
    }

    @JsonIgnore // JSON 본문은 @JsonNaming 이 처리하므로 쿼리 파라미터 별칭은 Jackson 에서 제외
    public void setSrc_type_code(String value) {
        this.srcTypeCode = value;
    }

    @JsonIgnore // JSON 본문은 @JsonNaming 이 처리하므로 쿼리 파라미터 별칭은 Jackson 에서 제외
    public void setStatus_code(ApptStatus value) {
        this.statusCode = value;
    }
}
