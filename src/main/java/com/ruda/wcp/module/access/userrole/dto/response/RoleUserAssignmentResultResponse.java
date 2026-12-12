package com.ruda.wcp.module.access.userrole.dto.response;

/**
 * 역할 사용자 일괄 변경 결과.
 */
public record RoleUserAssignmentResultResponse(Long authorGrpId, int grantedCount, int revokedCount) {
}
