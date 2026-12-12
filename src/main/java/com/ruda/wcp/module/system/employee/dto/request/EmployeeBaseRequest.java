package com.ruda.wcp.module.system.employee.dto.request;

import org.apache.commons.lang3.StringUtils;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ruda.wcp.global.util.KoreanValidationUtils;
import com.ruda.wcp.module.system.employee.model.Employee;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 사원 등록·수정 공통 항목. PK·시스템 ID·감사 컬럼은 요청에서 받지 않는다. */
@Getter
@Setter
public abstract class EmployeeBaseRequest {

    @NotBlank
    @Size(max = 30)
    @Pattern(regexp = "[A-Za-z0-9][A-Za-z0-9._-]{0,29}")
    private String employeeNo;

    @Size(max = 50)
    private String employeeCardNo;

    @NotBlank
    @Size(max = 50)
    private String employeeNm;

    @NotNull
    @Positive
    private Long deptId;

    @Size(max = 20)
    private String positionCode;

    @Size(max = 20)
    private String dutyCode;

    @NotBlank
    @Pattern(regexp = "ACTIVE|ON_LEAVE|RETIRED")
    private String statusCode;

    @Size(max = 100)
    private String email;

    @Size(max = 20)
    private String mobileNo;

    @Size(max = 10)
    @Pattern(regexp = "|[0-9]{2,10}", message = "내선번호는 숫자 2~10자리로 입력해 주세요.")
    private String extensionNo;

    /**
     * 메소드명 : isEmailFormatValid
     * 하는 일  : 검증 규칙: EmailFormat 가 형식에 맞는지 확인한다(Bean Validation @AssertTrue).
     * @return 형식이 맞으면 true
     * <pre>
     *  [사용처] Bean Validation 자동 호출
     * </pre>
     */
    @JsonIgnore
    @AssertTrue(message = "이메일 형식이 올바르지 않습니다.")
    public boolean isEmailFormatValid() {
        return StringUtils.isEmpty(email) || KoreanValidationUtils.isValidEmail(email);
    }

    /**
     * 메소드명 : isMobileNoFormatValid
     * 하는 일  : 검증 규칙: MobileNoFormat 가 형식에 맞는지 확인한다(Bean Validation @AssertTrue).
     * @return 형식이 맞으면 true
     * <pre>
     *  [사용처] Bean Validation 자동 호출
     * </pre>
     */
    @JsonIgnore
    @AssertTrue(message = "연락처 형식이 올바르지 않습니다.")
    public boolean isMobileNoFormatValid() {
        return StringUtils.isEmpty(mobileNo)
                || KoreanValidationUtils.isValidMobile(mobileNo)
                || KoreanValidationUtils.isValidTel(mobileNo);
    }

    /**
     * 메소드명 : toModel
     * 하는 일  : 요청 DTO 를 저장용 모델로 변환한다. PK·감사 컬럼은 요청에서 받지 않고 Service 가 채운다.
     * @param employeeId 입력값
     * @return 저장용 모델
     * <pre>
     *  [사용처] Service 의 등록·수정
     * </pre>
     */
    protected Employee toModel(Long employeeId) {
        Employee employee = new Employee();
        employee.setEmployeeId(employeeId);
        employee.setEmployeeNo(StringUtils.trim(employeeNo));
        employee.setEmployeeCardNo(StringUtils.trimToNull(employeeCardNo));
        employee.setEmployeeNm(StringUtils.trim(employeeNm));
        employee.setDeptId(deptId);
        employee.setPositionCode(StringUtils.trimToNull(positionCode));
        employee.setDutyCode(StringUtils.trimToNull(dutyCode));
        employee.setStatusCode(statusCode);
        employee.setEmail(StringUtils.trimToNull(email));
        employee.setMobileNo(StringUtils.trimToNull(mobileNo));
        employee.setExtensionNo(StringUtils.trimToNull(extensionNo));
        return employee;
    }
}
