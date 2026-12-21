package com.ruda.wcp.module.operation.batch.executor;

import java.util.Map;

import org.springframework.stereotype.Component;

import com.ruda.wcp.module.access.userrole.service.UserAuthorityAdminService;
import com.ruda.wcp.module.auth.service.AccountRequestService;
import com.ruda.wcp.module.operation.batch.service.HolidaySyncService;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.batch.executor.BatchJobExecutors
 * 프로그램 목적: 이미 구현된 업무 로직 3개를 배치스케줄 관리 실행 규약(BatchJobExecutor)에 연결하는 어댑터 모음
 *  - 업무 설명: 새 로직을 만들지 않고 기존 Service 메서드를 그대로 호출한다. 나머지 시드 작업(DAILY_STATS 등)은 실행 로직이 없어 등록 불가(BAT_010)다.
 * 변경이력: 2026.12.15  WCPS    최초작성
 * ============================================================================
 */
public final class BatchJobExecutors {

    private BatchJobExecutors() {
    }

    /** 종결 계정 요청 보존기간 정리 */
    @Component
    @RequiredArgsConstructor
    public static class AccountRequestPurge implements BatchJobExecutor {
        private final AccountRequestService service;

        @Override
        public String jobName() {
            return "ACCOUNT_REQUEST_PURGE";
        }

        @Override
        public BatchExecutionResult execute(Map<String, String> params, String operator) {
            service.purgeExpiredRequests();
            return BatchExecutionResult.of("완료된 계정 요청 보존기간 정리 완료");
        }
    }

    /** 공휴일 동기화(외부 API 호출 포함) */
    @Component
    @RequiredArgsConstructor
    public static class HolidaySync implements BatchJobExecutor {
        private final HolidaySyncService service;

        @Override
        public String jobName() {
            return "JOB_CMN_HOLIDAY_SYNC";
        }

        @Override
        public BatchExecutionResult execute(Map<String, String> params, String operator) {
            return BatchExecutionResult.of(service.synchronize(operator));
        }
    }

    /** 개인 예외 권한 만료 감사 기록(멱등) */
    @Component
    @RequiredArgsConstructor
    public static class UserAuthorityExpire implements BatchJobExecutor {
        private final UserAuthorityAdminService service;

        @Override
        public String jobName() {
            return "USER_AUTHOR_EXPIRE";
        }

        @Override
        public BatchExecutionResult execute(Map<String, String> params, String operator) {
            int count = service.logExpiredAuthorities();
            return new BatchExecutionResult("만료 감사 기록 " + count + "건", count, count, 0);
        }
    }
}
