package com.ruda.wcp.module.access.usergroup.service;

import java.time.LocalDate;

import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.util.JsonUtils;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.access.usergroup.UserGroupErrorCode;
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminRequests;
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminRequests.Save;
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminRequests.SyncRule;
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminResponses;
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminResponses.GroupTypes;
import com.ruda.wcp.module.access.usergroup.mapper.UserGroupAdminMapper;
import com.ruda.wcp.module.access.usergroup.mapper.UserGroupMapper;
import com.ruda.wcp.global.security.AdministratorChecker;
import com.ruda.wcp.global.audit.HistoryRecorder;

import lombok.RequiredArgsConstructor;

import static com.ruda.wcp.module.access.usergroup.service.UserGroupCodes.TARGET_CODE;
import static com.ruda.wcp.module.access.usergroup.service.UserGroupCodes.HISTORY_VALUE_MAX;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.usergroup.service.UserGroupAdminService
 * 프로그램 목적: 사용자 그룹 관리(UAM_USER_GRP) 저장 업무 - 원스톱 저장·복사·삭제 (조회는 UserGroupAdminQueryService)
 *  - 업무 설명: 그룹 기본정보·연결 역할·구성원 변경을 한 트랜잭션으로 저장한다(그룹 행 잠금 → 버전 확인 → 변경 → 이력).
 *    인사연동(ORG) 그룹의 구성원은 동기화로만 바뀌고, 시스템 관리자(SYS) 역할은 그룹에 연결할 수 없다.
 *  - 권한: 최고관리자(AdministratorChecker)만 호출. 호출자가 모두 최고관리자라 권한 상향 검사는 두지 않는다 [확인 필요].
 * 주요 기능: 1) 조회 2) create/update(원스톱 저장) 3) copy 4) excludeInactive 5) delete 6) getEffectivePerms 7) export
 * 변경이력: 2026.12.14  WCPS    최초작성
 * 2026.12.22  WCPS    조회·역할 연결·구성원 변경을 별도 서비스로 분리 — 동작·API 변경 없음
 * ============================================================================
 */
@Service // 업무 서비스
@RequiredArgsConstructor // final 필드 생성자 주입
public class UserGroupAdminService {

    private static final int RULE_DEPT_MAX = 20;
    private static final String ACTION_CREATE = "CREATE";
    private static final String ACTION_UPDATE = "UPDATE";
    private static final String ACTION_DELETE = "DELETE";
    private static final String ACTION_COPY = "COPY";

    private final UserGroupAdminMapper adminMapper;
    private final UserGroupMapper groupMapper;
    private final AdministratorChecker administratorChecker;
    private final HistoryRecorder historyRecorder;
    private final UserGroupGuard guard;
    private final UserGroupRoleLinkService roleLinkService;
    private final UserGroupMemberChangeService memberChangeService;

    // ------------------------------------------------------------------ [3 단계] 핵심 저장

    /**
     * 메소드명 : create
     * 하는 일  : 그룹 등록 + (선택) 역할 연결·구성원 편입을 한 트랜잭션으로 처리한다.
     * @throws BusinessException UG_019 코드 없음, UG_002 코드 중복, UG_015/016/004 규칙·기간 오류, UG_008 보호 역할
     */
    @Transactional
    public GroupAdminResponses.Created create(Save request) {
        String actor = administratorChecker.requireAdministrator();
        if (request.grpCode() == null || request.grpCode().isBlank()) {
            throw new BusinessException(UserGroupErrorCode.CODE_REQUIRED);
        }
        if (groupMapper.countByCode(request.grpCode(), null) > 0) {
            throw new BusinessException(UserGroupErrorCode.GROUP_CODE_DUPLICATED);
        }
        validateGroupFields(request);
        String useYn = request.useYn() == null ? YesNo.Y : request.useYn();
        CamelHashMap group = groupParam(null, request.grpCode(), request, request.grpTypeCode(), useYn, actor);
        adminMapper.insertGroup(group);
        Long groupId = group.getLong("userGroupId");
        LocalDate today = DateTimeUtils.today();
        roleLinkService.applyRoleChanges(groupId, request.roleChanges(), today, actor);
        memberChangeService.applyMemberChanges(groupId, request.grpTypeCode(), request.validFrom(), request.validTo(), request.memberChanges(), today, actor);
        historyRecorder.recordMasterChange(TARGET_CODE, request.grpCode(), groupId, ACTION_CREATE, null,
                StringUtils.truncate("[" + request.changeReason() + "] " + request.grpNm(), HISTORY_VALUE_MAX));
        return new GroupAdminResponses.Created(groupId, 0);
    }

    /**
     * 메소드명 : update
     * 하는 일  : 그룹 기본정보·역할·구성원 변경 원스톱 저장.
     *  [1] 그룹 행 잠금·버전 확인 → [2] 만료 재활성화·유형 변경 검사 → [3] 종료일 단축 시 구성원 기간 보정 → [4] 역할 → [5] 구성원 → [6] 이력
     * @throws BusinessException UG_014 버전 충돌, UG_009 만료 재활성화, UG_012 유형 변경 불가, UG_011 ORG 구성원 변경 등
     */
    @Transactional
    public GroupAdminResponses.Saved update(Long groupId, Save request) {
        String actor = administratorChecker.requireAdministrator();
        CamelHashMap current = guard.lockAndCheckVersion(groupId, request.version());
        validateGroupFields(request);
        LocalDate today = DateTimeUtils.today();
        String storedType = current.getString("groupTypeCode");
        String useYn = request.useYn() == null ? current.getString("useYn") : request.useYn();
        checkReactivation(current, request, useYn, today);
        String requestedType = request.grpTypeCode();
        boolean typeChanged = !requestedType.equals(GroupTypes.normalize(storedType));
        if (typeChanged && adminMapper.countAllMembers(groupId) > 0) {
            throw new BusinessException(UserGroupErrorCode.TYPE_CHANGE_NOT_ALLOWED);
        }
        String saveType = typeChanged ? requestedType : storedType; // 기존 PROJECT 등은 MAN 으로 보고 원래 값을 유지
        int clamped = clampMembers(groupId, current.getLocalDate("validTo"), request.validTo(), actor);
        CamelHashMap group = groupParam(groupId, current.getString("groupCode"), request, saveType, useYn, actor);
        if (adminMapper.updateGroup(group, request.version()) == 0) {
            throw new BusinessException(UserGroupErrorCode.VERSION_CONFLICT);
        }
        int roleChanged = roleLinkService.applyRoleChanges(groupId, request.roleChanges(), today, actor);
        memberChangeService.applyMemberChanges(groupId, saveType, request.validFrom(), request.validTo(), request.memberChanges(), today, actor);
        historyRecorder.recordMasterChange(TARGET_CODE, current.getString("groupCode"), groupId, ACTION_UPDATE,
                StringUtils.truncate(current.getString("groupNm"), HISTORY_VALUE_MAX),
                StringUtils.truncate("[" + request.changeReason() + "] " + request.grpNm(), HISTORY_VALUE_MAX));
        int affected = roleChanged > 0 ? adminMapper.countActiveMembers(groupId, today) : 0;
        return new GroupAdminResponses.Saved(groupId, request.version() + 1, affected, clamped);
    }

    /** 그룹 복사: 기본정보·활성 역할 연결(+선택 구성원)을 새 코드로 복제. */
    @Transactional
    public GroupAdminResponses.Created copy(Long sourceId, GroupAdminRequests.Copy request) {
        String actor = administratorChecker.requireAdministrator();
        CamelHashMap source = adminMapper.selectGroupForUpdate(sourceId)
                .orElseThrow(() -> new BusinessException(UserGroupErrorCode.GROUP_NOT_FOUND));
        if (groupMapper.countByCode(request.grpCode(), null) > 0) {
            throw new BusinessException(UserGroupErrorCode.GROUP_CODE_DUPLICATED);
        }
        LocalDate today = DateTimeUtils.today();
        CamelHashMap group = new CamelHashMap().set("groupCode", request.grpCode()).set("groupNm", request.grpNm())
                .set("groupTypeCode", source.getString("groupTypeCode")).set("bizDivCode", source.getString("bizDivCode"))
                .set("description", source.getString("groupDesc")).set("validFrom", source.getLocalDate("validFrom"))
                .set("validTo", source.getLocalDate("validTo")).set("useYn", YesNo.Y)
                .set("syncRuleJson", source.getString("syncRuleJson")).set("actor", actor);
        adminMapper.insertGroup(group);
        Long newId = group.getLong("userGroupId");
        roleLinkService.copyRoles(sourceId, newId, today, actor);
        boolean copyMembers = YesNo.Y.equals(request.copyMembers()) && !GroupTypes.ORG.equals(source.getString("groupTypeCode"));
        if (copyMembers) {
            memberChangeService.copyMembers(sourceId, newId, today, actor);
        }
        historyRecorder.recordMasterChange(TARGET_CODE, request.grpCode(), newId, ACTION_COPY, null,
                StringUtils.truncate("원본 " + source.getString("groupCode") + (copyMembers ? " (구성원 포함)" : ""), HISTORY_VALUE_MAX));
        return new GroupAdminResponses.Created(newId, 0);
    }

    /** 그룹 삭제: 현재 및 시작 예정인 구성원과 역할을 먼저 정리해야 한다. */
    @Transactional
    public GroupAdminResponses.Deleted delete(Long groupId, Integer version, String reason) {
        administratorChecker.requireAdministrator();
        CamelHashMap group = guard.lockAndCheckVersion(groupId, version);
        LocalDate today = DateTimeUtils.today();
        if (adminMapper.countUnexpiredMembers(groupId, today) > 0 || adminMapper.countUnexpiredRoles(groupId, today) > 0) {
            throw new BusinessException(UserGroupErrorCode.IN_USE);
        }
        adminMapper.deleteGroupMembers(groupId);
        adminMapper.deleteGroupRoles(groupId);
        if (adminMapper.deleteGroup(groupId, version) == 0) {
            throw new BusinessException(UserGroupErrorCode.VERSION_CONFLICT);
        }
        historyRecorder.recordMasterChange(TARGET_CODE, group.getString("groupCode"), groupId, ACTION_DELETE,
                StringUtils.truncate(group.getString("groupNm"), HISTORY_VALUE_MAX),
                StringUtils.truncate("[" + reason + "]", HISTORY_VALUE_MAX));
        return new GroupAdminResponses.Deleted(groupId);
    }

    // ------------------------------------------------------------------ 내부 처리

    /** 유형별 필수값·기간 검증. ORG 는 편입규칙(부서 1~20), MAN 은 시작일 필수. */
    private void validateGroupFields(Save request) {
        if (request.validFrom() != null && request.validTo() != null && request.validTo().isBefore(request.validFrom())) {
            throw new BusinessException(UserGroupErrorCode.INVALID_VALID_PERIOD);
        }
        if (GroupTypes.ORG.equals(request.grpTypeCode())) {
            SyncRule rule = request.syncRule();
            if (rule == null || ObjectUtils.isEmpty(rule.deptIds()) || rule.deptIds().size() > RULE_DEPT_MAX) {
                throw new BusinessException(UserGroupErrorCode.SYNC_RULE_INVALID);
            }
        } else if (request.validFrom() == null) {
            throw new BusinessException(UserGroupErrorCode.GROUP_PERIOD_REQUIRED);
        }
    }

    private void checkReactivation(CamelHashMap current, Save request, String useYn, LocalDate today) {
        boolean reactivating = YesNo.N.equals(current.getString("useYn")) && YesNo.Y.equals(useYn);
        if (reactivating && request.validTo() != null && request.validTo().isBefore(today)) {
            throw new BusinessException(UserGroupErrorCode.EXPIRED_REACTIVATION);
        }
    }

    private CamelHashMap groupParam(Long id, String code, Save request, String type, String useYn, String actor) {
        boolean org = GroupTypes.ORG.equals(request.grpTypeCode());
        return new CamelHashMap().set("userGroupId", id).set("groupCode", code).set("groupNm", request.grpNm())
                .set("groupTypeCode", type).set("bizDivCode", request.bizDivCode()).set("description", request.description())
                .set("validFrom", request.validFrom()).set("validTo", request.validTo()).set("useYn", useYn)
                .set("syncRuleJson", org ? JsonUtils.toJson(request.syncRule()) : null).set("actor", actor);
    }

    /** 그룹 종료일을 앞당기면 구성원 기간을 맞춘다(시작이 새 종료일 이후인 예약 편입은 삭제). 보정한 건수를 돌려준다. */
    private int clampMembers(Long groupId, LocalDate oldTo, LocalDate newTo, String actor) {
        boolean shortened = newTo != null && (oldTo == null || newTo.isBefore(oldTo));
        if (!shortened) {
            return 0;
        }
        return adminMapper.deleteFutureMembersAfter(groupId, newTo) + adminMapper.clampMemberPeriods(groupId, newTo, actor);
    }
}
