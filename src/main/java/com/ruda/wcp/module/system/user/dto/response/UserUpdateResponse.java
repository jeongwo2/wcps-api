package com.ruda.wcp.module.system.user.dto.response;

import java.time.LocalDateTime;

/**
 * 사용자 수정 결과.
 *
 * @param userId  사용자 PK
 * @param version 수정 후 새 버전값 (다음 수정 요청에 사용)
 */
public record UserUpdateResponse(Long userId, LocalDateTime version) {
}
