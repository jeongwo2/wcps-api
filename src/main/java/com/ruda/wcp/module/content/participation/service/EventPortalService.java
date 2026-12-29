package com.ruda.wcp.module.content.participation.service;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.JsonUtils;
import com.ruda.wcp.module.content.participation.EventErrorCode;
import com.ruda.wcp.module.content.participation.dto.EventDtos;
import com.ruda.wcp.module.content.participation.mapper.EventPortalMapper;
import com.ruda.wcp.global.security.CurrentUserProvider;
import com.ruda.wcp.global.security.UserIdResolver;
import com.ruda.wcp.global.util.DateTimeUtils;
import lombok.RequiredArgsConstructor;

/** 행사 목록·신청·취소. 행사 행을 먼저 잠가 정원과 대기 순서를 직렬화한다. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EventPortalService {
    private static final Clock CLOCK = Clock.systemUTC();
    private static final Set<String> TABS = Set.of("OPEN", "MINE", "ENDED");
    private final EventPortalMapper mapper;
    private final UserIdResolver userIdResolver;
    private final CurrentUserProvider currentUserProvider;

    public EventDtos.PageData list(String tab, String type, String month, String keyword, int page, int size, String sort) {
        if (!TABS.contains(tab) || page < 1 || size < 1 || size > 100
                || (keyword != null && keyword.length() > 50)
                || (month != null && !month.matches("\\d{4}-(0[1-9]|1[0-2])"))
                || !Set.of("APPLY_TO_ASC", "STARTS_AT_DESC").contains(sort)) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        Long userId = userIdResolver.requireUserId();
        LocalDateTime now = now();
        List<Long> depts = departments(userId);
        List<EventDtos.EventRow> all = mapper.selectEvents(userId, keyword, type, month).stream()
                .map(r -> row(r, depts, now)).filter(r -> tab.equals(tabFor(r, now)) || ("MINE".equals(tab) && mine(r)))
                .sorted("STARTS_AT_DESC".equals(sort) || "ENDED".equals(tab)
                        ? Comparator.comparing(EventDtos.EventRow::startsAt).reversed()
                        : Comparator.comparing(EventDtos.EventRow::applyTo))
                .toList();
        int from = (int) Math.min((long) (page - 1) * size, all.size());
        return new EventDtos.PageData(all.subList(from, Math.min(from + size, all.size())), all.size(), page, size,
                Math.max(1, (all.size() + size - 1) / size));
    }

    public EventDtos.Summary summary(String type, String month, String keyword) {
        if ((keyword != null && keyword.length() > 50)
                || (month != null && !month.matches("\\d{4}-(0[1-9]|1[0-2])")))
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        Long userId = userIdResolver.requireUserId();
        LocalDateTime now = now();
        List<Long> depts = departments(userId);
        List<EventDtos.EventRow> rows = mapper.selectEvents(userId, keyword, type, month).stream()
                .map(r -> row(r, depts, now)).toList();
        long open = rows.stream().filter(r -> "OPEN".equals(tabFor(r, now))).count();
        long closed = rows.stream().filter(r -> "ENDED".equals(tabFor(r, now))).count();
        long mine = rows.stream().filter(EventPortalService::mine).count();
        long applied = rows.stream().filter(r -> "APPLIED".equals(r.myStatus())).count();
        long waiting = rows.stream().filter(r -> "WAITING".equals(r.myStatus())).count();
        EventDtos.EventRow next = rows.stream().filter(r -> "APPLIED".equals(r.myStatus())
                && r.startsAt().compareTo(iso(now)) > 0).min(Comparator.comparing(EventDtos.EventRow::startsAt)).orElse(null);
        return new EventDtos.Summary(open, mine, closed, applied, waiting, next);
    }

    public EventDtos.Detail detail(Long eventId) {
        Long userId = userIdResolver.requireUserId();
        CamelHashMap r = mapper.selectEvent(eventId, userId);
        if (r == null) throw new BusinessException(EventErrorCode.NOT_FOUND);
        LocalDateTime now = now();
        EventDtos.EventRow event = row(r, departments(userId), now);
        CamelHashMap application = mapper.selectMyApplication(eventId, userId);
        EventDtos.MyApplication mine = application == null || "CANCELED".equals(application.getString("statusCode"))
                ? null : new EventDtos.MyApplication(application.getLong("applicationId"), application.getString("statusCode"),
                        event.waitlistNo(), JsonUtils.toMap(application.getString("optionJson")), application.getString("memo"),
                        iso(application.getLocalDateTime("appliedAt")), cancelable(r, application, now) ? "Y" : "N",
                        application.getInt("version", 1), application.getLong("scheduleId") == null ? "N" : "Y");
        List<Map<String, Object>> form = new ArrayList<>();
        String rawForm = r.getString("applyFormJson");
        if (rawForm != null && !rawForm.isBlank()) {
            for (Map item : JsonUtils.toList(rawForm, Map.class)) {
                @SuppressWarnings("unchecked") Map<String, Object> field = (Map<String, Object>) item;
                form.add(field);
            }
        }
        List<EventDtos.FileRow> files = r.getLong("fileGrpId") == null ? List.of()
                : mapper.selectFiles(r.getLong("fileGrpId")).stream()
                        .map(f -> new EventDtos.FileRow(f.getLong("fileId"), f.getString("fileNm"),
                                f.getLong("fileSize", 0), f.getString("scanStatus"))).toList();
        Integer max = r.getInteger("maxCnt");
        int count = r.getInt("appliedCnt", 0);
        LocalDateTime from = r.getLocalDateTime("applyFrom");
        return new EventDtos.Detail(event, r.getString("description"),
                iso(r.getLocalDateTime("cancelTo") == null ? r.getLocalDateTime("applyTo") : r.getLocalDateTime("cancelTo")),
                r.getString("ownerDeptNm"), null, r.getInt("feeAmt", 0), r.getString("workCreditYn"),
                "COMPANY".equals(r.getString("scopeTypeCode")) ? "전 임직원" : "대상 부서",
                Math.max(0, Duration.between(now, from).getSeconds()),
                new EventDtos.Capacity(max, count, max == null ? null : Math.max(0, max - count),
                        r.getString("waitlistYn"), r.getInteger("waitlistMax"), r.getInt("waitingCnt", 0), iso(now)),
                form, files, mine);
    }

    @Transactional
    public EventDtos.ApplyResult apply(Long eventId, EventDtos.ApplyRequest request) {
        Long userId = userIdResolver.requireUserId();
        String loginId = currentUserProvider.getLoginId();
        CamelHashMap event = locked(eventId);
        LocalDateTime now = now();
        if (!"OPEN".equals(state(event, now)) && !"FULL".equals(state(event, now)))
            throw new BusinessException(EventErrorCode.NOT_OPEN);
        if (!eligible(event, departments(userId))) throw new BusinessException(EventErrorCode.NOT_ELIGIBLE);
        validateOption(event, request.option());
        CamelHashMap mine = mapper.selectMyApplication(eventId, userId);
        if (mine != null && !"CANCELED".equals(mine.getString("statusCode")))
            throw new BusinessException(EventErrorCode.DUPLICATE);
        Integer max = event.getInteger("maxCnt");
        boolean full = max != null && event.getInt("appliedCnt", 0) >= max;
        String status = full ? "WAITING" : "APPLIED";
        Integer waitNo = null;
        if (full) {
            if (!"Y".equals(event.getString("waitlistYn")) ||
                    (event.getInteger("waitlistMax") != null && mapper.countWaiting(eventId) >= event.getInteger("waitlistMax")))
                throw new BusinessException(EventErrorCode.FULL);
            waitNo = mapper.nextWaitNo(eventId);
        } else if (mapper.increaseCount(eventId, loginId, now) != 1) {
            throw new BusinessException(EventErrorCode.FULL);
        }
        CamelHashMap row = new CamelHashMap().set("eventId", eventId).set("userId", userId)
                .set("statusCode", status).set("waitlistNo", waitNo).set("optionJson", JsonUtils.toJson(request.option()))
                .set("memo", request.memo()).set("addCalendarYn", yes(request.addCalendarYn()))
                .set("now", now).set("loginId", loginId);
        try {
            if (mine == null) mapper.insertApplication(row);
            else {
                if (mapper.reapplyApplication(row) != 1) throw new BusinessException(CommonErrorCode.CONFLICT);
                row.set("applicationId", mine.getLong("applicationId"));
            }
        } catch (DuplicateKeyException ex) {
            throw new BusinessException(EventErrorCode.DUPLICATE);
        }
        if ("APPLIED".equals(status) && "Y".equals(row.getString("addCalendarYn")))
            createSchedule(row.getLong("applicationId"), userId, event, loginId);
        mapper.insertAudit(eventId, userId, loginId, "APPLY_" + status);
        return new EventDtos.ApplyResult(row.getLong("applicationId"), status, waitNo,
                event.getInt("appliedCnt", 0) + (full ? 0 : 1), max, iso(now),
                "APPLIED".equals(status) ? row.getString("addCalendarYn") : "N");
    }

    @Transactional
    public EventDtos.EditResult edit(Long eventId, EventDtos.EditRequest request) {
        Long userId = userIdResolver.requireUserId();
        String loginId = currentUserProvider.getLoginId();
        CamelHashMap event = locked(eventId);
        LocalDateTime now = now();
        if (!"PUBLISHED".equals(event.getString("statusCode"))
                || now.isBefore(event.getLocalDateTime("applyFrom"))
                || !now.isBefore(event.getLocalDateTime("applyTo")))
            throw new BusinessException(EventErrorCode.NOT_OPEN);
        CamelHashMap mine = mapper.selectMyApplication(eventId, userId);
        if (mine == null || !Set.of("APPLIED", "WAITING").contains(mine.getString("statusCode")))
            throw new BusinessException(EventErrorCode.NOT_APPLIED);
        if (request.version() == null || request.version() != mine.getInt("version", 1))
            throw new BusinessException(CommonErrorCode.CONFLICT);
        validateOption(event, request.option());
        CamelHashMap row = new CamelHashMap().set("eventId", eventId).set("userId", userId)
                .set("optionJson", JsonUtils.toJson(request.option())).set("memo", request.memo())
                .set("addCalendarYn", yes(request.addCalendarYn())).set("version", request.version())
                .set("now", now).set("loginId", loginId);
        if (mapper.editApplication(row) != 1) throw new BusinessException(CommonErrorCode.CONFLICT);
        if ("APPLIED".equals(mine.getString("statusCode"))) {
            if ("N".equals(row.getString("addCalendarYn")) && mine.getLong("scheduleId") != null)
                mapper.deleteSchedule(userId, mine.getLong("scheduleId"));
            if ("Y".equals(row.getString("addCalendarYn")) && mine.getLong("scheduleId") == null)
                createSchedule(mine.getLong("applicationId"), userId, event, loginId);
        }
        mapper.insertAudit(eventId, userId, loginId, "EDIT");
        return new EventDtos.EditResult(request.version() + 1, iso(now), row.getString("addCalendarYn"));
    }

    @Transactional
    public void cancel(Long eventId, String reason) {
        Long userId = userIdResolver.requireUserId();
        String loginId = currentUserProvider.getLoginId();
        CamelHashMap event = locked(eventId);
        CamelHashMap mine = mapper.selectMyApplication(eventId, userId);
        if (mine == null || !Set.of("APPLIED", "WAITING").contains(mine.getString("statusCode")))
            throw new BusinessException(EventErrorCode.NOT_APPLIED);
        LocalDateTime now = now();
        if (!cancelable(event, mine, now)) throw new BusinessException(EventErrorCode.CANCEL_DEADLINE);
        if (mapper.cancelApplication(eventId, userId, reason, now, loginId) != 1)
            throw new BusinessException(CommonErrorCode.CONFLICT);
        if (mine.getLong("scheduleId") != null) mapper.deleteSchedule(userId, mine.getLong("scheduleId"));
        if ("APPLIED".equals(mine.getString("statusCode"))) {
            if (mapper.decreaseCount(eventId, loginId, now) != 1) throw new BusinessException(CommonErrorCode.CONFLICT);
            if (event.getLocalDateTime("startsAt").isAfter(now.plusHours(24))) {
                CamelHashMap next = mapper.firstWaiting(eventId);
                if (next != null) {
                    if (mapper.increaseCount(eventId, loginId, now) != 1 ||
                            mapper.promoteWaiting(next.getLong("applicationId"), now) != 1)
                        throw new BusinessException(CommonErrorCode.CONFLICT);
                    if ("Y".equals(next.getString("addCalendarYn")))
                        createSchedule(next.getLong("applicationId"), next.getLong("userId"), event, "system");
                    mapper.insertAudit(eventId, next.getLong("userId"), "system", "PROMOTE");
                }
            }
        }
        mapper.insertAudit(eventId, userId, loginId, "CANCEL");
    }

    private CamelHashMap locked(Long eventId) {
        CamelHashMap event = mapper.lockEvent(eventId);
        if (event == null) throw new BusinessException(EventErrorCode.NOT_FOUND);
        return event;
    }

    private List<Long> departments(Long userId) {
        return mapper.selectUserDeptIds(userId, LocalDate.now(DateTimeUtils.ZONE_SEOUL));
    }

    private boolean eligible(CamelHashMap event, List<Long> depts) {
        return "COMPANY".equals(event.getString("scopeTypeCode"))
                || mapper.eligibleTargetCount(event.getLong("eventId"), depts) > 0;
    }

    private EventDtos.EventRow row(CamelHashMap r, List<Long> depts, LocalDateTime now) {
        Integer max = r.getInteger("maxCnt");
        int applied = r.getInt("appliedCnt", 0);
        return new EventDtos.EventRow(r.getLong("eventId"), r.getString("eventTypeCode"), r.getString("title"),
                r.getString("place"), iso(r.getLocalDateTime("startsAt")), iso(r.getLocalDateTime("endsAt")),
                iso(r.getLocalDateTime("applyFrom")), iso(r.getLocalDateTime("applyTo")), max, applied,
                max == null ? null : Math.max(0, max - applied), r.getInt("waitingCnt", 0),
                r.getString("waitlistYn"), state(r, now), "CANCELED".equals(r.getString("myStatus")) ? "NONE" : r.getString("myStatus", "NONE"),
                "WAITING".equals(r.getString("myStatus")) ? r.getInteger("myWaitNo") : null,
                eligible(r, depts) ? "Y" : "N");
    }

    private String state(CamelHashMap r, LocalDateTime now) {
        if ("CANCELED".equals(r.getString("statusCode"))) return "CANCELED";
        if (!r.getLocalDateTime("endsAt").isAfter(now)) return "ENDED";
        if ("CLOSED".equals(r.getString("statusCode")) || !r.getLocalDateTime("applyTo").isAfter(now)) return "CLOSED";
        if (r.getLocalDateTime("applyFrom").isAfter(now)) return "SCHEDULED";
        Integer max = r.getInteger("maxCnt");
        return max != null && r.getInt("appliedCnt", 0) >= max ? "FULL" : "OPEN";
    }

    private static String tabFor(EventDtos.EventRow r, LocalDateTime now) {
        return Set.of("CLOSED", "ENDED", "CANCELED").contains(r.eventState()) ? "ENDED" : "OPEN";
    }

    private static boolean mine(EventDtos.EventRow r) {
        return Set.of("APPLIED", "WAITING", "ATTENDED").contains(r.myStatus());
    }

    private boolean cancelable(CamelHashMap event, CamelHashMap mine, LocalDateTime now) {
        if ("WAITING".equals(mine.getString("statusCode"))) return event.getLocalDateTime("startsAt").isAfter(now);
        LocalDateTime deadline = event.getLocalDateTime("cancelTo");
        return (deadline == null ? event.getLocalDateTime("applyTo") : deadline).isAfter(now);
    }

    private void validateOption(CamelHashMap event, Map<String, Object> answer) {
        List<Map> form = JsonUtils.toList(event.getString("applyFormJson"), Map.class);
        Map<String, Object> values = answer == null ? Map.of() : answer;
        Set<String> keys = form.stream().map(f -> String.valueOf(f.get("key"))).collect(java.util.stream.Collectors.toSet());
        if (!keys.containsAll(values.keySet())) throw new BusinessException(EventErrorCode.INVALID_OPTION);
        for (Map field : form) {
            Object value = values.get(String.valueOf(field.get("key")));
            if ("Y".equals(field.get("required_yn")) && (value == null || String.valueOf(value).isBlank()))
                throw new BusinessException(EventErrorCode.INVALID_OPTION);
            if (value != null && String.valueOf(value).length() > 200)
                throw new BusinessException(EventErrorCode.INVALID_OPTION);
        }
    }

    private void createSchedule(Long applicationId, Long userId, CamelHashMap event, String actor) {
        LocalDateTime local = event.getLocalDateTime("startsAt").atOffset(ZoneOffset.UTC).atZoneSameInstant(DateTimeUtils.ZONE_SEOUL).toLocalDateTime();
        String title = event.getString("title");
        mapper.insertSchedule(userId, event.getLong("eventId"), title.substring(0, Math.min(title.length(), 100)), local.toLocalDate(),
                local.format(DateTimeFormatter.ofPattern("HH:mm")), actor);
        Long id = mapper.selectScheduleId(userId, event.getLong("eventId"));
        if (id != null) mapper.linkSchedule(applicationId, id);
    }

    private static String yes(String value) { return value == null ? "Y" : value; }
    private static LocalDateTime now() { return LocalDateTime.now(CLOCK); }
    private static String iso(LocalDateTime value) {
        return value == null ? null : value.atOffset(ZoneOffset.UTC).format(DateTimeFormatter.ISO_INSTANT);
    }
}
