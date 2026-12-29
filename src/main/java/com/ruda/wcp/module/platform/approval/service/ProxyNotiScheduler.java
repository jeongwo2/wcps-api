package com.ruda.wcp.module.platform.approval.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.platform.approval.service.ProxyNotiScheduler
 * 프로그램 목적: 매일 09:00(KST) 대결 시작·종료 알림과 자동 해제를 실행한다 (JOB_APR_PROXY_NOTI)
 * 변경이력
 * 2026.12.29  WCPS    최초작성
 * ============================================================================
 */
@Slf4j
@Component // 스케줄러 Bean
@RequiredArgsConstructor
public class ProxyNotiScheduler {
    private final ProxyNotiService service;

    @Scheduled(cron = "0 0 9 * * *", zone = "Asia/Seoul") // 화면 안내 문구의 "시작일 09:00 알림"
    public void run() {
        int failed = 0;
        var targets = service.targets();
        for (Long id : targets) {
            try {
                service.process(id);
            } catch (RuntimeException e) { // 한 건의 실패가 나머지 알림을 막지 않게 한다
                failed++;
                log.warn("[대결 알림] 처리 실패: proxyId={}, errorType={}", id, e.getClass().getSimpleName());
            }
        }
        log.info("[대결 알림] 완료: target={}, failed={}", targets.size(), failed);
    }
}

/* ============================================================================
 * [코드 리뷰] 실행 순서만 담당하고 업무 판단은 ProxyNotiService 가 한다.
 * [초보자 핵심 개념] 1) cron 은 초 분 시 일 월 요일 순서다. 2) 다른 Bean 을 호출해야 @Transactional 이 적용된다.
 * ============================================================================
 */
