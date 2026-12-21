package com.ruda.wcp.module.operation.batch.executor;

import java.util.Map;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.batch.executor.BatchJobExecutor
 * 프로그램 목적: 배치스케줄 관리 화면이 실행할 수 있는 작업 1개의 실행 규약(Spring Batch 없이 쓰는 최소 인터페이스)
 *  - 업무 설명: jobName() 이 tb_batch_job.job_name 과 같아야 화면에서 실행·재실행할 수 있다(등록 가능 작업 목록의 원천).
 * 변경이력: 2026.12.15  WCPS    최초작성
 * ============================================================================
 */
public interface BatchJobExecutor {

    /** tb_batch_job.job_name 과 같은 업무 키 */
    String jobName();

    /**
     * 작업을 1회 실행한다. 실패는 RuntimeException 으로 알린다(원문 메시지는 이력에 저장하지 않는다).
     * @param params 검증을 통과한 실행 파라미터(허용 키만)
     * @param operator 실행자 로그인 ID(정기 실행은 system)
     * @return 결과 요약(건수는 모르면 null)
     */
    BatchExecutionResult execute(Map<String, String> params, String operator);

    /** 실행 결과 요약. message 는 500자 이내 업무 문장만 담는다(예외 원문·개인정보 금지). */
    record BatchExecutionResult(String message, Integer readCnt, Integer writeCnt, Integer skipCnt) {
        public static BatchExecutionResult of(String message) {
            return new BatchExecutionResult(message, null, null, null);
        }
    }
}
