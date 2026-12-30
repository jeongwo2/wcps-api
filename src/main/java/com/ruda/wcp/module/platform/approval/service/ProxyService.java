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
import com.ruda.wcp.global.security.LoginUserResolver;
import com.ruda.wcp.module.content.notification.service.AppNotificationSender;
import com.ruda.wcp.global.code.CodeKeys;
import com.ruda.wcp.global.code.PlatformCodes;
import com.ruda.wcp.global.audit.HistoryMapper;

import lombok.RequiredArgsConstructor;

/**
 * 대결 기간은 서울 날짜로 입력받고 DB에는 UTC 기준 포함 시작·미포함 종료를 저장한다.
 * [변경 2026.12.29] 순환·재위임 구분, 재직 검사, 경고, 감사 이력, 지정 알림 추가 (화면설계서 APR_LINE_MGT 1.2·3.2·5.3)
 * [변경 2026.12.29] 저장·검증·목록 조회를 단계별 메서드로 분리 — 동작 변경 없음
 *
 * 용어: owner = 결재를 맡기는 사람(원결재자), deputy = 대신 결재하는 사람(대결자).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProxyService {

    /** 결재 알림에서 이동할 화면 경로 (menu-routes.js 와 같은 값). */
    static final String LINE_MGT_PATH = "/pages/apr/line-mgt.html";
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
    private final LoginUserResolver users;
    private final MyLineMapper members;
    private final HistoryMapper histories;
    private final AppNotificationSender inbox;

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

    /**
     * 대결 목록.
     * @param received true 면 내가 대결자로 받은 목록(상태 필터), false 면 내가 맡긴 목록(기간 필터)
     */
    public Map<String, Object> list(boolean received, String filter, int page, int size) {
        if (page < 1 || size < 1 || size > 100) throw invalid("페이지 범위를 확인해 주세요.");
        long user = users.requireUserId();
        var arguments = new java.util.ArrayList<Object>(); // SQL 의 ? 자리에 순서대로 들어갈 값
        arguments.add(user);
        String condition = received
                ? "p.proxy_user_id=?" + receivedStatusCondition(filter)
                : "p.user_id=?" + ownedPeriodCondition(filter, arguments);

        long total = count(condition, arguments.toArray()); // LIMIT 값을 넣기 전에 전체 건수를 센다
        arguments.add(size);
        arguments.add((page - 1L) * size);
        var list = rows("WHERE " + condition + " ORDER BY p.start_at DESC,p.aprv_proxy_id DESC LIMIT ? OFFSET ?",
                arguments.toArray());
        if (received) {
            list.forEach(row -> toReceivedRow(row, user));
        }
        return Map.of("list", list, "total", total);
    }

    /** 받은 대결의 상태 필터. 고정 문자열만 돌려주므로 SQL 삽입 위험이 없다. */
    private static String receivedStatusCondition(String filter) {
        return switch (filter) {
            case "ALL" -> "";
            case "ACTIVE" -> " AND p.status_code='ACTIVE' AND p.start_at<=UTC_TIMESTAMP(3) AND p.end_at>UTC_TIMESTAMP(3)";
            case "SCHEDULED" -> " AND p.status_code='ACTIVE' AND p.start_at>UTC_TIMESTAMP(3)";
            case "ACTIVE,SCHEDULED" -> " AND p.status_code='ACTIVE' AND p.end_at>UTC_TIMESTAMP(3)";
            case "ENDED" -> " AND (p.status_code<>'ACTIVE' OR p.end_at<=UTC_TIMESTAMP(3))";
            default -> throw invalid("대결 상태를 확인해 주세요.");
        };
    }

    /** 맡긴 대결의 조회 기간 필터(최근 1년·3년·전체). 기간 값은 arguments 에 추가한다. */
    private static String ownedPeriodCondition(String filter, List<Object> arguments) {
        if ("ALL".equals(filter)) {
            return "";
        }
        int years = switch (filter) {
            case "1Y" -> 1;
            case "3Y" -> 3;
            default -> throw invalid("조회 기간을 확인해 주세요.");
        };
        arguments.add(now().minusYears(years));
        return " AND p.end_at>?";
    }

    /** 받은 대결 1건: 처리 대기 건수를 붙이고, 맡긴 사람의 사유는 숨긴다. */
    private void toReceivedRow(Map<String, Object> row, long deputy) {
        long owner = ((Number) row.get("user_id")).longValue();
        row.put("wait_cnt", "ACTIVE".equals(row.get("disp_status")) ? waiting(owner, deputy) : 0);
        row.remove("reason");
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

    /** 대결 등록(id=null) 또는 수정. 검증에 실패하면 아무것도 저장하지 않는다. */
    @Transactional
    public Map<String, Object> save(Long id, Input input) {
        long owner = users.requireUserId();
        Map<String, Object> previous = id == null ? Map.of() : owned(owner, id);
        Input filled = fillDefaults(input, previous, id);
        lockUsers(owner, filled.proxyUserId());
        Window window = validate(owner, filled, id);

        String login = users.loginId();
        boolean created = id == null;
        Long savedId = id;
        if (created) {
            savedId = insertProxy(owner, filled, window, login);
        } else {
            updateProxy(owner, id, filled, window, login);
        }
        recordSaved(savedId, login, created, filled);
        notifySaved(previous, created, filled);
        return owned(owner, savedId);
    }

    /**
     * 비어 있는 입력을 채운다. 진행 중인 대결은 종료일·사유만 보내도 되도록 기존 값을 사용하고,
     * 알림 여부를 생략하면 'Y'(알림 보냄)로 처리한다.
     */
    private static Input fillDefaults(Input input, Map<String, Object> previous, Long id) {
        Long deputy = input.proxyUserId();
        LocalDate fromDate = input.fromDate();
        String notifyYn = input.notifyYn();
        if ("ACTIVE".equals(previous.get("disp_status"))) {
            if (deputy == null) deputy = ((Number) previous.get("proxy_user_id")).longValue();
            if (fromDate == null) fromDate = (LocalDate) previous.get("from_date");
            if (notifyYn == null) notifyYn = (String) previous.get("notify_yn");
        }
        if (notifyYn == null) notifyYn = "Y";
        return new Input(deputy, fromDate, input.toDate(), input.reason(), notifyYn, input.version(), id);
    }

    /** [주의] 두 사람의 행을 ID 순으로 잠근다. 서로를 동시에 지정해도 같은 순서로 검사해 교착·중복을 막는다. */
    private void lockUsers(long owner, Long deputy) {
        jdbc.queryForList("SELECT user_id FROM tb_user WHERE user_id IN (?,?) ORDER BY user_id FOR UPDATE",
                owner, deputy);
    }

    private Long insertProxy(long owner, Input input, Window window, String login) {
        jdbc.update("""
                INSERT INTO tb_aprv_proxy(user_id,proxy_user_id,start_at,end_at,reason,notify_yn,created_by,updated_by)
                VALUES (?,?,?,?,?,?,?,?)
                """, owner, input.proxyUserId(), window.start(), window.end(), input.reason(), input.notifyYn(), login, login);
        return jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    /** version 이 같고 아직 끝나지 않은 본인 대결만 수정한다. */
    private void updateProxy(long owner, long id, Input input, Window window, String login) {
        requireCurrentVersion(jdbc.update("""
                UPDATE tb_aprv_proxy SET proxy_user_id=?,start_at=?,end_at=?,reason=?,notify_yn=?,updated_by=?,version=version+1
                 WHERE aprv_proxy_id=? AND user_id=? AND version=? AND status_code='ACTIVE' AND end_at>?
                """, input.proxyUserId(), window.start(), window.end(), input.reason(), input.notifyYn(), login,
                id, owner, input.version(), now()));
    }

    /** 등록·수정 감사 이력. */
    private void recordSaved(long id, String login, boolean created, Input input) {
        record(id, login, created ? "CREATE" : "UPDATE", input.proxyUserId() + " " + input.fromDate() + "~" + input.toDate(),
                input.reason());
        // 시작일에 지정하면 지정 알림이 곧 시작 알림이므로 배치가 다시 보내지 않게 표시한다
        if (created && !input.fromDate().isAfter(LocalDate.now(SEOUL))) {
            record(id, login, ProxyNotiService.NOTI_START, "deputy " + input.proxyUserId(), null);
        }
    }

    /** 대결자가 바뀌면 이전 대결자에게 해제를, 새(또는 기존) 대결자에게 지정·변경을 알린다. */
    private void notifySaved(Map<String, Object> previous, boolean created, Input input) {
        boolean deputyChanged = !created && ((Number) previous.get("proxy_user_id")).longValue() != input.proxyUserId();
        if (deputyChanged && "Y".equals(previous.get("notify_yn"))) {
            tell(((Number) previous.get("proxy_user_id")).longValue(), "대결 지정이 해제되었습니다.",
                    "맡겨진 대결이 해제되었습니다.");
        }
        if ("Y".equals(input.notifyYn())) {
            String subject = created || deputyChanged ? "대결자로 지정되었습니다." : "대결 내용이 변경되었습니다.";
            tell(input.proxyUserId(), subject, input.fromDate() + " ~ " + input.toDate() + " 기간의 결재를 대신 처리할 수 있습니다.");
        }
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

    /**
     * 저장 전 검증. 위에서부터 순서대로 검사하고 처음 어긋난 항목의 오류를 던진다.
     * @return DB 에 저장할 UTC 기간
     */
    private Window validate(long owner, Input input, Long id) {
        Map<String, Object> previous = id == null ? Map.of() : owned(owner, id);
        boolean active = "ACTIVE".equals(previous.get("disp_status"));

        requireValidInput(input);
        if (owner == input.proxyUserId()) throw fail(ProxyErrorCode.INVALID_USER); // 본인은 대결자가 될 수 없다
        Window window = requireAllowedPeriod(input, active);
        if (id != null) {
            requireEditable(previous, input, window);
        }
        if (members.countActiveUser(input.proxyUserId()) != 1) throw fail(ProxyErrorCode.INVALID_USER); // 재직 중인 사용자만
        requireNoOverlap(owner, id, window);
        requireNoRedelegation(owner, input.proxyUserId(), window);
        return window;
    }

    /** 필수값과 길이·코드값 검사. */
    private static void requireValidInput(Input input) {
        boolean missing = input.fromDate() == null || input.toDate() == null || input.proxyUserId() == null;
        boolean reasonTooLong = input.reason() != null && input.reason().length() > 200;
        boolean badNotifyYn = input.notifyYn() != null && !("Y".equals(input.notifyYn()) || "N".equals(input.notifyYn()));
        if (missing || reasonTooLong || badNotifyYn) {
            throw invalid("대결자, 기간, 사유 및 알림 여부를 확인해 주세요.");
        }
    }

    /** 지난 날짜 금지, 최대 30일, 90일 이내 시작. 진행 중인 대결은 시작일이 과거여도 된다. */
    private static Window requireAllowedPeriod(Input input, boolean active) {
        LocalDate today = LocalDate.now(SEOUL);
        long days = ChronoUnit.DAYS.between(input.fromDate(), input.toDate()) + 1;
        if ((!active && input.fromDate().isBefore(today)) || input.toDate().isBefore(today)) {
            throw fail(ProxyErrorCode.PAST_DATE);
        }
        if (days < 1 || days > MAX_DAYS || input.fromDate().isAfter(today.plusDays(MAX_ADVANCE_DAYS))) {
            throw fail(ProxyErrorCode.INVALID_PERIOD);
        }
        // 종료일 다음 날 0시를 '미포함 종료' 시각으로 저장한다
        return new Window(utc(input.fromDate()), utc(input.toDate().plusDays(1)), days);
    }

    /** 끝난 대결은 수정할 수 없고, 진행 중인 대결은 대결자·시작일·알림 여부를 바꿀 수 없다. */
    private static void requireEditable(Map<String, Object> previous, Input input, Window window) {
        boolean active = "ACTIVE".equals(previous.get("disp_status"));
        if (!active) {
            if (!"SCHEDULED".equals(previous.get("disp_status"))) throw fail(ProxyErrorCode.INVALID_STATE);
            return;
        }
        boolean deputyChanged = ((Number) previous.get("proxy_user_id")).longValue() != input.proxyUserId();
        boolean startChanged = !window.start().equals(asTime(previous.get("start_at")));
        boolean notifyChanged = input.notifyYn() != null && !input.notifyYn().equals(previous.get("notify_yn"));
        if (deputyChanged || startChanged || notifyChanged) {
            throw fail(ProxyErrorCode.INVALID_STATE);
        }
    }

    /** 같은 기간에 내가 맡긴 다른 대결이 있으면 안 된다(수정 중인 자기 자신은 제외). */
    private void requireNoOverlap(long owner, Long id, Window window) {
        if (count("user_id=? AND aprv_proxy_id<>? AND status_code='ACTIVE' AND start_at<? AND end_at>?",
                owner, id == null ? 0 : id, window.end(), window.start()) > 0) {
            throw fail(ProxyErrorCode.OVERLAP);
        }
    }

    /**
     * 대결자가 같은 기간에 자기 결재를 또 맡겼으면 거부한다. 나에게 맡겼으면 순환(CYCLE), 제3자면 재위임(CHAIN)이다.
     * [변경 2026.12.29] 내가 남의 대결자인 경우는 거부하지 않고 check() 경고로 안내한다(설계 5.3).
     */
    private void requireNoRedelegation(long owner, long deputy, Window window) {
        var delegated = jdbc.queryForList("""
                SELECT proxy_user_id FROM tb_aprv_proxy
                 WHERE user_id=? AND status_code='ACTIVE' AND start_at<? AND end_at>?
                """, Long.class, deputy, window.end(), window.start());
        if (!delegated.isEmpty()) {
            throw fail(delegated.contains(owner) ? ProxyErrorCode.CYCLE : ProxyErrorCode.CHAIN);
        }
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
        inbox.notify(receiver, CodeKeys.NtcnCategory.APPROVAL, subject, content, LINE_MGT_PATH);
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
