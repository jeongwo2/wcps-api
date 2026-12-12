package com.ruda.wcp.module.access.userrole.dto.response;

import java.time.LocalDateTime;

/**
 * 권한 일괄 저장 결과. 부여·기간변경·회수 건수와, 저장 후 사용자 권한의 최신 버전(= 남은 매핑의 max updated_at)을 돌려준다.
 *  - version 은 화면이 저장 직후 상태를 다시 받아 동기화하는 데 쓴다(남은 권한이 없으면 null).
 */
public record UserAuthoritySaveResultResponse(
        Long userId,
        int grantedCount,
        int updatedCount,
        int revokedCount,
        LocalDateTime version) {
}
