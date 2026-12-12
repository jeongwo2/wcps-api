package com.ruda.wcp.module.operation.integration.service;

import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** 접수 트랜잭션이 커밋된 후에만 실행기를 깨운다. 알림 실패 시 요청은 DB에 남는다. */
@Component @RequiredArgsConstructor @Slf4j
public class InterfaceDispatch {
    private final List<InterfaceExecutionPort> ports;
    public record Queued(String requestId, List<String> systems) {}
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void dispatch(Queued event) {
        for (var port : ports) {
            if (!event.systems().contains(port.systemCode())) continue;
            try { port.signal(event.requestId()); }
            catch (RuntimeException ex) {
                // 요청은 영속 보관된다. 외부 오류 본문·개인정보를 중복 출력하지 않는다.
                log.warn("연계 실행기 알림 실패, 대기 요청 유지 - system={}, requestId={}", port.systemCode(), event.requestId());
            }
        }
    }
}
