package com.ruda.wcp.module.adminportal.dashboard.service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.excel.ExcelUtils;
import com.ruda.wcp.global.api.ExportFile;
import com.ruda.wcp.module.adminportal.dashboard.dto.StatisticsReport;
import com.ruda.wcp.module.adminportal.dashboard.dto.StatisticsReport.*;
import com.ruda.wcp.module.adminportal.dashboard.mapper.StatisticsReportMapper;
import com.ruda.wcp.global.security.AdministratorChecker;
import lombok.RequiredArgsConstructor;
import com.ruda.wcp.global.validation.YesNo;

/** 조회 상한·관리자 인가·날짜 경계는 화면과 엑셀에 동일하게 적용한다. */
@Service @RequiredArgsConstructor @Transactional(readOnly = true)
public class StatisticsReportService {
    private final StatisticsReportMapper mapper;
    private final AdministratorChecker checker;

    public StatisticsReport report(Search search) {
        checker.requireAdministrator();
        LocalDate from = search.getFrom(), to = search.getTo();
        if (from == null || to == null || from.isAfter(to) || to.isAfter(DateTimeUtils.today())
                || ChronoUnit.DAYS.between(from, to) >= 93) throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        var departments = mapper.departments(from, to.plusDays(1)).stream().map(r -> new Department(
                r.getLong("deptId"), r.getString("deptNm"), r.getLong("employees", 0L), r.getLong("active", 0L))).toList();
        if (search.getDepartmentId() != null && departments.stream().noneMatch(d -> d.id() == search.getDepartmentId()))
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        long length = ChronoUnit.DAYS.between(from, to) + 1;
        LocalDate previousFrom = from.minusDays(length), previousTo = from.minusDays(1);
        var holidays = mapper.holidays();
        return new StatisticsReport(from, to, previousFrom, previousTo, search.getDepartmentId(), search.isWorkdaysOnly(),
                DateTimeUtils.now(), days(from, to, search.getDepartmentId(), holidays),
                days(previousFrom, previousTo, search.getDepartmentId(), holidays), departments);
    }

    private List<Day> days(LocalDate from, LocalDate to, Long departmentId, List<CamelHashMap> holidays) {
        Map<LocalDate, CamelHashMap> rows = mapper.daily(from, to.plusDays(1), departmentId).stream()
                .collect(Collectors.toMap(r -> r.getLocalDate("statDate"), Function.identity()));
        return from.datesUntil(to.plusDays(1)).map(date -> {
            var r = rows.getOrDefault(date, new CamelHashMap());
            boolean workday = date.getDayOfWeek().getValue() <= 5 && holidays.stream().noneMatch(h -> holiday(date, h));
            return new Day(date, workday, r.getLong("visitors", 0L), r.getLong("logins", 0L), r.getLong("loginFailures", 0L),
                    r.getLong("posts", 0L), r.getLong("submitted", 0L), r.getLong("approved", 0L),
                    r.getLong("attendance", 0L), r.getLong("notifications", 0L), r.getLong("delivered", 0L));
        }).toList();
    }

    private boolean holiday(LocalDate date, CamelHashMap row) {
        LocalDate start = row.getLocalDate("startDate"), end = row.getLocalDate("endDate");
        if (!YesNo.Y.equals(row.getString("repeatYn"))) return !date.isBefore(start) && !date.isAfter(end);
        // 연말을 걸치는 반복 휴일도 원래 구간의 연도 차이를 유지한다. 윤일은 해당 연도의 말일로 보정된다.
        for (int year = date.getYear() - 1; year <= date.getYear(); year++) {
            LocalDate a = start.withYear(year), b = end.withYear(year + end.getYear() - start.getYear());
            if (!date.isBefore(a) && !date.isAfter(b)) return true;
        }
        return false;
    }

    public ExportFile export(Search search) {
        var data = report(search);
        List<ExcelUtils.ExcelColumn<Day>> columns = List.of(
                new ExcelUtils.ExcelColumn<>("기준일자", Day::date), new ExcelUtils.ExcelColumn<>("근무일", d -> d.workday() ? YesNo.Y : YesNo.N),
                new ExcelUtils.ExcelColumn<>("접속자수(일별 중복제거)", Day::visitors), new ExcelUtils.ExcelColumn<>("로그인 성공", Day::logins),
                new ExcelUtils.ExcelColumn<>("로그인 실패", Day::loginFailures), new ExcelUtils.ExcelColumn<>("게시글 등록", Day::posts),
                new ExcelUtils.ExcelColumn<>("결재 생성(임시 제외)", Day::submitted), new ExcelUtils.ExcelColumn<>("결재 승인(생성기간 기준)", Day::approved),
                new ExcelUtils.ExcelColumn<>("근태 등록", Day::attendance), new ExcelUtils.ExcelColumn<>("알림 요청", Day::notifications),
                new ExcelUtils.ExcelColumn<>("알림 성공(요청기간 기준)", Day::delivered),
                new ExcelUtils.ExcelColumn<>("조회 조직(직속)", d -> data.departmentId() == null ? "전사 전체" : data.departments().stream().filter(o -> o.id() == data.departmentId()).findFirst().orElseThrow().name()),
                new ExcelUtils.ExcelColumn<>("집계시각(KST)", d -> data.generatedAt()));
        // 비교 기간도 같은 시트에 포함하여 보고서 작성 시 원자료를 확인할 수 있다.
        var rows = new java.util.ArrayList<>(data.previousDays()); rows.addAll(data.days());
        return ExcelUtils.toExportFile("portal-statistics-" + data.from() + "-" + data.to() + ".xlsx", "기간통계 및 전기 원자료", columns, rows);
    }
}

