package com.ruda.wcp.module.auth.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.ruda.wcp.global.util.KoreanValidationUtils;
import com.ruda.wcp.module.system.user.dto.request.UserCreateRequest;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 로그인 전 계정 관련 요청. 비밀번호·인증 토큰은 받지 않으며 관리자가 별도로 본인 확인 후 처리한다.
 */
public record AccountRequestSubmission(
        @JsonProperty("request_type_code")
        @NotBlank
        @Pattern(regexp = "SIGNUP|ID_RECOVERY|PASSWORD_RESET")
        String requestTypeCode,
        @JsonProperty("applicant_name")
        @NotBlank
        @Size(max = 50)
        String applicantName,
        @JsonProperty("login_id")
        @Size(max = 50)
        String loginId,
        @JsonProperty("dept_nm")
        @Size(max = 100)
        String departmentName,
        @NotBlank
        @Size(max = 100)
        String email,
        @JsonProperty("mobile_no")
        @Size(max = 20)
        String mobileNo,
        @Size(max = 500)
        String message) {

    /**
     * 메소드명 : isRequestDetailsValid
     * 하는 일  : 검증 규칙: RequestDetails 가 형식에 맞는지 확인한다(Bean Validation @AssertTrue).
     * @return 형식이 맞으면 true
     * <pre>
     *  [사용처] Bean Validation 자동 호출
     * </pre>
     */
    @JsonIgnore
    @AssertTrue(message = "요청 유형에 맞는 로그인 ID를 입력해 주세요.")
    public boolean isRequestDetailsValid() {
        return switch (requestTypeCode == null ? "" : requestTypeCode) {
            case "SIGNUP", "PASSWORD_RESET" -> loginId != null && !loginId.isBlank();
            case "ID_RECOVERY" -> loginId == null || loginId.isBlank();
            default -> false;
        };
    }

    /**
     * 메소드명 : isLoginIdFormatValid
     * 하는 일  : 검증 규칙: LoginIdFormat 가 형식에 맞는지 확인한다(Bean Validation @AssertTrue).
     * @return 형식이 맞으면 true
     * <pre>
     *  [사용처] Bean Validation 자동 호출
     * </pre>
     */
    @JsonIgnore
    @AssertTrue(message = "로그인 ID 형식이 올바르지 않습니다.")
    public boolean isLoginIdFormatValid() {
        return loginId == null || loginId.isBlank()
                || loginId.trim().matches(UserCreateRequest.LOGIN_ID_REGEXP);
    }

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
        return email != null && KoreanValidationUtils.isValidEmail(email.trim());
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
    @AssertTrue(message = "휴대전화번호 형식이 올바르지 않습니다.")
    public boolean isMobileNoFormatValid() {
        return mobileNo == null || mobileNo.isBlank() || KoreanValidationUtils.isValidMobile(mobileNo.trim());
    }

    @Override
    public String toString() {
        return "AccountRequestSubmission[redacted]";
    }
}
