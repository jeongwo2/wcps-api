package com.ruda.wcp.module.operation.log.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.IntStream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.util.MaskingUtils;
import com.ruda.wcp.global.util.StringUtils;
import com.ruda.wcp.module.operation.log.dto.response.ErrorLogResponse;
import com.ruda.wcp.module.operation.log.dto.response.OpsStatusResponse;
import com.ruda.wcp.module.operation.log.dto.response.OpsStatusResponse.*;
import com.ruda.wcp.module.operation.log.mapper.OpsStatusMapper;
import com.ruda.wcp.global.security.AdministratorChecker;
import lombok.RequiredArgsConstructor;

/** 운영 관제: 관리자 인가 → 서울 업무일 범위 집계. 원본 스택·요청 본문은 응답하지 않는다. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OpsStatusService {
    private final AdministratorChecker administratorChecker;
    private final OpsStatusMapper mapper;

    /** 시스템 모니터링 상단 운영 현황: 같은 날짜 경계로 집계하며 미측정 시스템은 UNKNOWN으로 구분한다. */
    public OpsStatusResponse snapshot() {
        administratorChecker.requireAdministrator();
        LocalDateTime now = DateTimeUtils.now();
        LocalDateTime from = now.toLocalDate().atStartOfDay();
        LocalDateTime to = from.plusDays(1);
        var row = mapper.summary(from, to);
        var hours = mapper.hours(from, to);
        var hourly = IntStream.rangeClosed(0, now.getHour()).mapToObj(hour -> new Hour(hour,
                hours.stream().filter(r -> r.getInt("hourOfDay", -1) == hour).mapToLong(r -> r.getLong("visitors", 0L)).sum(),
                hours.stream().filter(r -> r.getInt("hourOfDay", -1) == hour).mapToLong(r -> r.getLong("errors", 0L)).sum())).toList();
        return new OpsStatusResponse(now, List.of(
                new ServiceState("WCPS API·DB", "NORMAL", "현재 관제 API와 DB 조회 응답 확인 · 전체 서비스 가동률은 미측정"),
                new ServiceState("인사·조직 연계(HR)", "UNKNOWN", "관측원 미연결"),
                new ServiceState("전자결재 연계(GW)", "UNKNOWN", "관측원 미연결"),
                new ServiceState("SSO 통합인증", "UNKNOWN", "관측원 미연결")),
                new Kpi(null, row.getLong("loginCount", 0L), row.getLong("loginSuccess", 0L), row.getLong("errors", 0L),
                        row.getLong("openErrors", 0L), row.getLong("notificationFailures", 0L)), hourly,
                mapper.recent().stream().map(ErrorLogResponse::from).toList(),
                mapper.channels(from, to).stream().map(r -> new Channel(r.getString("channel"), r.getLong("total", 0L),
                        r.getLong("success", 0L), r.getLong("failed", 0L), r.getLong("pending", 0L))).toList(),
                mapper.batches(from, to).stream().map(r -> new Batch(r.getString("jobName"), r.getString("status"),
                        r.getLocalDateTime("lastRunAt"))).toList());
    }

    /** OAM_ERR_DETAIL_POP: 승인된 애플리케이션 스택 프레임만 최대 8줄 제공한다. */
    public Detail detail(long id) {
        administratorChecker.requireAdministrator();
        var row = mapper.detail(id);
        if (row == null) throw new BusinessException(CommonErrorCode.NOT_FOUND);
        String frames = row.getString("logCntnt", "").lines()
                .filter(line -> line.matches("\\s*at com\\.ruda\\.wcp\\.[A-Za-z0-9_.$]+\\([A-Za-z0-9_$]+\\.java:[0-9]{1,6}\\)"))
                .limit(8).map(String::trim).reduce((a, b) -> a + "\n" + b).orElse("공개 가능한 스택 요약이 없습니다. Trace ID로 서버 로그를 확인하세요.");
        return new Detail(row.getLong("sysLogId"), safe(row.getString("traceId")), row.getLocalDateTime("createdAt"),
                safe(row.getString("sysNm", "시스템 미지정")), safe(row.getString("httpMethod")),
                safe(row.getString("reqUrl", "").split("\\?", 2)[0]), MaskingUtils.maskIp(row.getString("connectIp")),
                MaskingUtils.maskName(row.getString("createdBy")), row.getInteger("httpStatus"), safe(row.getString("errorCode")),
                "오류 코드와 HTTP 상태를 기준으로 확인하세요. 원본 예외 메시지는 개인정보 보호를 위해 제공하지 않습니다.", frames,
                row.getString("processStatusCode", "OPEN"), row.getString("processMemo", ""), row.getLong("actionVersion", 0L),
                false, "오류와 재처리 가능한 연계 실행 대상의 연결 정보가 없습니다.");
    }

    /** 버전 조건부 수정과 조치 이력을 같은 트랜잭션으로 저장한다. 성공 로그는 중복 출력하지 않는다. */
    @Transactional
    public Detail save(long id, Action action) {
        String actor = administratorChecker.requireAdministrator();
        if (("CLOSED".equals(action.status()) || "IGNORED".equals(action.status())) && action.memo().isBlank()) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        if (mapper.detail(id) == null) throw new BusinessException(CommonErrorCode.NOT_FOUND);
        if (mapper.save(id, action, actor) != 1) throw new BusinessException(CommonErrorCode.CONFLICT);
        mapper.audit(id, action, actor);
        return detail(id);
    }

    private static String safe(String value) { return StringUtils.sanitizeForLog(value == null ? "" : value); }
}
