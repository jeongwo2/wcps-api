package com.ruda.wcp.module.system.user.dto.request;

import java.util.List;

import org.apache.commons.lang3.StringUtils;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ruda.wcp.global.util.KoreanValidationUtils;
import com.ruda.wcp.global.validation.UpperSnakeCode;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.system.user.model.User;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.user.dto.request.UserBaseRequest
 * 프로그램 목적: 사용자 등록·수정 요청의 공통 항목과 검증 규칙을 한곳에 둔다. 길이 상한은 tb_user 컬럼 길이와 같다.
 *  - 업무 설명: PK·비밀번호·잠금·상태·감사 컬럼은 요청 본문으로 받지 않는다(과다 할당 방지).
 *               잠금 상태는 잠금 해제 API 로만, 비밀번호는 등록 시 서버가 임시 발급한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 공통 필드·검증(@YesNo·@UpperSnakeCode·KoreanValidationUtils 재사용)  2) DB 모델 변환(toModel)
 * 코딩 순서 : ① 컬럼 확인 → ② 필드·검증 → ③ 이메일·휴대전화 형식 검증 → ④ toModel
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.12  WCPS    최초작성
 * ============================================================================
 */
@Getter // getter 자동 생성
@Setter // setter 자동 생성 (JSON → DTO)
public abstract class UserBaseRequest { // abstract: 등록/수정 DTO 가 상속해서 사용

    /** 한 사용자에게 지정할 수 있는 최대 권한그룹 수 */
    public static final int MAX_ROLE_COUNT = 20;

    /** 연결할 직원 ID. 직원이 아닌 사용자(외주·계약직 등)는 비우고 아래 이름·부서 등을 직접 입력한다. */
    @Positive
    private Long employeeId;

    @Size(max = 30) @jakarta.validation.constraints.Pattern(regexp = "[A-Za-z0-9_-]*") private String externalNo;
    @Size(max = 100) private String userNmEn;
    @Size(max = 30) @jakarta.validation.constraints.Pattern(regexp = "[0-9+() -]*") private String extensionTel;
    @Size(max = 500) private String adminMemo;
    @NotBlank @jakarta.validation.constraints.Pattern(regexp = "LOCAL|SSO") private String authTypeCode = "LOCAL";
    @NotNull private java.time.LocalDate validFrom = java.time.LocalDate.of(1900, 1, 1);
    @NotNull private java.time.LocalDate validTo = java.time.LocalDate.of(9999, 12, 31);

    @JsonIgnore @AssertTrue(message = "외부 계정은 관리번호와 만료일을 입력하고 계정 유효기간을 확인해 주세요.")
    public boolean isAccountPeriodValid() {
        return validFrom != null && validTo != null && !validFrom.isAfter(validTo)
                && (employeeId != null || (StringUtils.isNotBlank(externalNo) && validTo.getYear() < 9999));
    }

    @Size(max = 50) // user_nm 컬럼 길이 (직원 연결 시 무시, 직원 아닌 사용자는 필수)
    private String userNm;

    @Positive
    private Long deptId;

    /** 직급 코드 (직급 공통코드) */
    @Size(max = 20)
    @UpperSnakeCode
    private String positionCode;

    /** 직책 코드 (직책 공통코드) */
    @Size(max = 20)
    @UpperSnakeCode
    private String dutyCode;

    @Size(max = 100)
    private String email;

    @Size(max = 20)
    private String mobileNo;

    @NotBlank
    @YesNo // 공통 검증: Y/N
    private String useYn;

    /** 부여할 권한그룹 PK 목록 (빈 목록이면 권한 없음) */
    @NotNull
    @Size(max = MAX_ROLE_COUNT)
    private List<@NotNull @Positive Long> authorGrpIds;

    /** 이메일 형식 (공통 KoreanValidationUtils 재사용 - 정규식 재선언 금지). 빈 값은 허용. */
    @JsonIgnore // JSON 입출력 대상이 아님 (검증 전용)
    @AssertTrue(message = "직원을 선택하거나 사용자명을 입력해 주세요.")
    public boolean isProfileValid() {
        return employeeId != null || StringUtils.isNotBlank(userNm);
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
        return StringUtils.isEmpty(email) || KoreanValidationUtils.isValidEmail(email);
    }

    /** 휴대전화번호 형식 (공통 KoreanValidationUtils 재사용). 빈 값은 허용. */
    @JsonIgnore
    @AssertTrue(message = "휴대전화번호 형식이 올바르지 않습니다.")
    public boolean isMobileNoFormatValid() {
        return StringUtils.isEmpty(mobileNo) || KoreanValidationUtils.isValidMobile(mobileNo);
    }

    /**
     * 메소드명 : toModel
     * 하는 일  : 공통 항목을 DB 모델로 옮긴다. 빈 문자열은 null 로 저장해 "값 없음"을 하나로 통일한다.
     * @param userId 사용자 PK (등록은 null, 수정은 URL 경로 값)
     * @return 공통 항목이 채워진 User
     */
    protected User toModel(Long userId) {
        User user = new User();
        user.setUserId(userId);
        user.setEmployeeId(employeeId);
        user.setUseYn(useYn);
        user.setExternalNo(employeeId == null ? StringUtils.trimToNull(externalNo) : null);
        user.setUserNmEn(StringUtils.trimToNull(userNmEn));
        user.setExtensionTel(StringUtils.trimToNull(extensionTel));
        user.setAdminMemo(StringUtils.trimToNull(adminMemo));
        user.setAuthTypeCode(authTypeCode);
        user.setValidFrom(validFrom); user.setValidTo(validTo);
        if (employeeId != null) {
            user.setUserNmEn(null);
            return user; // 직원 연결 사용자: 인적 정보는 tb_employee 가 원본이라 사용자 쪽은 저장하지 않는다(DB CHECK 와 일치)
        }
        user.setUserNm(StringUtils.trim(userNm));
        user.setDeptId(deptId);
        user.setPositionCode(StringUtils.trimToNull(positionCode));
        user.setDutyCode(StringUtils.trimToNull(dutyCode));
        user.setEmail(StringUtils.trimToNull(email));
        user.setMobileNo(StringUtils.trimToNull(mobileNo));
        return user;
    }
}

/* ============================================================================
 * [코드 리뷰] 등록·수정 공통 항목의 단일 원본. 데이터 흐름: JSON → DTO → @Valid(@AssertTrue 포함) → toModel → UserMapper.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) @AssertTrue 메서드 검증 : 어노테이션이 없는 복잡한 규칙(공통 유틸 호출)도 boolean 메서드로 만들면 @Valid 가 함께 검사한다.
 * 2) 과다 할당(Mass Assignment) : 요청 DTO 에 없는 필드(lockYn, passwordHash 등)는 클라이언트가 보내도 바인딩되지 않는다.
 * ============================================================================
 */
