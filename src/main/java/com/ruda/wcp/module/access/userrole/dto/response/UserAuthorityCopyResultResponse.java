package com.ruda.wcp.module.access.userrole.dto.response;

/**
 * 부서원 권한 복사 결과. 대상 사용자 × 선택 권한 조합 기준으로 집계한다.
 *
 * @param successCount   실제 복사된 건수
 * @param duplicateCount 이미 보유해 건너뛴 건수
 * @param failedCount    대상 사용자/권한이 유효하지 않아 복사하지 못한 건수
 */
public record UserAuthorityCopyResultResponse(int successCount, int duplicateCount, int failedCount) {
}
