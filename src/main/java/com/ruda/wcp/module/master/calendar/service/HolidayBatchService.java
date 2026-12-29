package com.ruda.wcp.module.master.calendar.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.api.PageCondition;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.master.calendar.dto.request.HolidayBatchRequest;
import com.ruda.wcp.module.master.calendar.dto.request.HolidaySearchRequest;
import com.ruda.wcp.module.master.calendar.mapper.CalendarMapper;
import com.ruda.wcp.module.master.calendar.model.BusinessCalendar;
import com.ruda.wcp.global.security.AdministratorChecker;
import com.ruda.wcp.global.audit.HistoryMapper;
import com.ruda.wcp.global.audit.HistoryRecorder;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class HolidayBatchService {
    private static final String TARGET = "HOLIDAY";
    private final CalendarMapper mapper;
    private final HolidayService holidayService;
    private final AdministratorChecker administratorChecker;
    private final HistoryMapper historyMapper;
    private final HistoryRecorder historyRecorder;

    @Transactional
    public BatchResult save(HolidayBatchRequest request) {
        String actor = administratorChecker.requireAdministrator();
        String reason = request.reason().strip();
        int size = request.creates().size() + request.updates().size() + request.deletes().size();
        if (size == 0 || size > 500 || reason.length() < 5) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        Long system = request.sysId();
        // 시스템 행을 잠가 같은 시스템에 들어온 일괄 반영이 같은 날짜를 동시에 등록하지 못하게 한다.
        if (mapper.lockCalendarSystem(system) == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND);
        }
        Set<Long> touched = new HashSet<>();
        for (var item : request.deletes()) {
            BusinessCalendar previous = lock(system, item.holidayId(), item.version(), touched);
            mapper.deleteScopedHoliday(system, item.holidayId());
            record(system, item.holidayId(), "DELETE", describe(previous), null, reason);
        }
        for (var item : request.updates()) {
            BusinessCalendar row = lock(system, item.holidayId(), item.version(), touched);
            String previous = describe(row);
            apply(row, item.holidayTypeCode(), item.workYn(), item.holidayNm(), item.remark());
            row.markUpdatedBy(actor);
            mapper.updateScopedHoliday(system, row);
            record(system, item.holidayId(), "UPDATE", previous, describe(row), reason);
        }
        Map<Integer, Set<LocalDate>> occupied = request.creates().stream()
                .map(item -> item.holidayDate().getYear()).distinct()
                .collect(Collectors.toMap(year -> year, year -> occupiedDates(system, year)));
        List<Created> created = new ArrayList<>();
        for (var item : request.creates()) {
            if (!occupied.get(item.holidayDate().getYear()).add(item.holidayDate())) {
                throw new BusinessException(CommonErrorCode.CONFLICT);
            }
            var row = new BusinessCalendar();
            row.setStartDate(item.holidayDate());
            row.setEndDate(item.holidayDate());
            apply(row, item.holidayTypeCode(), item.workYn(), item.holidayNm(), item.remark());
            row.markCreatedBy(actor);
            mapper.insertScopedHoliday(system, row);
            record(system, row.getCalId(), "CREATE", null, describe(row), reason);
            created.add(new Created(row.getCalId(), row.getStartDate()));
        }
        return new BatchResult(List.copyOf(created), request.updates().size(), request.deletes().size());
    }

    @Transactional(readOnly = true)
    public PageResponse<CamelHashMap> histories(Long sysId, PageCondition page) {
        administratorChecker.requireAdministrator();
        String key = sysId.toString();
        return PageResponse.ofLoaded(historyMapper.countResourceHistory(TARGET, null, key), page,
                () -> historyMapper.selectResourceHistory(TARGET, null, key, page));
    }

    private BusinessCalendar lock(Long sysId, Long id, LocalDateTime version, Set<Long> touched) {
        if (!touched.add(id)) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        BusinessCalendar previous = mapper.findHolidayForUpdate(sysId, id);
        if (previous == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND);
        }
        if (!version.equals(previous.getUpdatedAt())) {
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        // 연간 화면의 하루를 수정해도 기존 반복·기간 일정 전체가 바뀌지 않도록 한다.
        if (!previous.getStartDate().equals(previous.getEndDate()) || "Y".equals(previous.getRepeatYn())) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        return previous;
    }

    private Set<LocalDate> occupiedDates(Long sysId, int year) {
        if (year < 1900 || year > 2100) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        var query = new HolidaySearchRequest();
        query.setSysId(sysId);
        query.setYear(year);
        return holidayService.findHolidays(query).stream().map(row -> row.holidayDate()).collect(Collectors.toSet());
    }

    private static void apply(BusinessCalendar row, String type, String work, String name, String remark) {
        if ("WORKDAY".equals(type) != "Y".equals(work)) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        row.setCalTypeCode(switch (type) {
            case "LEGAL" -> "LEGAL_HOLIDAY";
            case "TEMP" -> "TEMPORARY_HOLIDAY";
            case "COMPANY" -> "HOLIDAY";
            default -> type;
        });
        row.setCalNm(name.strip());
        row.setRemark(remark);
    }

    private void record(Long sysId, Long holidayId, String action, String before, String after, String reason) {
        historyRecorder.recordMasterChange(TARGET, sysId.toString(), null, holidayId, action, before, after, reason);
    }

    private static String describe(BusinessCalendar row) {
        return row.getStartDate() + " | " + row.getCalTypeCode() + " | " + row.getCalNm();
    }

    public record Created(Long holidayId, LocalDate holidayDate) {}
    public record BatchResult(List<Created> createdIds, int updatedCnt, int deletedCnt) {}
}
