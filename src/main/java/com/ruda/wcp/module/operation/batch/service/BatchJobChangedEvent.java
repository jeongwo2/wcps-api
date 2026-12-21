package com.ruda.wcp.module.operation.batch.service;

/** 작업 등록·수정 커밋 후 스케줄 재등록을 알리는 이벤트(BatchScheduleRegistrar 가 받는다). */
public record BatchJobChangedEvent(Long jobId) {
}
