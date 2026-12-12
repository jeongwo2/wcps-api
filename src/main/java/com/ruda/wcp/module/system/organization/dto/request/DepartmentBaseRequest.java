package com.ruda.wcp.module.system.organization.dto.request;

import java.time.LocalDate;

import org.apache.commons.lang3.StringUtils;

import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.system.organization.model.Department;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.organization.dto.request.DepartmentBaseRequest
 * 프로그램 목적: 부서 등록 요청(그대로 사용)이자 수정 요청(DepartmentUpdateRequest)의 공통 항목·검증.
 *  - 업무 설명: 계층 경로(dept_path)·깊이(dept_level)는 서버가 계산하므로 요청으로 받지 않는다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.12  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class DepartmentBaseRequest {

    /** 부서 코드 형식: D + 숫자 9자리(총 10자리 고정). 컨트롤러의 코드 중복 확인 파라미터도 같은 규칙을 쓴다. */
    public static final String DEPT_CODE_REGEX = "D[0-9]{9}";

    /** 상위 부서 PK (최상위는 null) */
    @Positive
    private Long parentId;

    @NotBlank
    @Pattern(regexp = DEPT_CODE_REGEX, message = "부서 코드는 D + 숫자 9자리(10자리)로 입력해 주세요.")
    private String deptCode;

    @NotBlank
    @Size(max = 100)
    private String deptNm;

    @Size(max = 500)
    private String deptDesc;

    @NotNull
    @Min(0)
    @Max(99_999)
    private Integer sortOrdr;

    @NotBlank
    @YesNo
    private String useYn;

    @Size(max = 100) private String deptNmEn;
    @NotBlank @Pattern(regexp = "HQ|DIVISION|TEAM|PART|TF") private String deptTypeCode = "TEAM";
    @NotBlank @YesNo private String portalVisibleYn = YesNo.Y;
    @NotBlank @YesNo private String approvalAutoYn = YesNo.N;
    @NotNull private LocalDate validFrom = LocalDate.of(1900, 1, 1);
    @NotNull private LocalDate validTo = LocalDate.of(9999, 12, 31);
    @Positive private Long managerUserId;
    private boolean managerChanged;

    @jakarta.validation.constraints.AssertTrue(message = "부서 유효기간을 확인해 주세요.")
    public boolean isValidPeriod() { return validFrom == null || validTo == null || !validFrom.isAfter(validTo); }

    /**
     * 메소드명 : toModel
     * 하는 일  : 요청 → DB 모델. 문자열은 앞뒤 공백 제거, 빈 설명은 null 로 통일
     * @param deptId 부서 PK (등록은 null, 수정은 URL 경로)
     * @return Department 모델 (감사 컬럼은 Service 에서 설정)
     */
    public Department toModel(Long deptId) {
        Department department = new Department();
        department.setDeptId(deptId);
        department.setParentId(parentId);
        department.setDeptCode(StringUtils.trim(deptCode));
        department.setDeptNm(StringUtils.trim(deptNm));
        department.setDeptDesc(StringUtils.trimToNull(deptDesc));
        department.setSortOrdr(sortOrdr);
        department.setUseYn(useYn);
        department.setDeptNmEn(StringUtils.trimToNull(deptNmEn));
        department.setDeptTypeCode(deptTypeCode);
        department.setPortalVisibleYn(portalVisibleYn);
        department.setApprovalAutoYn(approvalAutoYn);
        department.setValidFrom(validFrom);
        department.setValidTo(validTo);
        return department;
    }
}

/* ============================================================================
 * [코드 리뷰] 부서 등록·수정 공통 요청. 데이터 흐름: JSON → @Valid → toModel → DepartmentMapper.
 * - 과다 할당 방지: PK·경로·깊이·감사 컬럼은 필드로 두지 않아 요청 본문으로 바꿀 수 없다.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 서버 계산 값 : 경로·깊이처럼 다른 값에서 계산되는 값을 클라이언트가 보내게 하면 조작될 수 있다. 서버가 계산해 저장한다.
 * 2) trimToNull : 공백만 입력한 값을 null 로 바꿔 "값 없음"을 하나로 통일한다.
 * ============================================================================
 */
