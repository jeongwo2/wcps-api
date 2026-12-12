package com.ruda.wcp.module.system.user.dto.response;

/**
 * 사용자 등록 결과.
 * [보안] temporaryPassword 는 이 응답에서 한 번만 전달한다 (DB 에는 BCrypt 해시만 저장, 로그 출력 금지).
 *
 * @param userId            생성된 사용자 PK
 * @param loginId           로그인 ID
 * @param temporaryPassword 임시 비밀번호 (사용자에게 안전한 경로로 전달 후 최초 로그인 시 변경)
 */
public record UserCreateResponse(Long userId, String loginId, String temporaryPassword) {

    /** record 기본 toString 은 모든 필드를 출력하므로 임시 비밀번호를 가린다 (로그 노출 방지). */
    @Override
    public String toString() {
        return "UserCreateResponse[userId=" + userId + ", loginId=" + loginId + ", temporaryPassword=****]";
    }
}
