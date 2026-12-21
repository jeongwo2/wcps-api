package com.ruda.wcp.module.content.participation.controller;

import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.module.content.participation.dto.EventDtos;
import com.ruda.wcp.module.content.participation.service.EventPortalService;
import com.ruda.wcp.global.util.DateTimeUtils;
import lombok.RequiredArgsConstructor;

/** 기존 포털 목록 호출 경로의 응답 형식 유지. 데이터는 신규 행사 서비스에서 조회한다. */
@RestController
@RequestMapping("/api/participate/events")
@RequiredArgsConstructor
public class LegacyEventParticipationController {
    private final EventPortalService service;

    @GetMapping
    public CommonResponse<LegacyList> list(@RequestParam(defaultValue = "OPEN") String tab,
            @RequestParam(required = false) String type, @RequestParam(required = false) String month,
            @RequestParam(required = false) String keyword, @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        EventDtos.PageData data = service.list(tab, type, month, keyword, page, size, "APPLY_TO_ASC");
        EventDtos.Summary summary = service.summary(type, month, keyword);
        List<LegacyItem> items = data.list().stream().map(this::item).toList();
        return CommonResponse.ok(new LegacyList(items, data.total(), data.page(), data.size(),
                data.totalPages(), new LegacySummary(summary.openCnt(), summary.mineCnt(), summary.closedCnt())));
    }

    private LegacyItem item(EventDtos.EventRow row) {
        ZonedDateTime start = local(row.startsAt());
        ZonedDateTime end = local(row.endsAt());
        ZonedDateTime deadline = local(row.applyTo());
        ZonedDateTime applyFrom = local(row.applyFrom());
        boolean closed = List.of("CLOSED", "ENDED", "CANCELED").contains(row.eventState());
        String state = closed ? "CLOSED" : row.eventState();
        return new LegacyItem(row.eventId(), row.eventTypeCode(), row.title(), row.place(),
                start.toLocalDate().toString(), start.format(DateTimeFormatter.ofPattern("HH:mm")),
                end.toLocalDate().toString(), deadline.toLocalDate().toString(),
                deadline.format(DateTimeFormatter.ofPattern("HH:mm")),
                row.maxCnt() == null ? 0 : row.maxCnt(), row.appliedCnt(),
                row.remainCnt() == null ? 0 : row.remainCnt(), row.waitingCnt(), "", 0,
                closed, state, row.myStatus(), applyFrom.toLocalDate().toString(),
                applyFrom.format(DateTimeFormatter.ofPattern("HH:mm")), "", null,
                "CANCELED".equals(row.eventState()),
                new LegacyMine(row.myStatus(), row.waitlistNo() == null ? 0 : row.waitlistNo(), null, "", ""));
    }

    private static ZonedDateTime local(String iso) { return Instant.parse(iso).atZone(DateTimeUtils.ZONE_SEOUL); }

    public record LegacyList(List<LegacyItem> content, long totalCount, int page, int size,
            int totalPages, LegacySummary summary) { }
    public record LegacySummary(long openCount, long mineCount, long closedCount) { }
    public record LegacyItem(Long id, String type, String title, String place, String startDate,
            String startTime, String endDate, String deadline, String deadlineTime, int capacity,
            int applied, int remaining, int waiting, String organizer, int cost, boolean closed,
            String state, String myStatus, String applyFrom, String applyFromTime,
            String description, String attachment, boolean canceled, LegacyMine my) { }
    public record LegacyMine(String status, int waitNo, String shuttle, String memo, String appliedAt) { }
}
