package com.ruda.wcp.module.platform.approval.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.ListUtils;
import com.ruda.wcp.module.platform.approval.ProxyErrorCode;
import com.ruda.wcp.module.platform.approval.mapper.MyLineMapper;
import com.ruda.wcp.module.portal.PortalConstants;
import com.ruda.wcp.module.portal.PortalUserResolver;
import com.ruda.wcp.module.portal.inbox.service.InboxService;
import com.ruda.wcp.global.code.CodeKeys;
import com.ruda.wcp.global.code.PlatformCodes;
import com.ruda.wcp.global.audit.HistoryMapper;

import lombok.RequiredArgsConstructor;

/**
 * 대결 기간은 서울 날짜로 입력받고 DB에는 UTC 기준 포함 시작·미포함 종료를 저장한다.
 * [변경 2026.12.29] 순환·재위임 구분, 재직 검사, 경고, 감사 이력, 지정 알림 추가 (화면설계서 APR_LINE_MGT 1.2·3.2·5.3)
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProxyService {
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final int MAX_DAYS = 30;
    private static final int MAX_ADVANCE_DAYS = 90;
    static final String HISTORY_TARGET = "APR_PROXY";
    private static final String PROJECTION = """
            SELECT p.aprv_proxy_id AS id, p.user_id, p.proxy_user_id,
                   COALESCE(oe.employee_nm,owner.user_nm) AS owner_nm,
                   COALESCE(de.employee_nm,deputy.user_nm) AS proxy_user_nm,
                   od.dept_nm AS owner_dept_nm, dd.dept_nm AS proxy_dept_nm,
                   COALESCE(op.code_nm,oe.position_code,owner.position_code) AS owner_position_nm,
                   COALESCE(dp.code_nm,de.position_code,deputy.position_code) AS proxy_position_nm,
                   p.start_at, p.end_at, p.reason, p.notify_yn, p.version, p.released_at, p.created_at,
                   CASE p.status_code WHEN 'CANCELED' THEN 'CANCELED'
                       WHEN 'ENDED' THEN 'RELEASED'
                       ELSE CASE WHEN p.start_at > UTC_TIMESTAMP(3) THEN 'SCHEDULED'
                                 WHEN p.end_at <= UTC_TIMESTAMP(3) THEN 'ENDED'
                                 ELSE 'ACTIVE' END END AS disp_status
              FROM tb_aprv_proxy p JOIN tb_user owner ON owner.user_id = p.user_id
              JOIN tb_user deputy ON deputy.user_id = p.proxy_user_id
              LEFT JOIN tb_employee oe ON oe.employee_id=owner.employee_id
              LEFT JOIN tb_employee de ON de.employee_id=deputy.employee_id
              LEFT JOIN tb_dept od ON od.dept_id=COALESCE(oe.dept_id,owner.dept_id)
              LEFT JOIN tb_dept dd ON dd.dept_id=COALESCE(de.dept_id,deputy.dept_id)
              LEFT JOIN tb_cmmn_code_grp pg ON pg.code_grp_code='POSI_CODE'
                   AND pg.sys_id=(SELECT sys_id FROM tb_sys WHERE sys_code='%s')
              LEFT JOIN tb_cmmn_code op ON op.code_grp_id=pg.code_grp_id
                   AND op.code_val=COALESCE(oe.position_code,owner.position_code)
              LEFT JOIN tb_cmmn_code dp ON dp.code_grp_id=pg.code_grp_id
                   AND dp.code_val=COALESCE(de.position_code,deputy.position_code)
            """.formatted(PlatformCodes.SYS_CODE);
    private final JdbcTemplate jdbc;
    private final PortalUserResolver users;
    private final MyLineMapper members;
    private final HistoryMapper histories;
    private final InboxService inbox;

    public Map<String, Object> current() {
        long owner = users.requireUserId();
        var active = rows("WHERE p.user_id=? AND p.status_code='ACTIVE' AND p.start_at<=? AND p.end_at>?",
                owner, now(), now());
        var result = new LinkedHashMap<String, Object>();
        result.put("active", active.isEmpty() ? null : active.get(0));
        result.put("scheduled_cnt", count("user_id=? AND status_code='ACTIVE' AND start_at>?", owner, now()));
        result.put("received_active_cnt", count("proxy_user_id=? AND status_code='ACTIVE' AND start_at<=? AND end_at>?",
                owner, now(), now()));
        return result;
    }

    public Map<String, Object> list(boolean received, String filter, int page, int size) {
        if (page < 1 || size < 1 || size > 100) throw invalid("페이지 범위를 확인해 주세요.");
        long user = users.requireUserId();
        String condition = received ? "p.proxy_user_id=?" : "p.user_id=?";
        var arguments = new java.util.ArrayList<Object>();
        arguments.add(user);
        if (received) {
            condition += switch (filter) {
                case "ALL" -> "";
                case "ACTIVE" -> " AND p.status_code='ACTIVE' AND p.start_at<=UTC_TIMESTAMP(3) AND p.end_at>UTC_TIMESTAMP(3)";
                case "SCHEDULED" -> " AND p.status_code='ACTIVE' AND p.start_at>UTC_TIMESTAMP(3)";
                case "ACTIVE,SCHEDULED" -> " AND p.status_code='ACTIVE' AND p.end_at>UTC_TIMESTAMP(3)";
                case "ENDED" -> " AND (p.status_code<>'ACTIVE' OR p.end_at<=UTC_TIMESTAMP(3))";
                default -> throw invalid("대결 상태를 확인해 주세요.");
            };
        } else if (!"ALL".equals(filter)) {
            int years = switch (filter) {
                case "1Y" -> 1;
                case "3Y" -> 3;
                default -> throw invalid("조회 기간을 확인해 주세요.");
            };
            condition += " AND p.end_at>?";
            arguments.add(now().minusYears(years));
        }
        long total = count(condition, arguments.toArray());
        arguments.add(size);
        arguments.add((page - 1L) * size);
        var list = rows("WHERE " + condition + " ORDER BY p.start_at DESC,p.aprv_proxy_id DESC LIMIT ? OFFSET ?",
                arguments.toArray());
        if (received) {
            for (var row : list) {
                long owner = ((Number) row.get("user_id")).longValue();
                row.put("wait_cnt", "ACTIVE".equals(row.get("disp_status")) ? waiting(owner, user) : 0);
                row.remove("reason");
            }
        }
        return Map.of("list", list, "total", total);
    }

    public Map<String, Object> check(Input input) {
        long owner = users.requireUserId();
        try {
            Window window = validate(owner, input, input.proxyId());
            return Map.of("errors", List.of(), "warnings", warnings(owner, input.proxyUserId(), window), "days", window.days(),
                    "wait_cnt", waiting(owner, input.proxyUserId()), "holidays", holidays(input.fromDate(), input.toDate()),
                    "weekend_days", input.fromDate().datesUntil(input.toDate().plusDays(1))
                            .filter(date -> date.getDayOfWeek().getValue() >= 6).count());
        } catch (BusinessException error) {
            var reason = Map.of("code", error.getErrorCode().getCode(), "message", error.getMessage());
            return Map.of("errors", List.of(reason), "warnings", List.of(),
                    "days", 0, "wait_cnt", 0, "holidays", List.of());
        }
    }

    @Transactional
    public Map<String, Object> save(Long id, Input input) {
        long owner = users.requireUserId();
        Map<String, Object> previous = id == null ? Map.of() : owned(owner, id);
        if (id != null) {
            if ("ACTIVE".equals(previous.get("disp_status"))) {
                input = new Input(input.proxyUserId() == null ? ((Number) previous.get("proxy_user_id")).longValue() : input.proxyUserId(),
                        input.fromDate() == null ? (LocalDate) previous.get("from_date") : input.fromDate(),
                        input.toDate(), input.reason(),
                        input.notifyYn() == null ? (String) previous.get("notify_yn") : input.notifyYn(), input.version(), id);
            }
        }
        if (input.notifyYn() == null) {
            input = new Input(input.proxyUserId(), input.fromDate(), input.toDate(), input.reason(), "Y", input.version(), id);
        }
        // 원결재자와 대결자 행을 ID 순으로 잠가 교차 등록도 같은 순서로 검사한다.
        jdbc.queryForList("SELECT user_id FROM tb_user WHERE user_id IN (?,?) ORDER BY user_id FOR UPDATE",
                owner, input.proxyUserId());
        Window window = validate(owner, input, id);
        String login = users.loginId();
        boolean created = id == null;
        if (created) {
            jdbc.update("""
                    INSERT INTO tb_aprv_proxy(user_id,proxy_user_id,start_at,end_at,reason,notify_yn,created_by,updated_by)
                    VALUES (?,?,?,?,?,?,?,?)
                    """, owner, input.proxyUserId(), window.start(), window.end(), input.reason(), input.notifyYn(), login, login);
            id = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        } else {
            requireCurrentVersion(jdbc.update("""
                    UPDATE tb_aprv_proxy SET proxy_user_id=?,start_at=?,end_at=?,reason=?,notify_yn=?,updated_by=?,version=version+1
                     WHERE aprv_proxy_id=? AND user_id=? AND version=? AND status_code='ACTIVE' AND end_at>?
                    """, input.proxyUserId(), window.start(), window.end(), input.reason(), input.notifyYn(), login,
                    id, owner, input.version(), now()));
        }
        record(id, login, created ? "CREATE" : "UPDATE", input.proxyUserId() + " " + input.fromDate() + "~" + input.toDate(),
                input.reason());
        // 시작일에 지정하면 지정 알림이 곧 시작 알림이므로 배치가 다시 보내지 않게 표시한다
        if (created && !input.fromDate().isAfter(LocalDate.now(SEOUL))) {
            record(id, login, ProxyNotiService.NOTI_START, "deputy " + input.proxyUserId(), null);
        }
        String period = input.fromDate() + " ~ " + input.toDate();
        boolean deputyChanged = !created && ((Number) previous.get("proxy_user_id")).longValue() != input.proxyUserId();
        if (deputyChanged && "Y".equals(previous.get("notify_yn"))) {
            tell(((Number) previous.get("proxy_user_id")).longValue(), "대결 지정이 해제되었습니다.",
                    "맡겨진 대결이 해제되었습니다.");
        }
        if ("Y".equals(input.notifyYn())) {
            tell(input.proxyUserId(), created || deputyChanged ? "대결자로 지정되었습니다." : "대결 내용이 변경되었습니다.",
                    period + " 기간의 결재를 대신 처리할 수 있습니다.");
        }
        return owned(owner, id);
    }

    @Transactional
    public Map<String, Object> end(long id, long version) {
        long owner = users.requireUserId();
        var previous = owned(owner, id);
        LocalDateTime time = now();
        requireCurrentVersion(jdbc.update("""
                UPDATE tb_aprv_proxy SET status_code=CASE WHEN start_at>? THEN 'CANCELED' ELSE 'ENDED' END,
                       released_at=?,released_by=?,updated_by=?,version=version+1
                 WHERE aprv_proxy_id=? AND user_id=? AND version=? AND status_code='ACTIVE' AND end_at>?
                """, time, time, users.loginId(), users.loginId(), id, owner, version, time));
        record(id, users.loginId(), "SCHEDULED".equals(previous.get("disp_status")) ? "CANCEL" : "END",
                previous.get("proxy_user_id") + " " + previous.get("from_date") + "~" + previous.get("to_date"), null);
        if ("Y".equals(previous.get("notify_yn"))) {
            tell(((Number) previous.get("proxy_user_id")).longValue(), "대결 지정이 해제되었습니다.",
                    previous.get("from_date") + " ~ " + previous.get("to_date") + " 대결이 해제되었습니다.");
        }
        return owned(owner, id);
    }

    private Window validate(long owner, Input input, Long id) {
        Map<String, Object> previous = id == null ? Map.of() : owned(owner, id);
        boolean active = "ACTIVE".equals(previous.get("disp_status"));
        LocalDate today = LocalDate.now(SEOUL);
        if (input.fromDate() == null || input.toDate() == null || input.proxyUserId() == null
                || (input.reason() != null && input.reason().length() > 200)
                || (input.notifyYn() != null && !("Y".equals(input.notifyYn()) || "N".equals(input.notifyYn())))) {
            throw invalid("대결자, 기간, 사유 및 알림 여부를 확인해 주세요.");
        }
        if (owner == input.proxyUserId()) throw fail(ProxyErrorCode.INVALID_USER);
        long days = ChronoUnit.DAYS.between(input.fromDate(), input.toDate()) + 1;
        if ((!active && input.fromDate().isBefore(today)) || input.toDate().isBefore(today)) {
            throw fail(ProxyErrorCode.PAST_DATE);
        }
        if (days < 1 || days > MAX_DAYS || input.fromDate().isAfter(today.plusDays(MAX_ADVANCE_DAYS))) {
            throw fail(ProxyErrorCode.INVALID_PERIOD);
        }
        Window window = new Window(utc(input.fromDate()), utc(input.toDate().plusDays(1)), days);
        if (id != null && !active && !"SCHEDULED".equals(previous.get("disp_status"))) {
            throw fail(ProxyErrorCode.INVALID_STATE);
        }
        if (active && (((Number) previous.get("proxy_user_id")).longValue() != input.proxyUserId()
                || !window.start().equals(asTime(previous.get("start_at")))
                || (input.notifyYn() != null && !input.notifyYn().equals(previous.get("notify_yn"))))) {
            throw fail(ProxyErrorCode.INVALID_STATE);
        }
        if (members.countActiveUser(input.proxyUserId()) != 1) throw fail(ProxyErrorCode.INVALID_USER);
        if (count("user_id=? AND aprv_proxy_id<>? AND status_code='ACTIVE' AND start_at<? AND end_at>?",
                owner, id == null ? 0 : id, window.end(), window.start()) > 0) {
            throw fail(ProxyErrorCode.OVERLAP);
        }
        // [변경 2026.12.29] 대결자가 맡긴 대결만 거부한다. 내가 남의 대결자인 경우는 설계 5.3 에 따라 check() 경고로 안내한다.
        var delegated = jdbc.queryForList("""
                SELECT proxy_user_id FROM tb_aprv_proxy
                 WHERE user_id=? AND status_code='ACTIVE' AND start_at<? AND end_at>?
                """, Long.class, input.proxyUserId(), window.end(), window.start());
        if (!delegated.isEmpty()) {
            throw fail(delegated.contains(owner) ? ProxyErrorCode.CYCLE : ProxyErrorCode.CHAIN);
        }
        return window;
    }

    /** 저장은 허용하지만 사용자가 알고 결정해야 하는 상황(설계 1.2, 5.3). */
    private List<Map<String, String>> warnings(long owner, long deputy, Window window) {
        var result = new java.util.ArrayList<Map<String, String>>();
        Long ownerHq = headquarters(owner);
        Long deputyHq = headquarters(deputy);
        if (ownerHq != null && deputyHq != null && !ownerHq.equals(deputyHq)) {
            result.add(Map.of("code", "OTHER_HQ", "message", "다른 본부 사람입니다. 문서 열람 범위를 확인해 주세요."));
        }
        if (count("proxy_user_id=? AND status_code='ACTIVE' AND start_at<? AND end_at>?",
                owner, window.end(), window.start()) > 0) {
            result.add(Map.of("code", "DEPUTY_OF_OTHERS",
                    "message", "이 기간에 맡겨 받은 대결이 있습니다. 맡은 대결은 내 대결자에게 넘어가지 않습니다."));
        }
        return result;
    }

    /** 사용자 소속에서 위로 올라가 처음 만나는 본부. 본부가 없는 조직이면 null. */
    private Long headquarters(long userId) {
        var departments = new java.util.HashMap<Long, Department>();
        jdbc.query("SELECT dept_id,parent_id,dept_type_code FROM tb_dept", row -> {
            departments.put(row.getLong(1), new Department(row.getObject(2, Long.class), row.getString(3)));
        });
        Long own = jdbc.queryForObject("""
                SELECT COALESCE(e.dept_id,u.dept_id) FROM tb_user u
                  LEFT JOIN tb_employee e ON e.employee_id=u.employee_id WHERE u.user_id=?
                """, Long.class, userId);
        return ListUtils.ancestorIds(departments, own, Department::parentId).stream()
                .filter(id -> departments.containsKey(id) && CodeKeys.DeptType.HQ.equals(departments.get(id).type()))
                .findFirst().orElse(null);
    }

    /** 감사 이력(설계 D-12). 관리자 로그의 AUDIT 조회 대상이며 사유는 애플리케이션 로그에 남기지 않는다. */
    private void record(long id, String loginId, String action, String summary, String reason) {
        histories.insertMasterChange(history(id, loginId, action, summary, reason));
    }

    /** 대결 감사 이력 1건의 값. 알림 배치도 같은 형식을 쓴다. */
    static CamelHashMap history(long id, String actor, String action, String summary, String reason) {
        return new CamelHashMap().set("targetCode", HISTORY_TARGET).set("targetKey", actor).set("refId", id)
                .set("actionCode", action).set("afterVal", summary).set("changeReason", reason).set("loginId", actor);
    }

    private void tell(long receiver, String subject, String content) {
        inbox.notify(receiver, CodeKeys.NtcnCategory.APPROVAL, subject, content, PortalConstants.PATH_APPROVAL_LINE);
    }

    private long waiting(long owner, long deputy) {
        return jdbc.queryForObject("""
                SELECT COUNT(*) FROM tb_aprv_line l JOIN tb_aprv_doc d ON d.aprv_doc_id=l.aprv_doc_id
                 WHERE l.approver_id=? AND l.appr_stat_code='WAIT' AND d.status_code='PROGRESS'
                   AND NOT EXISTS (SELECT 1 FROM tb_aprv_line x WHERE x.aprv_doc_id=l.aprv_doc_id AND x.approver_id=?)
                """, Long.class, owner, deputy);
    }

    /** 요청 기간과 겹치는 포털 공휴일만 사전 검사에 표시한다. */
    private List<Map<String, Object>> holidays(LocalDate from, LocalDate to) {
        var periods = jdbc.query("""
                SELECT c.start_date,c.end_date,c.cal_nm FROM tb_biz_calendar c
                 JOIN tb_sys s ON s.sys_id=c.sys_id
                 WHERE s.sys_code=? AND c.cal_type_code IN ('HOLIDAY','LEGAL_HOLIDAY','TEMPORARY_HOLIDAY')
                   AND c.start_date<=? AND c.end_date>=?
                 ORDER BY c.start_date,c.cal_id
                """, (row, index) -> new HolidayPeriod(row.getObject(1, LocalDate.class),
                        row.getObject(2, LocalDate.class), row.getString(3)), PlatformCodes.SYS_CODE, to, from);
        return periods.stream().flatMap(period -> {
            LocalDate start = period.start().isBefore(from) ? from : period.start();
            LocalDate end = period.end().isAfter(to) ? to : period.end();
            return start.datesUntil(end.plusDays(1)).map(date -> Map.<String, Object>of("date", date, "name", period.name()));
        }).toList();
    }

    private Map<String, Object> owned(long owner, long id) {
        var result = rows("WHERE p.user_id=? AND p.aprv_proxy_id=?", owner, id);
        if (result.isEmpty()) throw new BusinessException(CommonErrorCode.NOT_FOUND);
        return result.get(0);
    }

    private List<Map<String, Object>> rows(String suffix, Object... args) {
        var result = jdbc.queryForList(PROJECTION + suffix, args);
        for (var row : result) {
            LocalDateTime start = asTime(row.get("start_at"));
            LocalDateTime end = asTime(row.get("end_at"));
            row.put("from_date", start.atOffset(ZoneOffset.UTC).atZoneSameInstant(SEOUL).toLocalDate());
            row.put("to_date", end.atOffset(ZoneOffset.UTC).atZoneSameInstant(SEOUL).toLocalDate().minusDays(1));
            row.put("start_at", start.toInstant(ZoneOffset.UTC));
            row.put("end_at", end.toInstant(ZoneOffset.UTC));
            row.put("created_at", asTime(row.get("created_at")).toInstant(ZoneOffset.UTC));
            if (row.get("released_at") != null) {
                row.put("released_at", asTime(row.get("released_at")).toInstant(ZoneOffset.UTC));
            }
        }
        return result;
    }

    private long count(String condition, Object... args) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM tb_aprv_proxy p WHERE " + condition, Long.class, args);
    }

    private static LocalDateTime asTime(Object value) {
        if (value instanceof LocalDateTime time) return time;
        return ((java.sql.Timestamp) value).toLocalDateTime();
    }

    private static LocalDateTime utc(LocalDate date) {
        return date.atStartOfDay(SEOUL).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
    }

    private static LocalDateTime now() {
        return LocalDateTime.now(ZoneOffset.UTC);
    }

    /** 로컬 H2에서 MariaDB의 UTC_TIMESTAMP(3)과 같은 기준 시각을 제공한다. */
    public static LocalDateTime localDatabaseUtcTimestamp(int precision) {
        return now().truncatedTo(ChronoUnit.MILLIS);
    }

    private static void requireCurrentVersion(int changed) {
        if (changed != 1) throw fail(ProxyErrorCode.VERSION_CONFLICT);
    }

    private static BusinessException fail(ProxyErrorCode error) {
        return new BusinessException(error, error.getMessage());
    }

    private static BusinessException invalid(String message) {
        return new BusinessException(CommonErrorCode.INVALID_INPUT, message);
    }

    public record Input(Long proxyUserId, LocalDate fromDate, LocalDate toDate, String reason,
            String notifyYn, Long version, Long proxyId) { }

    private record Window(LocalDateTime start, LocalDateTime end, long days) { }
    private record Department(Long parentId, String type) { }
    private record HolidayPeriod(LocalDate start, LocalDate end, String name) { }
}
