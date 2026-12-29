package com.ruda.wcp.module.platform.approval.service;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.module.platform.approval.mapper.MyLineMapper;
import com.ruda.wcp.module.portal.PortalConstants;
import com.ruda.wcp.module.portal.inbox.service.InboxService;
import com.ruda.wcp.global.code.CodeKeys;
import com.ruda.wcp.global.audit.HistoryMapper;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.platform.approval.service.ProxyNotiService
 * 프로그램 목적: 대결의 시작·종료 알림과 대결자 휴직·퇴직에 따른 자동 종료 (화면설계서 APR_LINE_MGT 5.1.2, 5.3)
 * 주요 기능 : 1) 대상 조회  2) 건별 처리(행 잠금 → 이력 확인 → 알림·종료)
 * [주의] 중복 방지는 감사 이력의 action_code 로 판단한다. 대결 행을 먼저 잠가 다중 AP 에서도 한 번만 보낸다.
 * 변경이력
 * 2026.12.29  WCPS    최초작성
 * ============================================================================
 */
@Service // 업무 로직 Bean
@RequiredArgsConstructor
public class ProxyNotiService {
    static final String ACTOR = "SYSTEM_PROXY_NOTI";
    static final String NOTI_START = "NOTI_START";
    private static final String NOTI_END = "NOTI_END";
    private static final String AUTO_END = "AUTO_END";
    private static final int LOOKBACK_DAYS = 7; // 배치가 며칠 멈춰도 종료 알림이 빠지지 않는 범위

    private final JdbcTemplate jdbc;
    private final MyLineMapper members;
    private final HistoryMapper histories;
    private final InboxService inbox;

    /** 진행·예약 중이거나 최근에 끝난 대결 ID. */
    @Transactional(readOnly = true)
    public List<Long> targets() {
        return jdbc.queryForList("SELECT aprv_proxy_id FROM tb_aprv_proxy WHERE status_code='ACTIVE' AND end_at>?",
                Long.class, now().minusDays(LOOKBACK_DAYS));
    }

    /**
     * 메소드명 : process
     * 하는 일  : [3 단계] 대결 1건의 자동 종료·시작 알림·종료 알림 중 지금 해당하는 것을 처리한다. 건별 트랜잭션.
     * @param id 대결 ID
     */
    @Transactional
    public void process(long id) {
        var found = jdbc.query("""
                SELECT user_id,proxy_user_id,start_at,end_at,notify_yn FROM tb_aprv_proxy
                 WHERE aprv_proxy_id=? AND status_code='ACTIVE' FOR UPDATE
                """, (row, index) -> new Proxy(row.getLong(1), row.getLong(2), row.getTimestamp(3).toLocalDateTime(),
                        row.getTimestamp(4).toLocalDateTime(), "Y".equals(row.getString(5))), id);
        if (found.isEmpty()) return;
        Proxy proxy = found.get(0);
        LocalDateTime time = now();
        boolean ended = !proxy.end().isAfter(time);
        if (!ended && members.countActiveUser(proxy.deputy()) != 1) {
            autoEnd(id, proxy, time);
        } else if (ended) {
            announce(id, proxy, NOTI_END, "대결 기간이 끝났습니다.");
        } else if (!proxy.start().isAfter(time)) {
            announce(id, proxy, NOTI_START, "대결 기간이 시작되었습니다.");
        }
    }

    // 원결재자의 휴직은 대결이 필요한 사유이므로 대결자 상태만 본다
    private void autoEnd(long id, Proxy proxy, LocalDateTime time) {
        jdbc.update("""
                UPDATE tb_aprv_proxy SET status_code=?,released_at=?,released_by=?,updated_by=?,version=version+1
                 WHERE aprv_proxy_id=?
                """, proxy.start().isAfter(time) ? "CANCELED" : "ENDED", time, ACTOR, ACTOR, id);
        histories.insertMasterChange(ProxyService.history(id, ACTOR, AUTO_END, "deputy " + proxy.deputy(), null));
        send(proxy.owner(), "대결이 자동 해제되었습니다.", "대결자가 휴직·퇴직 등으로 처리할 수 없어 해제했습니다. 대결자를 다시 지정해 주세요.");
    }

    private void announce(long id, Proxy proxy, String action, String subject) {
        long sent = jdbc.queryForObject("""
                SELECT COUNT(*) FROM tb_master_change_his WHERE target_code=? AND ref_id=? AND action_code=?
                """, Long.class, ProxyService.HISTORY_TARGET, id, action);
        if (sent > 0) return;
        histories.insertMasterChange(ProxyService.history(id, ACTOR, action, "deputy " + proxy.deputy(), null));
        send(proxy.owner(), subject, "결재선·대결 관리에서 내용을 확인해 주세요.");
        if (proxy.notifyDeputy()) send(proxy.deputy(), subject, "결재선·대결 관리에서 맡겨진 대결을 확인해 주세요.");
    }

    private void send(long receiver, String subject, String content) {
        inbox.notify(receiver, CodeKeys.NtcnCategory.APPROVAL, subject, content, PortalConstants.PATH_APPROVAL_LINE, ACTOR);
    }

    private static LocalDateTime now() {
        return LocalDateTime.now(ZoneOffset.UTC);
    }

    private record Proxy(long owner, long deputy, LocalDateTime start, LocalDateTime end, boolean notifyDeputy) { }
}

/* ============================================================================
 * [코드 리뷰] 데이터 흐름: 스케줄러 → 대상 ID → 건별 잠금·판정 → tb_aprv_proxy/이력/알림함.
 * - 개선점: TODO:[개선안] 대상이 많아지면 상태별 조회로 나누고 이미 알린 건을 SQL 에서 제외한다.
 * [초보자 핵심 개념] 1) FOR UPDATE 는 트랜잭션이 끝날 때까지 행을 잠근다. 2) 멱등: 다시 실행해도 결과가 같게 만드는 것.
 * ============================================================================
 */
