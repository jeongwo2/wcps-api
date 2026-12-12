package com.ruda.wcp.module.access.userrole.dto.request;

import java.util.List;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 역할에 등록할 사용자 추가·회수 요청.
 * 사용처: PUT /api/access/roles/{authorGrpId}/users
 */
@Getter
@Setter
public class RoleUserAssignmentRequest {

    @NotNull
    @Size(max = 100)
    private List<@NotNull @Positive Long> addUserIds = List.of();

    @NotNull
    @Size(max = 100)
    private List<@NotNull @Positive Long> removeUserIds = List.of();

    @NotBlank
    @Size(max = 500)
    private String requestReason;

    @AssertTrue(message = "추가 또는 회수할 사용자를 선택해 주세요.")
    public boolean isChangeRequested() {
        return (addUserIds != null && !addUserIds.isEmpty()) || (removeUserIds != null && !removeUserIds.isEmpty());
    }
}
