package com.ruda.wcp.module.access.userrole.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 매일 00:10(Asia/Seoul) 종료일이 지난 개인 예외 권한의 만료 감사(EXPIRE 이력)를 한 번만 기록한다.
 * 실효 권한은 기준일 비교로 계산되므로 이 배치는 권한을 회수하지 않고 기록만 하며, expire_logged_yn 으로 재실행해도 결과가 같다(멱등).
 * [주의] 서버를 여러 대로 늘리면 중복 실행될 수 있어 분산 잠금이 필요하다 [확인 필요]. D-7/D-3 알림은 알림 모듈이 없어 미구현.
 */
@Slf4j
@Component // 스케줄러 Bean
@RequiredArgsConstructor // final 필드 생성자 주입
public class UserAuthorityExpireScheduler {

    private final UserAuthorityAdminService service;

    @Scheduled(cron = "0 10 0 * * *", zone = "Asia/Seoul")
    public void logExpired() {
        try {
            int count = service.logExpiredAuthorities();
            log.info("[개인예외권한] 만료 감사 기록 종료: count={}", count);
        } catch (RuntimeException e) {
            log.warn("[개인예외권한] 만료 감사 기록 실패: errorType={}", e.getClass().getSimpleName());
        }
    }
}
