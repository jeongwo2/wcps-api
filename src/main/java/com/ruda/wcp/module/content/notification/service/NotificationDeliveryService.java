package com.ruda.wcp.module.content.notification.service;

import java.time.LocalDate;
import java.util.List;
import java.util.TreeSet;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.module.content.notification.NotificationErrorCode;
import com.ruda.wcp.module.content.notification.dto.request.NotificationHistorySearchRequest;
import com.ruda.wcp.module.content.notification.dto.response.NotificationHistoryResponse;
import com.ruda.wcp.module.content.notification.mapper.NotificationMapper;
import com.ruda.wcp.global.security.AdministratorChecker;
import com.ruda.wcp.global.audit.HistoryRecorder;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NotificationDeliveryService {
    private final AdministratorChecker administratorChecker;
    private final NotificationMapper mapper;
    private final HistoryRecorder historyRecorder;

    public PageResponse<NotificationHistoryResponse> search(NotificationHistorySearchRequest query) {
        administratorChecker.requireAdministrator();
        applyPeriod(query);
        return PageResponse.ofLoaded(mapper.countHistoryList(query), query, () -> mapper.selectHistoryList(query)
                .stream().map(NotificationDeliveryService::masked).toList());
    }

    public List<CamelHashMap> summary(NotificationHistorySearchRequest query) {
        administratorChecker.requireAdministrator();
        applyPeriod(query);
        return mapper.summarizeDeliveries(query);
    }

    public NotificationHistoryResponse detail(long id) {
        administratorChecker.requireAdministrator();
        CamelHashMap row = mapper.selectDelivery(id);
        if (row == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND);
        }
        return masked(row);
    }

    /** 실패 행만 대기로 전환하고, 같은 트랜잭션에서 요청 사유를 기록한다. */
    @Transactional
    public RetryResult retry(List<Long> ids, String reason) {
        String actor = administratorChecker.requireAdministrator();
        reason = reason.strip();
        var orderedIds = new TreeSet<>(ids);
        if (reason.length() < 5 || orderedIds.size() != ids.size()) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        for (Long id : orderedIds) {
            if (mapper.requestRetry(id, actor) != 1) {
                throw new BusinessException(NotificationErrorCode.HISTORY_NOT_RETRYABLE);
            }
            historyRecorder.recordMasterChange("NOTIF_DELIVERY", id.toString(), null, id, "RETRY",
                    "FAIL", "PENDING", reason);
        }
        return new RetryResult(ids.size(), "PENDING");
    }

    private static NotificationHistoryResponse masked(CamelHashMap row) {
        // 발송 공급자의 오류 원문에는 수신 주소 또는 발송 자격 증명이 들어갈 수 있다.
        row.remove("errDesc");
        return NotificationHistoryResponse.from(row);
    }

    private static void applyPeriod(NotificationHistorySearchRequest query) {
        LocalDate today = DateTimeUtils.today();
        if (query.getTo() == null) {
            query.setTo(today);
        }
        if (query.getFrom() == null) {
            query.setFrom(query.getTo().minusDays(6));
        }
        if (!DateTimeUtils.isValidPeriod(query.getFrom(), query.getTo(), 93)) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
    }

    public record RetryResult(int acceptedCount, String status) {}
}
