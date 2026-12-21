package com.ruda.wcp.module.operation.batch.service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.scheduling.support.CronTrigger;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.module.operation.batch.mapper.BatchAdminMapper;

import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.batch.service.BatchScheduleRegistrar
 * 프로그램 목적: tb_batch_job 의 cron 으로 정기 실행을 동적으로 등록·재등록한다(재기동 없이 스케줄 변경 반영).
 *  - 업무 설명: batch.scheduler.enabled=true 인 서버에서만 켜진다(기본 꺼짐). 이미 @Scheduled 로 도는 작업(계정 요청 정리·사용자 그룹 동기화 등)을
 *    켜면 같은 시각에 두 번 실행되므로 [주의] 켜기 전에 해당 @Scheduled 를 정리해야 한다 [확인 필요].
 * 변경이력: 2026.12.15  WCPS    최초작성
 * ============================================================================
 */
@Slf4j
@Component // 정기 실행 등록 Bean(속성으로 켜짐)
@ConditionalOnProperty(name = "batch.scheduler.enabled", havingValue = "true")
public class BatchScheduleRegistrar {

    private final BatchAdminMapper mapper;
    private final BatchLaunchService launchService;
    private final ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
    private final Map<Long, ScheduledFuture<?>> futures = new ConcurrentHashMap<>();

    public BatchScheduleRegistrar(BatchAdminMapper mapper, BatchLaunchService launchService) {
        this.mapper = mapper;
        this.launchService = launchService;
        scheduler.setPoolSize(1); // 트리거만 담당하고 실제 실행은 batchLaunchExecutor 가 한다
        scheduler.setThreadNamePrefix("batch-cron-");
        scheduler.initialize();
    }

    @EventListener(ApplicationReadyEvent.class)
    public void registerAll() {
        mapper.selectActiveSchedules().forEach(this::register);
        log.info("[배치] 정기 실행 등록: {}건", futures.size());
    }

    /** 저장이 커밋된 뒤에만 재등록한다(롤백된 값이 등록되지 않게). 실행 중인 작업은 끊지 않는다. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onChanged(BatchJobChangedEvent event) {
        ScheduledFuture<?> old = futures.remove(event.jobId());
        if (old != null) {
            old.cancel(false);
        }
        mapper.selectActiveSchedules().stream().filter(m -> event.jobId().equals(m.getLong("jobId"))).forEach(this::register);
    }

    private void register(CamelHashMap m) {
        Long jobId = m.getLong("jobId");
        String cron = BatchCronSupport.normalize(m.getString("cronExpr"));
        try {
            futures.put(jobId, scheduler.schedule(() -> launchService.runScheduled(jobId), new CronTrigger(cron, DateTimeUtils.ZONE_SEOUL)));
        } catch (IllegalArgumentException e) {
            log.warn("[배치] cron 등록 실패: jobId={}", jobId); // 값은 로그에 남기지 않는다
        }
    }

    @PreDestroy
    public void shutdown() {
        scheduler.shutdown();
    }
}
