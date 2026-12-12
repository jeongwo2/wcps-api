package com.ruda.wcp.module.system.user.dto.response;

import java.util.List;

/**
 * 계정 잠금 일괄 해제 결과 (계정별 성공·제외·실패).
 *
 * @param successCount 해제 성공 건수
 * @param skippedCount 제외 건수 (잠겨 있지 않은 계정)
 * @param failedCount  실패 건수 (존재하지 않는 계정)
 * @param results      계정별 결과
 */
public record UserUnlockResponse(int successCount, int skippedCount, int failedCount, List<Item> results) {

    public UserUnlockResponse {
        results = List.copyOf(results);
    }

    /** 계정별 결과 목록으로 건수를 계산해 응답을 만든다. */
    public static UserUnlockResponse of(List<Item> results) {
        return new UserUnlockResponse(
                count(results, ResultType.SUCCESS),
                count(results, ResultType.SKIPPED),
                count(results, ResultType.FAILED),
                results);
    }

    private static int count(List<Item> results, ResultType type) {
        return (int) results.stream().filter(item -> item.result() == type).count();
    }

    /** 처리 결과 구분. */
    public enum ResultType {
        SUCCESS, SKIPPED, FAILED
    }

    /** 결과 사유 (화면 표시 문구는 프런트에서 코드로 매핑). */
    public enum Reason {
        /** 잠금 해제됨 */
        UNLOCKED,
        /** 잠겨 있지 않음 (처리 중 다른 관리자가 먼저 해제한 경우 포함) */
        NOT_LOCKED,
        /** 사용자가 존재하지 않음 */
        USER_NOT_FOUND
    }

    /**
     * 계정 1건 결과.
     *
     * @param userId 사용자 PK
     * @param result 성공·제외·실패
     * @param reason 사유 코드
     */
    public record Item(Long userId, ResultType result, Reason reason) {
    }
}
