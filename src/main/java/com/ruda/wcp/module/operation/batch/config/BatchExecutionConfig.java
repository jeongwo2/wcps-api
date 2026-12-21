package com.ruda.wcp.module.operation.batch.config;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.batch.config.BatchExecutionConfig
 * 프로그램 목적: 배치 작업을 요청 스레드와 분리해 실행하는 전용 스레드 풀 Bean
 *  - 업무 설명: 동시에 도는 작업 수를 제한하고(core 2, max 4, 대기 10), 넘치면 요청 스레드에서 실행하지 않고 거절해 실행 행이 고착되지 않게 한다.
 * 변경이력: 2026.12.15  WCPS    최초작성
 * ============================================================================
 */
@Configuration
public class BatchExecutionConfig {

    public static final String EXECUTOR_BEAN = "batchLaunchExecutor";

    @Bean(name = EXECUTOR_BEAN)
    public Executor batchLaunchExecutor() {
        ThreadPoolTaskExecutor ex = new ThreadPoolTaskExecutor();
        ex.setCorePoolSize(2);
        ex.setMaxPoolSize(4);
        ex.setQueueCapacity(10);
        ex.setThreadNamePrefix("batch-run-");
        ex.setRejectedExecutionHandler(new ThreadPoolExecutor.AbortPolicy());
        ex.setWaitForTasksToCompleteOnShutdown(true);
        ex.setAwaitTerminationSeconds(30);
        return ex;
    }
}
