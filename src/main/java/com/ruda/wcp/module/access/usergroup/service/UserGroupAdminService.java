package com.ruda.wcp.module.access.usergroup.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.response.ExportFile;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.util.ExcelUtils;
import com.ruda.wcp.global.util.ExcelUtils.ExcelColumn;
import com.ruda.wcp.global.util.JsonUtils;
import com.ruda.wcp.module.access.usergroup.UserGroupErrorCode;
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminRequests;
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminRequests.MemberAdd;
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminRequests.MemberExclude;
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminRequests.MemberUpdate;
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminRequests.RoleLink;
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminRequests.RoleRemove;
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminRequests.Save;
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminRequests.SyncRule;
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminResponses;
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminResponses.GroupTypes;
import com.ruda.wcp.module.access.usergroup.mapper.UserGroupAdminMapper;
import com.ruda.wcp.module.access.usergroup.mapper.UserGroupMapper;
import com.ruda.wcp.shared.auth.AdministratorChecker;
import com.ruda.wcp.shared.history.HistoryRecorder;
import com.ruda.wcp.shared.log.AccessAction;
import com.ruda.wcp.shared.log.LogRecorder;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.usergroup.service.UserGroupAdminService
 * 프로그램 목적: 사용자 그룹 관리(UAM_USER_GRP) 화면 업무 - 목록·상세·원스톱 저장·복사·삭제·유효권한·이력·엑셀
 *  - 업무 설명: 그룹 기본정보·연결 역할·구성원 변경을 한 트랜잭션으로 저장한다(그룹 행 잠금 → 버전 확인 → 변경 → 이력).
 *    인사연동(ORG) 그룹의 구성원은 동기화로만 바뀌고, 시스템 관리자(SYS) 역할은 그룹에 연결할 수 없다.
 *  - 권한: 최고관리자(AdministratorChecker)만 호출. 호출자가 모두 최고관리자라 권한 상향 검사는 두지 않는다 [확인 필요].
 * 주요 기능: 1) 조회 2) create/update(원스톱 저장) 3) copy 4) excludeInactive 5) delete 6) getEffectivePerms 7) export
 * 변경이력: 2026.12.14  WCPS    최초작성
 * ============================================================================
 */
@Service // 업무 서비스
@RequiredArgsConstructor // final 필드 생성자 주입
public class UserGroupAdminService {

    private static final String TARGET_CODE = "USER_GROUP";
    private static final String JOIN_MANUAL = "MAN";
    private static final String ROLE_TYPE_SYSTEM = "SYS";
    private static final String YES = "Y";
    private static final String NO = "N";
    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final int HISTORY_VALUE_MAX = 500;
    private static final int EXPORT_MAX_ROWS = 50_000; // [확인 필요] 엑셀 최대 건수
    private static final int RULE_DEPT_MAX = 20;
    private static final LocalDate MIN_DATE = LocalDate.of(1900, 1, 1);
    private static final LocalDate MAX_DATE = LocalDate.of(9999, 12, 31);
    private static final String LOG_TARGET_TYPE = "USER_GROUP";
    private static final List<String> SCOPE_ORDER = List.of("SELF", "DEPT", "DIV", "ALL"); // 뒤쪽일수록 넓다
    private static final String[] PERM_COLUMNS = {"inquireYn", "createYn", "updateYn", "deleteYn", "exportYn"};
    private static final String ACTION_CREATE = "CREATE";
    private static final String ACTION_UPDATE = "UPDATE";
    private static final String ACTION_DELETE = "DELETE";
    private static final String ACTION_COPY = "COPY";
    private static final String ACTION_EXCLUDE = "EXCLUDE_INACT";

    private final UserGroupAdminMapper adminMapper;
    private final UserGroupMapper groupMapper;
    private final UserGroupSyncService syncService;
    private final AdministratorChecker administratorChecker;
    private final HistoryRecorder historyRecorder;
    private final LogRecorder logRecorder;

    // ------------------------------------------------------------------ [1 단계] 조회

    /** 그룹 목록 + 유형별 건수. */
    @Transactional(readOnly = true)
    public GroupAdminResponses.ListResult getList(GroupAdminRequests.Search condition) {
        administratorChecker.requireAdministrator();
        LocalDate base = condition.getEffectiveBaseDate();
        long total = adminMapper.countList(condition);
        List<GroupAdminResponses.ListItem> items = total == 0 ? List.of()
                : adminMapper.selectList(condition, base).stream().map(GroupAdminResponses.ListItem::from).toList();
        CamelHashMap counts = adminMapper.selectTypeCounts(condition);
        PageResponse<GroupAdminResponses.ListItem> page = PageResponse.of(items, total, condition);
        return new GroupAdminResponses.ListResult(page.content(), page.totalCount(), longOf(counts, "orgCnt"), longOf(counts, "manCnt"),
                page.page(), page.size(), page.totalPages());
    }

    /** 그룹 상세 + 연결 역할. */
    @Transactional(readOnly = true)
    public GroupAdminResponses.Detail getDetail(Long groupId) {
        administratorChecker.requireAdministrator();
        LocalDate today = DateTimeUtils.today();
        CamelHashMap row = adminMapper.selectDetail(groupId, today)
                .orElseThrow(() -> new BusinessException(UserGroupErrorCode.GROUP_NOT_FOUND));
        String ruleJson = row.getString("syncRuleJson");
        SyncRule rule = ruleJson == null || ruleJson.isBlank() ? null : JsonUtils.fromJson(ruleJson, SyncRule.class);
        List<GroupAdminResponses.RoleItem> roles = adminMapper.selectRoles(groupId, today).stream()
                .map(GroupAdminResponses.RoleItem::from).toList();
        return new GroupAdminResponses.Detail(groupId, row.getString("groupCode"), row.getString("groupNm"),
                GroupTypes.normalize(row.getString("groupTypeCode")), row.getString("bizDivCode"), row.getString("useYn"),
                row.getLocalDate("validFrom"), row.getLocalDate("validTo"), row.getString("groupDesc"), rule,
                row.getLocalDateTime("lastSyncAt"), row.getString("updatedBy"), row.getLocalDateTime("updatedAt"),
                row.getInt("version", 0), row.getInt("memberCnt", 0), roles);
    }

    /** 구성원 목록 + 퇴사·정지 인원. */
    @Transactional(readOnly = true)
    public GroupAdminResponses.MemberResult getMembers(Long groupId, GroupAdminRequests.MemberSearch condition) {
        administratorChecker.requireAdministrator();
        requireExists(groupId);
        long total = adminMapper.countMembers(groupId, condition);
        List<GroupAdminResponses.MemberItem> items = total == 0 ? List.of()
                : adminMapper.selectMembers(groupId, condition).stream().map(GroupAdminResponses.MemberItem::from).toList();
        PageResponse<GroupAdminResponses.MemberItem> page = PageResponse.of(items, total, condition);
        return new GroupAdminResponses.MemberResult(page.content(), page.totalCount(),
                adminMapper.countInactiveMembers(groupId, condition.getEffectiveBaseDate()), page.page(), page.size(),
                page.totalPages());
    }

    /** 그룹 코드 사용 가능 여부. */
    @Transactional(readOnly = true)
    public GroupAdminResponses.Availability checkCode(String grpCode) {
        administratorChecker.requireAdministrator();
        return new GroupAdminResponses.Availability(groupMapper.countByCode(grpCode, null) == 0);
    }

    /** 삭제 가능 여부(유효 구성원·연결 역할이 없어야 한다). */
    @Transactional(readOnly = true)
    public GroupAdminResponses.DeleteCheck deleteCheck(Long groupId) {
        administratorChecker.requireAdministrator();
        requireExists(groupId);
        LocalDate today = DateTimeUtils.today();
        int members = adminMapper.countActiveMembers(groupId, today);
        int roles = adminMapper.countActiveRoles(groupId, today);
        return new GroupAdminResponses.DeleteCheck(members == 0 && roles == 0, members, roles);
    }

    /** 변경 이력 목록. */
    @Transactional(readOnly = true)
    public PageResponse<GroupAdminResponses.HistoryItem> getHistories(Long groupId, GroupAdminRequests.HistorySearch condition) {
        administratorChecker.requireAdministrator();
        requireExists(groupId);
        long total = adminMapper.countHistories(groupId, condition);
        List<GroupAdminResponses.HistoryItem> items = total == 0 ? List.of()
                : adminMapper.selectHistories(groupId, condition).stream().map(GroupAdminResponses.HistoryItem::from).toList();
        return PageResponse.of(items, total, condition);
    }

    /** 연결 역할들의 메뉴 권한 합집합. 플래그는 하나라도 Y 면 허용, 데이터 범위는 가장 넓은 값. */
    @Transactional(readOnly = true)
    public List<GroupAdminResponses.EffectivePerm> getEffectivePerms(Long groupId, GroupAdminRequests.EffectiveSearch condition) {
        administratorChecker.requireAdministrator();
        requireExists(groupId);
        Map<Long, EffectiveAcc> acc = new LinkedHashMap<>();
        for (CamelHashMap row : adminMapper.selectEffectiveRows(groupId, DateTimeUtils.today(), condition.getSysId(),
                condition.getKeywordTrimmed())) {
            acc.computeIfAbsent(row.getLong("menuId"), id -> new EffectiveAcc(id, row.getString("menuNm"))).add(row);
        }
        return acc.values().stream().map(EffectiveAcc::toResponse)
                .filter(p -> !condition.isGrantedOnly() || p.inquire() || p.create() || p.update() || p.delete() || p.export())
                .toList();
    }

    /** 저장 전 규칙으로 대상 인원 미리보기. */
    @Transactional(readOnly = true)
    public GroupAdminResponses.RulePreview previewRule(GroupAdminRequests.SyncPreviewRule request) {
        administratorChecker.requireAdministrator();
        return syncService.previewRule(request.syncRule(), baseOrToday(request.baseDate()));
    }

    /** 저장된 규칙 기준 편입·제외 대상 미리보기. */
    @Transactional(readOnly = true)
    public GroupAdminResponses.SyncPreview previewGroup(Long groupId, LocalDate baseDate) {
        administratorChecker.requireAdministrator();
        requireExists(groupId);
        return syncService.previewGroup(groupId, baseOrToday(baseDate));
    }

    /** 동기화 실행(수동). */
    public GroupAdminResponses.SyncResult sync(Long groupId, GroupAdminRequests.SyncRun request) {
        String actor = administratorChecker.requireAdministrator();
        requireExists(groupId);
        return syncService.syncOne(groupId, baseOrToday(request.baseDate()), actor, request.reason());
    }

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
        String useYn = request.useYn() == null ? YES : request.useYn();
        CamelHashMap group = groupParam(null, request.grpCode(), request, request.grpTypeCode(), useYn, actor);
        adminMapper.insertGroup(group);
        Long groupId = group.getLong("userGroupId");
        LocalDate today = DateTimeUtils.today();
        applyRoleChanges(groupId, request.roleChanges(), today, actor);
        applyMemberChanges(groupId, request.grpTypeCode(), request.validFrom(), request.validTo(), request.memberChanges(), today, actor);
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
        CamelHashMap current = lockAndCheckVersion(groupId, request.version());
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
        int roleChanged = applyRoleChanges(groupId, request.roleChanges(), today, actor);
        applyMemberChanges(groupId, saveType, request.validFrom(), request.validTo(), request.memberChanges(), today, actor);
        historyRecorder.recordMasterChange(TARGET_CODE, current.getString("groupCode"), groupId, ACTION_UPDATE,
                StringUtils.truncate(current.getString("groupNm"), HISTORY_VALUE_MAX), StringUtils.truncate("[" + request.changeReason() + "] " + request.grpNm(), HISTORY_VALUE_MAX));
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
                .set("validTo", source.getLocalDate("validTo")).set("useYn", YES)
                .set("syncRuleJson", source.getString("syncRuleJson")).set("actor", actor);
        adminMapper.insertGroup(group);
        Long newId = group.getLong("userGroupId");
        for (CamelHashMap role : adminMapper.selectRoles(sourceId, today)) {
            insertRole(newId, role.getLong("authorGrpId"), role.getString("dataScopeCode"), today, actor);
        }
        boolean copyMembers = YES.equals(request.copyMembers()) && !GroupTypes.ORG.equals(source.getString("groupTypeCode"));
        if (copyMembers) {
            for (CamelHashMap member : adminMapper.selectActiveMembers(sourceId, today)) {
                adminMapper.insertMember(new CamelHashMap().set("groupId", newId).set("userId", member.getLong("userId"))
                        .set("validFrom", today).set("validTo", member.getLocalDate("validTo")).set("joinTypeCode", JOIN_MANUAL)
                        .set("joinReason", "그룹 복사").set("actor", actor));
            }
        }
        historyRecorder.recordMasterChange(TARGET_CODE, request.grpCode(), newId, ACTION_COPY, null,
                StringUtils.truncate("원본 " + source.getString("groupCode") + (copyMembers ? " (구성원 포함)" : ""), HISTORY_VALUE_MAX));
        return new GroupAdminResponses.Created(newId, 0);
    }

    /** 퇴사·휴직·정지 구성원 일괄 제외(수동 그룹만). */
    @Transactional
    public GroupAdminResponses.ExcludeResult excludeInactive(Long groupId, GroupAdminRequests.ExcludeInactive request) {
        String actor = administratorChecker.requireAdministrator();
        CamelHashMap group = lockAndCheckVersion(groupId, request.version());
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

    /** 그룹 삭제: 유효 구성원·연결 역할이 없을 때만(종료된 이력 행은 함께 삭제). */
    @Transactional
    public GroupAdminResponses.Deleted delete(Long groupId, Integer version, String reason) {
        administratorChecker.requireAdministrator();
        CamelHashMap group = lockAndCheckVersion(groupId, version);
        LocalDate today = DateTimeUtils.today();
        if (adminMapper.countActiveMembers(groupId, today) > 0 || adminMapper.countActiveRoles(groupId, today) > 0) {
            throw new BusinessException(UserGroupErrorCode.IN_USE);
        }
        adminMapper.deleteGroupMembers(groupId);
        adminMapper.deleteGroupRoles(groupId);
        if (adminMapper.deleteGroup(groupId, version) == 0) {
            throw new BusinessException(UserGroupErrorCode.VERSION_CONFLICT);
        }
        historyRecorder.recordMasterChange(TARGET_CODE, group.getString("groupCode"), groupId, ACTION_DELETE,
                StringUtils.truncate(group.getString("groupNm"), HISTORY_VALUE_MAX), StringUtils.truncate("[" + reason + "]", HISTORY_VALUE_MAX));
        return new GroupAdminResponses.Deleted(groupId);
    }

    // ------------------------------------------------------------------ 엑셀

    /** 엑셀 다운로드: 사유 필수, 개인정보 접근 이력 기록(실패 시 차단). 단일 시트 [확인 필요: 설계서는 2시트]. */
    @Transactional(readOnly = true)
    public ExportFile export(GroupAdminRequests.Export condition, String clientIp) {
        String loginId = administratorChecker.requireAdministrator();
        if (adminMapper.countList(condition) > EXPORT_MAX_ROWS) {
            throw new BusinessException(UserGroupErrorCode.EXPORT_LIMIT_EXCEEDED);
        }
        List<CamelHashMap> rows = adminMapper.selectExportList(condition, condition.getEffectiveBaseDate(), EXPORT_MAX_ROWS);
        logRecorder.recordPersonalDataAccess(loginId, LOG_TARGET_TYPE, LogRecorder.TARGET_LIST, AccessAction.EXPORT.code(),
                StringUtils.truncate("사용자그룹 엑셀 " + rows.size() + "건 - " + condition.getReason(), HISTORY_VALUE_MAX), clientIp);
        return ExcelUtils.toTimestampedExportFile("사용자그룹", "사용자그룹", exportColumns(), rows);
    }

    private static List<ExcelColumn<CamelHashMap>> exportColumns() {
        return List.of(
                new ExcelColumn<>("그룹코드", row -> row.getString("groupCode")),
                new ExcelColumn<>("그룹명", row -> row.getString("groupNm")),
                new ExcelColumn<>("유형", row -> GroupTypes.normalize(row.getString("groupTypeCode"))),
                new ExcelColumn<>("업무구분", row -> row.getString("bizDivCode")),
                new ExcelColumn<>("연결 역할 수", row -> String.valueOf(row.getInt("roleCnt", 0))),
                new ExcelColumn<>("구성원 수", row -> String.valueOf(row.getInt("memberCnt", 0))),
                new ExcelColumn<>("퇴사·정지 인원", row -> String.valueOf(row.getInt("inactiveCnt", 0))),
                new ExcelColumn<>("사용", row -> row.getString("useYn")),
                new ExcelColumn<>("시작일", row -> dateText(row.getLocalDate("validFrom"))),
                new ExcelColumn<>("종료일", row -> dateText(row.getLocalDate("validTo"))));
    }

    // ------------------------------------------------------------------ 내부 처리

    private static String dateText(LocalDate date) {
        return date == null ? "" : date.toString();
    }

    private static long longOf(CamelHashMap row, String key) {
        Long value = row == null ? null : row.getLong(key);
        return value == null ? 0L : value;
    }

    private void requireExists(Long groupId) {
        if (adminMapper.selectDetail(groupId, DateTimeUtils.today()).isEmpty()) {
            throw new BusinessException(UserGroupErrorCode.GROUP_NOT_FOUND);
        }
    }

    private static LocalDate baseOrToday(LocalDate base) {
        return base != null ? base : DateTimeUtils.today();
    }

    private CamelHashMap lockAndCheckVersion(Long groupId, Integer version) {
        CamelHashMap group = adminMapper.selectGroupForUpdate(groupId)
                .orElseThrow(() -> new BusinessException(UserGroupErrorCode.GROUP_NOT_FOUND));
        if (version == null || version != group.getInt("version", 0)) {
            throw new BusinessException(UserGroupErrorCode.VERSION_CONFLICT);
        }
        return group;
    }

    /** 유형별 필수값·기간 검증. ORG 는 편입규칙(부서 1~20), MAN 은 시작일 필수. */
    private void validateGroupFields(Save request) {
        if (request.validFrom() != null && request.validTo() != null && request.validTo().isBefore(request.validFrom())) {
            throw new BusinessException(UserGroupErrorCode.INVALID_VALID_PERIOD);
        }
        if (GroupTypes.ORG.equals(request.grpTypeCode())) {
            SyncRule rule = request.syncRule();
            if (rule == null || isEmpty(rule.deptIds()) || rule.deptIds().size() > RULE_DEPT_MAX) {
                throw new BusinessException(UserGroupErrorCode.SYNC_RULE_INVALID);
            }
        } else if (request.validFrom() == null) {
            throw new BusinessException(UserGroupErrorCode.GROUP_PERIOD_REQUIRED);
        }
    }

    private void checkReactivation(CamelHashMap current, Save request, String useYn, LocalDate today) {
        boolean reactivating = NO.equals(current.getString("useYn")) && YES.equals(useYn);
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

    /** 역할 변경 diff 적용. 반환값은 실제 변경 건수. */
    private int applyRoleChanges(Long groupId, GroupAdminRequests.RoleChanges changes, LocalDate today, String actor) {
        if (changes == null) {
            return 0;
        }
        int count = 0;
        for (RoleLink add : nullSafe(changes.add())) {
            checkRoleLinkable(add.authorGrpId());
            if (adminMapper.selectActiveRoleLink(groupId, add.authorGrpId(), today).isPresent()) {
                throw new BusinessException(UserGroupErrorCode.AUTH_ALREADY_LINKED);
            }
            insertRole(groupId, add.authorGrpId(), add.dataScopeCode(), today, actor);
            count++;
        }
        for (RoleLink update : nullSafe(changes.update())) {
            CamelHashMap link = adminMapper.selectActiveRoleLink(groupId, update.authorGrpId(), today)
                    .orElseThrow(() -> new BusinessException(UserGroupErrorCode.AUTH_GROUP_NOT_AVAILABLE));
            adminMapper.updateRoleScope(link.getLong("userGroupAuthId"), update.dataScopeCode(), actor);
            count++;
        }
        for (RoleRemove remove : nullSafe(changes.remove())) {
            Optional<CamelHashMap> link = adminMapper.selectActiveRoleLink(groupId, remove.authorGrpId(), today);
            if (link.isEmpty()) {
                continue; // 이미 해제된 연결은 건너뛴다(멱등)
            }
            Long linkId = link.get().getLong("userGroupAuthId");
            LocalDate from = link.get().getLocalDate("validFrom");
            if (from != null && !from.isBefore(today)) {
                adminMapper.deleteRoleLink(linkId); // 오늘 시작분은 흔적 없이 삭제
            } else {
                adminMapper.closeRoleLink(linkId, today.minusDays(1), actor);
            }
            count++;
        }
        return count;
    }

    private void checkRoleLinkable(Long authorGrpId) {
        CamelHashMap role = adminMapper.selectRoleInfo(authorGrpId)
                .orElseThrow(() -> new BusinessException(UserGroupErrorCode.AUTH_GROUP_NOT_AVAILABLE));
        if (!YES.equals(role.getString("useYn"))) {
            throw new BusinessException(UserGroupErrorCode.AUTH_GROUP_NOT_AVAILABLE);
        }
        if (ROLE_TYPE_SYSTEM.equals(role.getString("roleTypeCode"))) {
            throw new BusinessException(UserGroupErrorCode.PROTECTED_ROLE); // 시스템 관리자 역할은 그룹 연결 금지
        }
    }

    private void insertRole(Long groupId, Long authorGrpId, String scope, LocalDate from, String actor) {
        adminMapper.insertRoleLink(new CamelHashMap().set("groupId", groupId).set("authorGrpId", authorGrpId)
                .set("dataScopeCode", scope).set("validFrom", from).set("validTo", null).set("actor", actor));
    }

    /** 구성원 변경 적용. ORG 그룹은 직접 변경 금지(UG_011). */
    private void applyMemberChanges(Long groupId, String groupType, LocalDate groupFrom, LocalDate groupTo,
            GroupAdminRequests.MemberChanges changes, LocalDate today, String actor) {
        if (changes == null || (isEmpty(changes.add()) && isEmpty(changes.update()) && isEmpty(changes.exclude()))) {
            return;
        }
        if (GroupTypes.ORG.equals(GroupTypes.normalize(groupType))) {
            throw new BusinessException(UserGroupErrorCode.ORG_LOCKED);
        }
        for (MemberAdd add : nullSafe(changes.add())) {
            if (adminMapper.countUsableUser(add.userId()) == 0) {
                throw new BusinessException(UserGroupErrorCode.MEMBER_NOT_FOUND);
            }
            LocalDate to = clampToGroup(add.validFrom(), add.validTo(), groupFrom, groupTo);
            checkOverlap(groupId, add.userId(), add.validFrom(), to, null);
            adminMapper.insertMember(new CamelHashMap().set("groupId", groupId).set("userId", add.userId())
                    .set("validFrom", add.validFrom()).set("validTo", to).set("joinTypeCode", JOIN_MANUAL)
                    .set("joinReason", add.joinReason()).set("actor", actor));
        }
        for (MemberUpdate update : nullSafe(changes.update())) {
            CamelHashMap member = requireMember(groupId, update.userGroupMemberId());
            LocalDate to = clampToGroup(update.validFrom(), update.validTo(), groupFrom, groupTo);
            checkOverlap(groupId, member.getLong("userId"), update.validFrom(), to, update.userGroupMemberId());
            adminMapper.updateMemberPeriod(groupId, update.userGroupMemberId(), update.validFrom(), to, actor);
        }
        for (MemberExclude exclude : nullSafe(changes.exclude())) {
            CamelHashMap member = requireMember(groupId, exclude.userGroupMemberId());
            LocalDate date = exclude.excludeDate() != null ? exclude.excludeDate() : today;
            LocalDate currentTo = member.getLocalDate("validTo");
            if (currentTo != null && currentTo.isBefore(date)) {
                continue; // 이미 종료된 편입
            }
            closeOrDelete(groupId, exclude.userGroupMemberId(), member.getLocalDate("validFrom"), date, actor);
        }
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

    private static <T> List<T> nullSafe(List<T> list) {
        return list == null ? List.of() : list;
    }

    private static boolean isEmpty(List<?> list) {
        return list == null || list.isEmpty();
    }

    /** 메뉴 1개의 역할별 권한 누적기. */
    private static final class EffectiveAcc {
        private final Long menuId;
        private final String menuNm;
        private final boolean[] flags = new boolean[PERM_COLUMNS.length];
        private int scopeRank = -1;
        private final Set<String> roleCodes = new LinkedHashSet<>();

        EffectiveAcc(Long menuId, String menuNm) {
            this.menuId = menuId;
            this.menuNm = menuNm;
        }

        void add(CamelHashMap row) {
            for (int i = 0; i < PERM_COLUMNS.length; i++) {
                flags[i] = flags[i] || YES.equals(row.getString(PERM_COLUMNS[i]));
            }
            scopeRank = Math.max(scopeRank, SCOPE_ORDER.indexOf(row.getString("scopeCode")));
            roleCodes.add(row.getString("authorGrpCode"));
        }

        GroupAdminResponses.EffectivePerm toResponse() {
            return new GroupAdminResponses.EffectivePerm(menuId, menuNm, flags[0], flags[1], flags[2], flags[3], flags[4],
                    scopeRank < 0 ? null : SCOPE_ORDER.get(scopeRank), new ArrayList<>(roleCodes));
        }
    }
}
