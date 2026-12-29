package com.ruda.wcp.module.devportal.work.dto;

import java.time.Instant;
import java.time.YearMonth;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;

/**
 * 개발 홈·내 할 일·개발 일정 응답 모음. 같은 화면 묶음에서만 쓰는 읽기 전용 응답이라 한 파일에 두고,
 * 각 응답은 Mapper 의 CamelHashMap 결과를 from() 으로 변환한다.
 */
public final class DevWorkResponses {

    private DevWorkResponses() {
    }

    /** 할 일 1건. overdue 는 미완료이면서 기한이 오늘보다 이전인 경우 true. */
    public record Task(Long id, String type, String title, String status, LocalDate dueDate, String refNote, boolean overdue) {
    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(DevWorkResponses)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @param today 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
        public static Task from(CamelHashMap row, LocalDate today) {
            LocalDate due = row.getLocalDate("dueDate");
            String status = row.getString("statusCode");
            return new Task(row.getLong("taskId"), row.getString("taskTypeCode"), row.getString("title"), status, due,
                    row.getString("refNote"), due != null && due.isBefore(today) && !"DONE".equals(status));
        }
    }

    /** 개발 일정(마일스톤) 1건. */
    public record Milestone(Long id, String projectName, String type, String title, LocalDate date, String status) {
    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(DevWorkResponses)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
        public static Milestone from(CamelHashMap row) {
            return new Milestone(row.getLong("msId"), row.getString("projectName"), row.getString("msTypeCode"),
                    row.getString("title"), row.getLocalDate("msDate"), row.getString("statusCode"));
        }
    }

    /** 빌드 결과 1건. */
    public record Build(Long id, String projectName, String buildNo, String status, LocalDateTime finishedAt, String detail) {
    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(DevWorkResponses)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
        public static Build from(CamelHashMap row) {
            return new Build(row.getLong("buildId"), row.getString("projectName"), row.getString("buildNo"),
                    row.getString("statusCode"), row.getLocalDateTime("finishedAt"), row.getString("detail"));
        }
    }

    /** 월별 개발 일정: 내 할 일(마감일 기준)과 프로젝트 마일스톤. */
    public record Schedule(String month, List<Task> tasks, List<Milestone> milestones) {
    }

    /** 개발 홈 요약: 오늘 마감·기한 초과·PR 검토 대기 건수, 다가오는 일정(14일), 최근 빌드. */
    public record Home(int dueToday, int overdue, int prReviewPending, List<Milestone> upcomingMilestones, List<Build> recentBuilds,
            @JsonProperty("as_of") Instant asOf, String env, YearMonth month, Summary summary, List<Widget<?>> widgets,
            Links links) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Summary(String userNm, int todayDueCnt, int overdueCnt, int prOpenCnt) {
    }

    public enum WidgetCode { TASK, PR, STD, BUILD, DUE, MS }

    public record Widget<T>(WidgetCode code, String status, @JsonProperty("synced_at") Instant syncedAt, T data) {
        public static <T> Widget<T> of(WidgetCode code, Instant at, boolean empty, T data) {
            return new Widget<>(code, empty ? "EMPTY" : "OK", at, data);
        }
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Links(String jiraScheduleUrl, String jiraIssueUrl) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record TaskCounts(int todayDueCnt, int overdueCnt, int weekDueCnt, int noDueCnt) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record PrCounts(int openCnt) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record StandardCounts(int suppCnt, int reviewCnt, String lastSuppComment, Instant lastSuppAt) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record TaskRow(Long taskId, String taskTypeCode, String title, String statusCode, LocalDate dueDate,
            String refNote, boolean overdue) {
        public static TaskRow from(Task task) {
            return new TaskRow(task.id(), task.type(), task.title(), task.status(), task.dueDate(), task.refNote(), task.overdue());
        }
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record TaskDetail(Long taskId, String taskTypeCode, String title, String statusCode, LocalDate dueDate,
            String refNote, boolean overdue, List<String> apis, List<String> tables) {
        public static TaskDetail from(Task task) {
            return new TaskDetail(task.id(), task.type(), task.title(), task.status(), task.dueDate(), task.refNote(),
                    task.overdue(), List.of(), List.of());
        }
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record DueItems(List<TaskRow> items, int moreCnt) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record BuildRow(Long buildId, String envCode, String appNm, String buildNo, String buildKindCode,
            String buildStatusCode, Instant endedAt) {
        public static BuildRow from(Build build, String env) {
            return new BuildRow(build.id(), env, build.projectName(), build.buildNo(), "BUILD", build.status(),
                    build.finishedAt() == null ? null : build.finishedAt().atZone(DateTimeUtils.ZONE_SEOUL).toInstant());
        }
    }

    public record BuildItems(List<BuildRow> builds) {
    }
}
