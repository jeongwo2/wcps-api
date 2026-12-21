package com.ruda.wcp.module.access.usergroup.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.JsonUtils;
import com.ruda.wcp.module.access.usergroup.UserGroupErrorCode;
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminRequests.SyncRule;
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminResponses.GroupTypes;
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminResponses.RulePreview;
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminResponses.SyncPerson;
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminResponses.SyncPreview;
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminResponses.SyncResult;
import com.ruda.wcp.module.access.usergroup.mapper.UserGroupAdminMapper;
import com.ruda.wcp.shared.history.HistoryRecorder;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.usergroup.service.UserGroupSyncService
 * 프로그램 목적: 인사연동(ORG) 사용자 그룹의 구성원을 편입규칙(부서·직책·직급·겸직)에 맞게 동기화한다.
 *  - 업무 설명: 규칙에 맞는 재직(ACTIVE) 사용자를 편입(AUTO, 시작일=기준일), 규칙에서 빠진 사용자를 제외(종료일=기준일-1,
 *               시작 전이면 삭제)한다. 그룹 행 잠금으로 같은 그룹의 동시 동기화를 직렬화하고, 같은 날 재실행해도 결과가 같다(멱등).
 *  - 권한 검사는 호출하는 쪽(UserGroupAdminService 의 API 경로, 배치는 시스템 실행)이 한다.
 * 변경이력: 2026.12.14  WCPS    최초작성
 * ============================================================================
 */
@Slf4j
@Service // 업무 서비스
@RequiredArgsConstructor // final 필드 생성자 주입
public class UserGroupSyncService {

    private static final String JOIN = "JOIN";
    private static final String LEAVE = "LEAVE";
    private static final String JOIN_AUTO = "AUTO";
    private static final String JOIN_REASON = "규칙 일치(동기화)";
    private static final int PREVIEW_SAMPLE_MAX = 100;
    static final String ACTION_SYNC = "SYNC";

    private final UserGroupAdminMapper adminMapper;
    private final HistoryRecorder historyRecorder;

    /** 저장 전 규칙으로 대상 인원을 미리 본다(저장하지 않음). */
    public RulePreview previewRule(SyncRule rule, LocalDate baseDate) {
        Set<Long> targets = resolveTargets(rule, baseDate);
        List<SyncPerson> sample = briefs(targets.stream().limit(PREVIEW_SAMPLE_MAX).toList(), JOIN);
        return new RulePreview(targets.size(), sample);
    }

    /** 저장된 규칙 기준 편입·제외 대상 미리보기. */
    public SyncPreview previewGroup(Long groupId, LocalDate baseDate) {
        CamelHashMap group = adminMapper.selectDetail(groupId, baseDate)
                .orElseThrow(() -> new BusinessException(UserGroupErrorCode.GROUP_NOT_FOUND));
        SyncRule rule = readRule(group.getString("syncRuleJson"));
        Diff diff = diff(groupId, rule, baseDate);
        Set<Long> affected = new HashSet<>(diff.join());
        affected.addAll(diff.leave().keySet());
        return new SyncPreview(baseDate, diff.current().size(), diff.target().size(),
                briefs(diff.join().stream().limit(PREVIEW_SAMPLE_MAX).toList(), JOIN),
                briefs(diff.leave().keySet().stream().limit(PREVIEW_SAMPLE_MAX).toList(), LEAVE), affected.size());
    }

    /**
     * 동기화 1건 실행. 호출 단위가 하나의 트랜잭션이므로 배치는 그룹마다 이 메서드를 호출해 서로 독립시킨다.
     * @param actor 처리자 로그인 ID (배치는 SYSTEM)
     * @throws BusinessException UG_001 그룹 없음, UG_020 인사연동 그룹 아님, UG_005 사용 중지, UG_015 규칙 없음
     */
    @Transactional
    public SyncResult syncOne(Long groupId, LocalDate baseDate, String actor, String reason) {
        CamelHashMap group = adminMapper.selectGroupForUpdate(groupId)
                .orElseThrow(() -> new BusinessException(UserGroupErrorCode.GROUP_NOT_FOUND)); // 그룹 행 잠금
        if (!GroupTypes.ORG.equals(group.getString("groupTypeCode"))) {
            throw new BusinessException(UserGroupErrorCode.NOT_ORG_GROUP);
        }
        if (!"Y".equals(group.getString("useYn"))) {
            throw new BusinessException(UserGroupErrorCode.GROUP_INACTIVE);
        }
        Diff diff = diff(groupId, readRule(group.getString("syncRuleJson")), baseDate);
        LocalDate closeDate = baseDate.minusDays(1);
        for (Long userId : diff.join()) {
            CamelHashMap member = new CamelHashMap().set("groupId", groupId).set("userId", userId).set("validFrom", baseDate)
                    .set("validTo", null).set("joinTypeCode", JOIN_AUTO).set("joinReason", JOIN_REASON).set("actor", actor);
            adminMapper.insertMember(member);
        }
        for (Map.Entry<Long, CamelHashMap> leave : diff.leave().entrySet()) {
            Long memberId = leave.getValue().getLong("userGroupMemberId");
            LocalDate from = leave.getValue().getLocalDate("validFrom");
            if (from != null && !from.isBefore(baseDate)) {
                adminMapper.deleteMember(groupId, memberId); // 아직 시작 전 편입은 흔적 없이 삭제
            } else {
                adminMapper.closeMember(groupId, memberId, closeDate, actor);
            }
        }
        adminMapper.updateLastSync(groupId, actor);
        int version = adminMapper.selectGroupForUpdate(groupId).map(g -> g.getInt("version", 0)).orElse(0);
        historyRecorder.recordMasterChange("USER_GROUP", group.getString("groupCode"), groupId, ACTION_SYNC, null,
                "[" + reason + "] 편입 " + diff.join().size() + " / 제외 " + diff.leave().size());
        log.info("[사용자그룹] 동기화 완료: groupId={}, join={}, leave={}", groupId, diff.join().size(), diff.leave().size());
        return new SyncResult(diff.join().size(), diff.leave().size(), version);
    }

    /** 사용 중인 모든 인사연동 그룹 ID (배치용). */
    public List<Long> findOrgGroupIds() {
        return adminMapper.selectOrgGroupIds();
    }

    // ------------------------------------------------------------------ 내부

    /** 규칙을 해석한 대상 user_id 집합 (부서는 하위 포함 옵션에 따라 확장). */
    Set<Long> resolveTargets(SyncRule rule, LocalDate baseDate) {
        if (rule == null || rule.deptIds() == null || rule.deptIds().isEmpty()) {
            throw new BusinessException(UserGroupErrorCode.SYNC_RULE_INVALID);
        }
        List<Long> deptIds = rule.deptIds();
        if (rule.includeSub()) {
            List<String> paths = adminMapper.selectDeptPathStrings(rule.deptIds()).stream().filter(p -> p != null).toList();
            if (!paths.isEmpty()) {
                List<Long> expanded = new ArrayList<>(adminMapper.selectDeptIdsUnder(paths));
                expanded.addAll(deptIds);
                deptIds = expanded.stream().distinct().toList();
            }
        }
        return new HashSet<>(adminMapper.selectSyncTargets(deptIds, rule.includeConcurrent(), rule.dutyCodes(), rule.positionCodes(), baseDate));
    }

    private Diff diff(Long groupId, SyncRule rule, LocalDate baseDate) {
        Set<Long> target = resolveTargets(rule, baseDate);
        Map<Long, CamelHashMap> current = new LinkedHashMap<>();
        for (CamelHashMap row : adminMapper.selectActiveMembers(groupId, baseDate)) {
            current.putIfAbsent(row.getLong("userId"), row);
        }
        List<Long> join = target.stream().filter(u -> !current.containsKey(u)).sorted().toList();
        Map<Long, CamelHashMap> leave = new LinkedHashMap<>();
        current.forEach((userId, row) -> {
            if (!target.contains(userId)) {
                leave.put(userId, row);
            }
        });
        return new Diff(target, current, join, leave);
    }

    private List<SyncPerson> briefs(List<Long> userIds, String change) {
        if (userIds.isEmpty()) {
            return List.of();
        }
        return adminMapper.selectUserBriefs(userIds).stream()
                .map(r -> new SyncPerson(r.getLong("userId"), r.getString("loginId"), r.getString("userNm"), r.getString("deptNm"), change))
                .toList();
    }

    private SyncRule readRule(String json) {
        SyncRule rule = json == null || json.isBlank() ? null : JsonUtils.fromJson(json, SyncRule.class);
        if (rule == null) {
            throw new BusinessException(UserGroupErrorCode.SYNC_RULE_INVALID);
        }
        return rule;
    }

    private record Diff(Set<Long> target, Map<Long, CamelHashMap> current, List<Long> join, Map<Long, CamelHashMap> leave) {
    }
}
