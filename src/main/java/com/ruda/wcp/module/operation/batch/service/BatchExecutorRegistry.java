package com.ruda.wcp.module.operation.batch.service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.ruda.wcp.module.operation.batch.executor.BatchJobExecutor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.batch.service.BatchExecutorRegistry
 * 프로그램 목적: 서버에 배포된 실행 프로그램(BatchJobExecutor Bean)을 작업명으로 찾는 조회 창구
 *  - 업무 설명: "등록 가능한 작업"과 "실행 가능 여부"의 유일한 판단 근거다(DB 에 행이 있어도 여기 없으면 실행 불가).
 * 변경이력: 2026.12.15  WCPS    최초작성
 * ============================================================================
 */
@Component // 실행 프로그램 조회 Bean
public class BatchExecutorRegistry {

    private final Map<String, BatchJobExecutor> byName;

    public BatchExecutorRegistry(List<BatchJobExecutor> executors) {
        this.byName = executors.stream().collect(Collectors.toUnmodifiableMap(BatchJobExecutor::jobName, Function.identity()));
    }

    public Optional<BatchJobExecutor> find(String jobName) {
        return Optional.ofNullable(byName.get(jobName));
    }

    public boolean isRegistered(String jobName) {
        return byName.containsKey(jobName);
    }

    public List<String> names() {
        return byName.keySet().stream().sorted().toList();
    }
}
