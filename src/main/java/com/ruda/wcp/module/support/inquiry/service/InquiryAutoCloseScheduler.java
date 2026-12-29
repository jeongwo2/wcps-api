package com.ruda.wcp.module.support.inquiry.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.support.inquiry.service.InquiryAutoCloseScheduler
 * 프로그램 목적: 매일 02:00(서울) 답변 완료 후 7일 지난 문의를 자동 종료한다.
 * 주요 기능: 스케줄 실행 + 실패 로그 / 코딩 순서: cron → Service 위임
 * 변경이력: 2026.12.24 문의 자동 종료 신규
 * ============================================================================
 */
@Slf4j
@Component // 스케줄러 Bean
@RequiredArgsConstructor // final 필드 생성자 주입
public class InquiryAutoCloseScheduler {
    private final InquiryAutoCloseService service;

    /**
     * 메소드명 : closeExpired / 하는 일 : 자동 종료 서비스를 실행하고 실패는 로그로 남긴다(다음 날 재시도).
     * [주의] 다중 인스턴스 배포 시 동시에 실행돼도 조건부 UPDATE 라 결과는 같다. 실행 이력 관리가 필요하면 BatchJobExecutors 등록을 검토한다.
     */
    @Scheduled(cron = "0 0 2 * * *", zone = "Asia/Seoul")
    public void closeExpired() {
        try {
            int count = service.closeExpiredAnswers();
            log.info("[문의] 자동 종료 배치 완료: count={}", count);
        } catch (RuntimeException e) {
            log.warn("[문의] 자동 종료 배치 실패: errorType={}", e.getClass().getSimpleName());
        }
    }
}

/* [코드 리뷰] 스케줄러는 위임만 하고 업무 로직은 Service 에 둔다. 예외 메시지(SQL 등)는 로그에 남기지 않는다.
 * [초보자 핵심 개념] cron "0 0 2 * * *" = 매일 02:00:00. zone 을 지정하지 않으면 서버 시간대를 따른다. */
