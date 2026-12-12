package com.ruda.wcp.module.access.usergroup.dto.request;

import com.ruda.wcp.global.validation.UpperSnakeCode;
import com.ruda.wcp.module.access.usergroup.model.UserGroup;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.usergroup.dto.request.UserGroupCreateRequest
 * 프로그램 목적: 그룹 등록 요청. 공통 항목은 부모, 여기에는 등록 시에만 받는 그룹 코드를 둔다.
 *  - 업무 설명: PK 는 DB 발급(받지 않음). 사용여부는 등록 시 'Y' 고정(Service).
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class UserGroupCreateRequest extends UserGroupBaseRequest {

    /** 그룹 코드: 영문 대문자·숫자·밑줄, 1~30자 */
    @NotBlank
    @UpperSnakeCode
    @Size(max = 30)
    private String groupCode;

    /** 등록용 DB 모델 생성 (PK null → DB 발급). */
    public UserGroup toModel() {
        UserGroup group = toModel(null);
        group.setGroupCode(groupCode);
        return group;
    }
}
