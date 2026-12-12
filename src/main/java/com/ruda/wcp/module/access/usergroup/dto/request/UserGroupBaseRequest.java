package com.ruda.wcp.module.access.usergroup.dto.request;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import com.ruda.wcp.global.validation.UpperSnakeCode;
import com.ruda.wcp.module.access.usergroup.model.UserGroup;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.usergroup.dto.request.UserGroupBaseRequest
 * 프로그램 목적: 그룹 등록·수정 공통 항목과 검증 규칙을 한곳에 둔다. 길이 상한은 tb_user_group 컬럼과 동일.
 *  - 업무 설명: 그룹 코드(group_code)는 업무 키라 등록 시에만 받는다(여기서 다루지 않음).
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public abstract class UserGroupBaseRequest {

    @NotBlank
    @Size(max = 100)
    private String groupNm;

    @NotBlank
    @UpperSnakeCode
    @Size(max = 20)
    private String groupTypeCode;

    /** 상위 그룹 ID (최상위는 null) */
    @Positive
    private Long parentGroupId;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate validFrom;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate validTo;

    @Size(max = 500)
    private String groupDesc;

    /**
     * 메소드명 : toModel
     * 하는 일  : 공통 항목을 DB 모델로 옮긴다(감사 컬럼·사용여부는 Service 에서 설정).
     * @param userGroupId 그룹 PK (등록은 null)
     */
    protected UserGroup toModel(Long userGroupId) {
        UserGroup group = new UserGroup();
        group.setUserGroupId(userGroupId);
        group.setGroupNm(groupNm);
        group.setGroupTypeCode(groupTypeCode);
        group.setParentGroupId(parentGroupId);
        group.setValidFrom(validFrom);
        group.setValidTo(validTo);
        group.setGroupDesc(groupDesc);
        return group;
    }
}
