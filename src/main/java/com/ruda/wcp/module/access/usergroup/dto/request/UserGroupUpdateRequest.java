package com.ruda.wcp.module.access.usergroup.dto.request;

import java.time.LocalDateTime;

import com.ruda.wcp.module.access.usergroup.model.UserGroup;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.usergroup.dto.request.UserGroupUpdateRequest
 * 프로그램 목적: 그룹 수정 요청. 항목은 부모 사용, 동시 수정 확인 version(= updated_at)과 변경 사유를 추가한다.
 *  - 업무 설명: PK 는 URL, 그룹 코드(업무 키)는 수정 대상이 아니다. change_reason 은 감사용(이력 테이블 미생성).
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class UserGroupUpdateRequest extends UserGroupBaseRequest {

    /** 동시 수정 확인 값 = 조회 시 받은 updated_at. 불일치 시 409 */
    @NotNull
    private LocalDateTime version;

    @NotBlank
    @Size(max = 500)
    private String changeReason;

    /** 수정용 DB 모델 (부모 protected 를 public 공개). */
    @Override
    public UserGroup toModel(Long userGroupId) {
        return super.toModel(userGroupId);
    }
}
