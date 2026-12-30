package com.ruda.wcp.module.adminportal.dashboard.service;

import java.time.LocalDateTime;
import java.util.List;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.MaskingUtils;
import com.ruda.wcp.global.util.StringUtils;
import com.ruda.wcp.module.adminportal.dashboard.dto.AdminHomeDtos.Change;
import com.ruda.wcp.module.adminportal.dashboard.dto.AdminHomeDtos.Fact;
import com.ruda.wcp.module.adminportal.dashboard.dto.AdminHomeDtos.Issue;
import com.ruda.wcp.module.adminportal.dashboard.dto.AdminHomeDtos.IssueType;
import com.ruda.wcp.module.adminportal.dashboard.dto.AdminHomeDtos.Severity;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.adminportal.dashboard.service.AdminIssueFactory
 * 프로그램 목적: 조회 결과를 홈 화면의 "이상 징후"·"변경 이력" 항목으로 바꾼다. 개인정보는 여기서 마스킹한다.
 *  - DB 를 읽지 않는 순수 변환이라 종류별 규칙(제목·급한 정도)을 한눈에 볼 수 있다.
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    최초작성
 * ============================================================================
 */
final class AdminIssueFactory {

    private static final int CAUSE_MAX_LENGTH = 200;
    private static final String TARGET_USER = "USER";
    private static final String COUNT_UNIT = "건";

    private AdminIssueFactory() {
    }

    /** 배치 실패(긴급). recentStatuses 는 같은 작업의 최근 실행 상태다. */
    static Issue batchFail(CamelHashMap row, List<String> recentStatuses) {
        long success = recentStatuses.stream().filter("SUCCESS"::equals).count();
        long fail = recentStatuses.stream().filter("FAILED"::equals).count();
        return new Issue(IssueType.BATCH_FAIL, Severity.URGENT, row.getLong("runId"), row.getString("jobNm"),
                org.apache.commons.lang3.StringUtils.truncate(row.getString("message"), CAUSE_MAX_LENGTH), row.getString("traceId"),
                row.getLocalDateTime("startedAt"), List.of(
                        new Fact("작업 코드", row.getString("jobName")),
                        new Fact("최근 " + recentStatuses.size() + "회", "성공 " + success + " / 실패 " + fail)));
    }

    /** 연계 실패(긴급). 대상 시스템별 1건. */
    static Issue integrationFail(CamelHashMap row) {
        return new Issue(IssueType.INTEGRATION_FAIL, Severity.URGENT, null,
                row.getString("systemName") + " 연계 실패 " + row.getInt("totalCount", 0) + COUNT_UNIT, null, null,
                row.getLocalDateTime("lastAt"), List.of(new Fact("시스템 코드", row.getString("systemCode"))));
    }

    /** 잠금 계정(높음). refId 는 잠금 해제 API(/api/unlock)에 넘기는 사용자 ID. */
    static Issue accountLocked(CamelHashMap row) {
        String name = MaskingUtils.maskName(row.getString("userNm"));
        return new Issue(IssueType.ACCOUNT_LOCKED, Severity.HIGH, row.getLong("userId"), "잠금계정 " + name,
                "비밀번호 " + row.getInt("failCount", 0) + "회 연속 실패", null, row.getLocalDateTime("lockedAt"),
                List.of(new Fact("이름", name)));
    }

    /** 조회 사유 미기재(높음). 여러 건을 1개 항목으로 묶는다. rows 는 비어 있지 않아야 한다. */
    static Issue piiNoReason(List<CamelHashMap> rows) {
        List<Fact> facts = rows.stream()
                .map(row -> new Fact(MaskingUtils.maskName(row.getString("userNm")), row.getInt("totalCount", 0) + COUNT_UNIT))
                .toList();
        int total = rows.stream().mapToInt(row -> row.getInt("totalCount", 0)).sum();
        LocalDateTime latest = rows.stream().map(row -> row.getLocalDateTime("lastAt")).max(LocalDateTime::compareTo).orElse(null);
        return new Issue(IssueType.PII_NO_REASON, Severity.HIGH, null, "개인정보 사유 미기재 " + total + COUNT_UNIT,
                "조회 사유 없이 개인정보를 조회한 기록", null, latest, facts);
    }

    /** 비밀번호 만료 임박(주의). */
    static Issue passwordExpiring(int userCount, int withinDays) {
        return new Issue(IssueType.PASSWORD_EXPIRING, Severity.WARN, null, "비밀번호 만료 " + userCount + "명",
                withinDays + "일 안에 비밀번호가 만료됩니다", null, null, List.of());
    }

    /** 예약 공지(예정). */
    static Issue noticeReserved(CamelHashMap row) {
        return new Issue(IssueType.NOTICE_RESERVED, Severity.PLAN, row.getLong("noticeId"), row.getString("noticeTitle"),
                "게시 예약", null, row.getLocalDateTime("publishFrom"), List.of());
    }

    /** 변경 이력 1건. 사용자 대상의 키(로그인 ID)와 처리자 이름은 마스킹한다. */
    static Change change(CamelHashMap row) {
        String targetType = row.getString("targetCode");
        String target = StringUtils.nvl(row.getString("targetNm"), row.getString("targetKey"));
        String actor = row.getString("actorNm") == null ? row.getString("createdBy") : row.getString("actorNm");
        return new Change(row.getLocalDateTime("createdAt"), targetType,
                TARGET_USER.equals(targetType) ? MaskingUtils.maskName(target) : target,
                row.getString("actionCode"), MaskingUtils.maskName(actor));
    }
}

/* ============================================================================
 * [코드 리뷰] 데이터 흐름: CamelHashMap → 종류별 변환 → Issue/Change. 새 이상 징후는 IssueType 과 메서드 1개를 추가한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 정적 메서드: 상태가 없는 변환은 객체를 만들지 않고 클래스 이름으로 부른다.
 * 2) 마스킹 위치: 서버에서 가려야 브라우저 개발자 도구로도 원문을 볼 수 없다.
 * ============================================================================
 */
