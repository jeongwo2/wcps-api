package com.ruda.wcp.module.access.role.dto.request;

import com.ruda.wcp.global.validation.UpperSnakeCode;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.access.role.model.AuthorGroup;

import com.ruda.wcp.module.access.role.RolePatterns;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.role.dto.request.RoleSaveRequest
 * 프로그램 목적: 권한그룹 등록·수정 요청 데이터를 받고 검증한다. 길이 상한은 tb_author_grp 컬럼 길이와 같다.
 *  - 업무 설명: PK 는 등록 시 DB 발급, 수정 시 URL 경로로 받는다. 데이터 범위(data_scope_code)는 메뉴 권한 저장에서 바꾼다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 입력 검증(공통 @UpperSnakeCode·@YesNo 재사용)  2) DB 모델 변환(toModel)
 * 코딩 순서 : ① 컬럼 확인 → ② 필드·검증 → ③ toModel
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    공통 검증(@UpperSnakeCode) 적용, Service 의 모델 변환을 toModel() 로 이동
 * ============================================================================
 */
@Getter // getter 자동 생성
@Setter // setter 자동 생성 (JSON → DTO 변환용)
public class RoleSaveRequest {

    @NotBlank // 필수 입력
    @UpperSnakeCode // 공통 검증: 영문 대문자·숫자·밑줄
    @Size(max = 20) // author_grp_code 컬럼 길이
    private String authorGrpCode;

    @NotBlank
    @Size(max = 100)
    private String authorGrpNm;

    @Size(max = 500)
    private String authorDesc;

    @NotBlank
    @YesNo // 공통 검증: Y/N
    private String useYn;

    /**
     * 메소드명 : toModel
     * 하는 일  : 요청 값을 DB 모델로 옮긴다. 감사 컬럼·데이터 범위는 Service 에서 설정한다.
     * @param authorGrpId 권한그룹 PK (등록은 null - DB 발급, 수정은 URL 경로 값)
     * @return 요청 항목이 채워진 AuthorGroup
     */
    // [변경 2026.11.22] 역할 속성 추가. 모두 선택값: 등록 시 비우면 기본값, 수정 시 비우면 기존 값 유지.
    // sys_dflt_yn(시스템 기본 역할)은 서버만 정하므로 요청으로 받지 않는다(과다 할당 방지).
    @Pattern(regexp = RolePatterns.ROLE_TYPE) // 역할 구분 SYS/BIZ
    private String roleTypeCode;

    @Min(1) // 권한 우선순위 하한
    @Max(9999) // 권한 우선순위 상한(DB 체크 제약과 동일)
    private Integer prioOrd;

    @YesNo private String actReadYn;
    @YesNo private String actCreateYn;
    @YesNo private String actUpdateYn;
    @YesNo private String actDeleteYn;
    @YesNo private String actApprYn;
    @YesNo private String actExcelYn;
    @YesNo private String actUnmaskYn;

    public AuthorGroup toModel(Long authorGrpId) {
        AuthorGroup role = new AuthorGroup();
        role.setAuthorGrpId(authorGrpId);
        role.setAuthorGrpCode(authorGrpCode);
        role.setAuthorGrpNm(authorGrpNm);
        role.setAuthorDesc(authorDesc);
        role.setUseYn(useYn);
        role.setRoleTypeCode(roleTypeCode);
        role.setPrioOrd(prioOrd);
        role.setActReadYn(actReadYn);
        role.setActCreateYn(actCreateYn);
        role.setActUpdateYn(actUpdateYn);
        role.setActDeleteYn(actDeleteYn);
        role.setActApprYn(actApprYn);
        role.setActExcelYn(actExcelYn);
        role.setActUnmaskYn(actUnmaskYn);
        return role;
    }
}

/* ============================================================================
 * [코드 리뷰] 등록·수정 공용 DTO. 데이터 흐름: JSON → DTO → @Valid → toModel → RoleMapper.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) DTO 가 변환을 담당하는 이유 : 요청 필드가 바뀌면 같은 파일의 toModel 만 고치면 된다. Service 는 업무 규칙에 집중한다.
 * 2) 공통 검증 어노테이션 재사용 : 정규식을 직접 쓰지 않고 @UpperSnakeCode·@YesNo 를 써서 모든 모듈이 같은 규칙을 지킨다.
 * ============================================================================
 */
