package com.ruda.wcp.module.access.usergroup.service;

import java.time.LocalDate;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.ruda.wcp.global.util.DateTimeUtils;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 매일 00:30(Asia/Seoul) 사용 중인 인사연동 그룹을 동기화한다. 인사발령 적용 배치(00:10) 이후에 돌아 발령 결과가 반영된다.
 * 그룹마다 별도 트랜잭션이라 한 그룹 실패가 다른 그룹을 막지 않고, 같은 날 재실행해도 결과가 같다(멱등).
 * [주의] 서버를 여러 대로 늘리면 중복 실행되므로 분산 잠금이 필요하다 [확인 필요].
 */
@Slf4j
@Component // 스케줄러 Bean
@RequiredArgsConstructor // final 필드 생성자 주입
public class UserGroupSyncScheduler {

    private static final String SYSTEM_ACTOR = "SYSTEM";
    private static final String BATCH_REASON = "일배치";

    private final UserGroupSyncService syncService;

    @Scheduled(cron = "0 30 0 * * *", zone = "Asia/Seoul")
    public void syncAll() {
        LocalDate baseDate = DateTimeUtils.today();
        int ok = 0;
        int fail = 0;
        for (Long groupId : syncService.findOrgGroupIds()) {
            try {
                syncService.syncOne(groupId, baseDate, SYSTEM_ACTOR, BATCH_REASON);
                ok++;
            } catch (RuntimeException e) {
                fail++;
                log.warn("[사용자그룹] 일배치 동기화 실패: groupId={}, errorType={}", groupId, e.getClass().getSimpleName());
            }
        }
        log.info("[사용자그룹] 일배치 동기화 종료: success={}, failed={}", ok, fail);
    }
}
