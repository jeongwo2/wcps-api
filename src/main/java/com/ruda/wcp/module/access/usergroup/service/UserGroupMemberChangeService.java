package com.ruda.wcp.module.access.usergroup.service;

import java.time.LocalDate;
import java.util.Objects;

import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.util.ListUtils;
import com.ruda.wcp.module.access.usergroup.UserGroupErrorCode;
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminRequests;
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminRequests.MemberAdd;
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminRequests.MemberExclude;
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminRequests.MemberUpdate;
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminResponses;
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminResponses.GroupTypes;
import com.ruda.wcp.module.access.usergroup.mapper.UserGroupAdminMapper;
import com.ruda.wcp.global.security.AdministratorChecker;
import com.ruda.wcp.global.audit.HistoryRecorder;

import lombok.RequiredArgsConstructor;

import static com.ruda.wcp.module.access.usergroup.service.UserGroupCodes.TARGET_CODE;
import static com.ruda.wcp.module.access.usergroup.service.UserGroupCodes.HISTORY_VALUE_MAX;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.usergroup.service.UserGroupMemberChangeService
 * 프로그램 목적: 사용자 그룹 구성원 변경(편입·기간 수정·제외·정리)과 인사연동 동기화 실행
 *  - 업무 설명: 인사연동(ORG) 그룹의 구성원은 동기화로만 바뀐다. 구성원 기간은 그룹 유효기간 안으로 보정하고 같은 사용자의 기간 겹침은 허용하지 않는다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 구성원 변경 반영  2) 비활성 구성원 일괄 제외  3) 동기화 실행  4) 그룹 복사 시 구성원 복사
 * 코딩 순서 : ① 변경 반영 ② 비활성 제외 ③ 동기화 ④ 기간 검사
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * 2026.12.14  WCPS    최초작성
 * 2026.12.22  WCPS    UserGroupAdminService(590줄)를 책임별로 분리 — 동작·API 변경 없음
 * ============================================================================
 */
@Service // 업무 서비스
@RequiredArgsConstructor // final 필드 생성자 주입
public class UserGroupMemberChangeService {

    private static final String JOIN_MANUAL = "MAN";
    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final LocalDate MIN_DATE = LocalDate.of(1900, 1, 1);
    private static final LocalDate MAX_DATE = LocalDate.of(9999, 12, 31);
    private static final String ACTION_EXCLUDE = "EXCLUDE_INACT";

    private final UserGroupAdminMapper adminMapper;
    private final UserGroupSyncService syncService;
    private final AdministratorChecker administratorChecker;
    private final HistoryRecorder historyRecorder;
    private final UserGroupGuard guard;

    // ------------------------------------------------------------------ 구성원 변경

    /** 구성원 변경 적용. ORG 그룹은 직접 변경 금지(UG_011). */
    @Transactional // 저장 서비스의 트랜잭션에 참여
    public void applyMemberChanges(Long groupId, String groupType, LocalDate groupFrom, LocalDate groupTo,
            GroupAdminRequests.MemberChanges changes, LocalDate today, String actor) {
        if (changes == null || (ObjectUtils.isEmpty(changes.add()) && ObjectUtils.isEmpty(changes.update()) && ObjectUtils.isEmpty(changes.exclude()))) {
            return;
        }
        if (GroupTypes.ORG.equals(GroupTypes.normalize(groupType))) {
            throw new BusinessException(UserGroupErrorCode.ORG_LOCKED);
        }
        for (MemberAdd add : ListUtils.emptyIfNull(changes.add())) {
            if (adminMapper.countUsableUser(add.userId()) == 0) {
                throw new BusinessException(UserGroupErrorCode.MEMBER_NOT_FOUND);
            }
            LocalDate to = clampToGroup(add.validFrom(), add.validTo(), groupFrom, groupTo);
            checkOverlap(groupId, add.userId(), add.validFrom(), to, null);
            adminMapper.insertMember(new CamelHashMap().set("groupId", groupId).set("userId", add.userId())
                    .set("validFrom", add.validFrom()).set("validTo", to).set("joinTypeCode", JOIN_MANUAL)
                    .set("joinReason", add.joinReason()).set("actor", actor));
        }
        for (MemberUpdate update : ListUtils.emptyIfNull(changes.update())) {
            CamelHashMap member = requireMember(groupId, update.userGroupMemberId());
            LocalDate to = clampToGroup(update.validFrom(), update.validTo(), groupFrom, groupTo);
            checkOverlap(groupId, member.getLong("userId"), update.validFrom(), to, update.userGroupMemberId());
            adminMapper.updateMemberPeriod(groupId, update.userGroupMemberId(), update.validFrom(), to, actor);
        }
        for (MemberExclude exclude : ListUtils.emptyIfNull(changes.exclude())) {
            CamelHashMap member = requireMember(groupId, exclude.userGroupMemberId());
            LocalDate date = exclude.excludeDate() != null ? exclude.excludeDate() : today;
            LocalDate currentTo = member.getLocalDate("validTo");
            if (currentTo != null && currentTo.isBefore(date)) {
                continue; // 이미 종료된 편입
            }
            closeOrDelete(groupId, exclude.userGroupMemberId(), member.getLocalDate("validFrom"), date, actor);
        }
    }

    /**
     * 메소드명 : copyMembers
     * 하는 일  : 원본 그룹의 현재 유효한 구성원을 새 그룹에 오늘 시작으로 복사한다(수동 편입, 사유 "그룹 복사").
     * @param sourceId 원본 그룹 ID
     * @param newId    새 그룹 ID
     * @param today    기준일(시작일)
     * @param actor    처리자 로그인 ID
     * <pre>
     *  [사용처] UserGroupAdminService.copy
     * </pre>
     */
    @Transactional // 저장 서비스의 트랜잭션에 참여
    public void copyMembers(Long sourceId, Long newId, LocalDate today, String actor) {
        for (CamelHashMap member : adminMapper.selectActiveMembers(sourceId, today)) {
            adminMapper.insertMember(new CamelHashMap().set("groupId", newId).set("userId", member.getLong("userId"))
                    .set("validFrom", today).set("validTo", member.getLocalDate("validTo")).set("joinTypeCode", JOIN_MANUAL)
                    .set("joinReason", "그룹 복사").set("actor", actor));
        }
    }

    /** 퇴사·휴직·정지 구성원 일괄 제외(수동 그룹만). */
    @Transactional
    public GroupAdminResponses.ExcludeResult excludeInactive(Long groupId, GroupAdminRequests.ExcludeInactive request) {
        String actor = administratorChecker.requireAdministrator();
        CamelHashMap group = guard.lockAndCheckVersion(groupId, request.version());
        if (GroupTypes.ORG.equals(group.getString("groupTypeCode"))) {
            throw new BusinessException(UserGroupErrorCode.ORG_LOCKED);
        }
        LocalDate today = DateTimeUtils.today();
        int count = 0;
        for (CamelHashMap member : adminMapper.selectActiveMembers(groupId, today)) {
            if (!STATUS_ACTIVE.equals(member.getString("userStatusCode"))) {
                closeOrDelete(groupId, member.getLong("userGroupMemberId"), member.getLocalDate("validFrom"), today, actor);
                count++;
            }
        }
        if (adminMapper.touchVersion(groupId, request.version(), actor) == 0) {
            throw new BusinessException(UserGroupErrorCode.VERSION_CONFLICT);
        }
        historyRecorder.recordMasterChange(TARGET_CODE, group.getString("groupCode"), groupId, ACTION_EXCLUDE, null,
                StringUtils.truncate("[" + request.reason() + "] " + count + "명 제외", HISTORY_VALUE_MAX));
        return new GroupAdminResponses.ExcludeResult(count, request.version() + 1);
    }

    /** 동기화 실행(수동). */
    public GroupAdminResponses.SyncResult sync(Long groupId, GroupAdminRequests.SyncRun request) {
        String actor = administratorChecker.requireAdministrator();
        guard.requireExists(groupId);
        return syncService.syncOne(groupId, Objects.requireNonNullElseGet(request.baseDate(), DateTimeUtils::today), actor, request.reason());
    }

    /** 편입 시작일이 제외일 이후(또는 같음)면 행 삭제, 아니면 제외일 전날로 종료한다. */
    private void closeOrDelete(Long groupId, Long memberId, LocalDate from, LocalDate date, String actor) {
        if (from != null && !from.isBefore(date)) {
            adminMapper.deleteMember(groupId, memberId);
        } else {
            adminMapper.closeMember(groupId, memberId, date.minusDays(1), actor);
        }
    }

    private CamelHashMap requireMember(Long groupId, Long memberId) {
        return adminMapper.selectMember(groupId, memberId)
                .orElseThrow(() -> new BusinessException(UserGroupErrorCode.MEMBER_NOT_FOUND));
    }

    /** 편입기간 검증: 종료일은 시작일 이후, 시작일은 그룹기간 안, 종료일은 그룹 종료일로 제한한다. */
    private LocalDate clampToGroup(LocalDate from, LocalDate to, LocalDate groupFrom, LocalDate groupTo) {
        boolean invalid = (to != null && to.isBefore(from)) || (groupFrom != null && from.isBefore(groupFrom))
                || (groupTo != null && from.isAfter(groupTo));
        if (invalid) {
            throw new BusinessException(UserGroupErrorCode.MEMBER_PERIOD_INVALID);
        }
        return groupTo != null && (to == null || to.isAfter(groupTo)) ? groupTo : to;
    }

    private void checkOverlap(Long groupId, Long userId, LocalDate from, LocalDate to, Long excludeId) {
        LocalDate end = to != null ? to : MAX_DATE;
        if (adminMapper.countMemberOverlap(groupId, userId, from, end, excludeId, MIN_DATE, MAX_DATE) > 0) {
            throw new BusinessException(UserGroupErrorCode.MEMBER_OVERLAP);
        }
    }
}
