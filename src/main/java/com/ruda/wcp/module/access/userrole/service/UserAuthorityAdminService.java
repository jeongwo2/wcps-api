package com.ruda.wcp.module.access.userrole.service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.api.ExportFile;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.module.access.userrole.UserAuthorityErrorCode;
import com.ruda.wcp.module.access.userrole.dto.admin.UserAuthAdminRequests;
import com.ruda.wcp.module.access.userrole.dto.admin.UserAuthAdminResponses;
import com.ruda.wcp.module.access.userrole.dto.request.AuthorityAction;
import com.ruda.wcp.module.access.userrole.dto.request.UserAuthorityExportRequest;
import com.ruda.wcp.module.access.userrole.mapper.UserAuthorityAdminMapper;
import com.ruda.wcp.module.access.userrole.mapper.UserAuthorityMapper;
import com.ruda.wcp.module.access.userrole.model.UserAuthority;
import com.ruda.wcp.module.access.userrole.model.UserAuthorityHistory;
import com.ruda.wcp.global.security.AdministratorChecker;
import com.ruda.wcp.global.audit.AccessAction;
import com.ruda.wcp.global.audit.LogRecorder;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.userrole.service.UserAuthorityAdminService
 * 프로그램 목적: 권한별 사용자 관리(AMM_MAP_USR) - 사용자 목록, 개인 예외 + 그룹 상속 조회, 일괄 저장, 일괄회수, 권한복사, 실효 권한 검증
 *  - 업무 설명: 개인 예외 권한은 사유·기간(시작 오늘 이후, 최대 1년, 비직원은 계정 만료일 이내)이 필수이고, 그룹으로 이미 받은 역할이나
 *    기간이 겹치는 같은 역할은 추가할 수 없다. 관리자 본인에게는 부여·연장할 수 없다(직무 분리).
 *  - 재사용: 기존 UserAuthorityMapper(INSERT/기간변경/삭제/이력 INSERT), UserAuthorityService(이력 조회·엑셀 쿼리 기반)
 *  - 권한: 최고관리자(AdministratorChecker)만. 권한 캐시는 WCPS 에 없어 무효화 호출이 없다 [확인 필요].
 * 변경이력: 2026.12.14  WCPS    최초작성
 * ============================================================================
 */
@Slf4j
@Service // 업무 서비스
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본 읽기 전용, 변경 메서드만 쓰기 허용
public class UserAuthorityAdminService {

    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String USER_TYPE_NON_EMP = "NON_EMP";
    private static final int DEFAULT_EXPIRING_DAYS = 7;
    private static final int MAX_PERIOD_DAYS = 365;
    private static final int BASE_DATE_RANGE_YEARS = 1;
    private static final int RECENT_ENDED_MONTHS = 3;
    private static final int REASON_MAX = 500;
    private static final int EXPIRE_BATCH_LIMIT = 1000;
    private static final LocalDate FAR_FUTURE = LocalDate.of(9999, 12, 31);
    private static final String LOG_TARGET_TYPE = "USER_AUTHORITY";
    private static final String SYSTEM_ACTOR = "SYSTEM";
    private static final String EXPIRE_REASON = "종료일 경과 자동 기록";
    private static final String COPY_OK = "SUCCESS";
    private static final String COPY_DUP = "DUPLICATE";
    private static final String COPY_EXPIRED = "EXPIRED";
    private static final String COPY_FAIL = "FAIL";
    private static final Map<String, Integer> SCOPE_RANK = Map.of("ALL", 4, "DIV", 3, "DEPT", 2, "SELF", 1);

    private final UserAuthorityAdminMapper adminMapper;
    private final UserAuthorityMapper userAuthorityMapper;
    private final UserAuthorityService userAuthorityService;
    private final AdministratorChecker administratorChecker;
    private final LogRecorder logRecorder;

    // ------------------------------------------------------------------ [1 단계] 조회

    /** 사용자 목록 + 만료임박·회수필요 건수. 정렬 기본값은 회수필요 → 만료임박 → 성명. */
    public UserAuthAdminResponses.UserList searchUsers(UserAuthAdminRequests.UserSearch condition) {
        administratorChecker.requireAdministrator();
        LocalDate today = DateTimeUtils.today();
        LocalDate limit = today.plusDays(condition.getExpiringDays() == null ? DEFAULT_EXPIRING_DAYS : condition.getExpiringDays());
        long total = adminMapper.countUsers(condition, today, limit, true);
        List<UserAuthAdminResponses.UserItem> items = total == 0 ? List.of()
                : adminMapper.selectUsers(condition, today, limit, true).stream().map(row -> toUserItem(row, today)).toList();
        CamelHashMap badge = adminMapper.selectUserBadgeCounts(condition, today, limit, false);
        return new UserAuthAdminResponses.UserList(items, total, condition.getPage(), condition.getSize(),
                badge.getInt("expiringCnt", 0), badge.getInt("revokeNeededCnt", 0));
    }

    /** 사용자 1명의 개인 예외(종료 후 3개월까지) + 그룹 상속 역할(오늘 유효). */
    public UserAuthAdminResponses.Detail getAuthorities(Long userId, Long sysId) {
        administratorChecker.requireAdministrator();
        LocalDate today = DateTimeUtils.today();
        CamelHashMap user = findUser(userId);
        List<UserAuthAdminResponses.PersonalItem> personal = adminMapper
                .selectPersonalAuthorities(userId, sysId, today.minusMonths(RECENT_ENDED_MONTHS)).stream()
                .map(row -> toPersonalItem(row, today)).toList();
        List<UserAuthAdminResponses.InheritedItem> inherited = adminMapper.selectInheritedAuthorities(userId, sysId, today).stream()
                .map(UserAuthorityAdminService::toInheritedItem).toList();
        List<CamelHashMap> depts = adminMapper.selectEffectiveDepts(userId, today);
        String mainDept = depts.stream().filter(d -> "Y".equals(d.getString("mainYn"))).map(d -> d.getString("deptNm")).filter(Objects::nonNull).findFirst().orElse(null); // 부서 미지정 사용자는 null
        List<String> concurrent = depts.stream().filter(d -> "N".equals(d.getString("mainYn"))).map(d -> d.getString("deptNm")).toList();
        UserAuthAdminResponses.UserHeader header = new UserAuthAdminResponses.UserHeader(userId, user.getString("loginId"),
                user.getString("userNm"), user.getString("deptNm"), user.getString("userTypeCode"), user.getString("acctStatus"),
                user.getLocalDate("acctValidTo"), mainDept, concurrent);
        return new UserAuthAdminResponses.Detail(header, personal, inherited, today);
    }

    /** 예외역할 추가 팝업: 시스템의 사용 중 역할과 사용자 보유 상태(그룹 보유는 잠금). */
    public List<UserAuthAdminResponses.RoleOption> getRoleOptions(Long sysId, Long userId) {
        administratorChecker.requireAdministrator();
        findUser(userId);
        return adminMapper.selectRoleOptions(sysId, userId, DateTimeUtils.today(), FAR_FUTURE).stream()
                .map(r -> new UserAuthAdminResponses.RoleOption(r.getLong("authorGrpId"), r.getString("authorGrpCode"),
                        r.getString("authorGrpNm"), r.getString("defaultScope"), r.getString("heldBy")))
                .toList();
    }

    /** 최종 실효 권한: 기준일 유효한 그룹+개인 역할 합산, 열람범위 최댓값, 메뉴·버튼 OR 합산. */
    public UserAuthAdminResponses.Effective getEffective(Long userId, UserAuthAdminRequests.EffectiveSearch condition) {
        administratorChecker.requireAdministrator();
        findUser(userId);
        LocalDate today = DateTimeUtils.today();
        LocalDate base = condition.getBaseDate() == null ? today : condition.getBaseDate();
        if (base.isBefore(today.minusYears(BASE_DATE_RANGE_YEARS)) || base.isAfter(today.plusYears(BASE_DATE_RANGE_YEARS))) {
            throw new BusinessException(UserAuthorityErrorCode.BASE_DATE_OUT_OF_RANGE);
        }
        List<CamelHashMap> roleRows = adminMapper.selectEffectiveRoles(userId, condition.getSysId(), base);
        List<UserAuthAdminResponses.EffectiveRole> roles = roleRows.stream()
                .map(r -> new UserAuthAdminResponses.EffectiveRole(r.getLong("authorGrpId"), r.getString("authorGrpCode"),
                        r.getString("authorGrpNm"), r.getString("sourceType"), r.getString("dataScopeCode"),
                        r.getLocalDate("validFrom"), r.getLocalDate("validTo")))
                .toList();
        String scope = roles.stream().map(UserAuthAdminResponses.EffectiveRole::dataScopeCode)
                .max(Comparator.comparingInt(UserAuthorityAdminService::scopeRank)).orElse(null);
        List<UserAuthAdminResponses.AllowedDept> depts = adminMapper.selectEffectiveDepts(userId, base).stream()
                .map(d -> new UserAuthAdminResponses.AllowedDept(d.getLong("deptId"), d.getString("deptNm"), d.getString("mainYn")))
                .toList();
        List<UserAuthAdminResponses.EffectiveMenu> menus = adminMapper.selectEffectiveMenus(userId, condition.getSysId(), base).stream()
                .map(UserAuthorityAdminService::toEffectiveMenu).toList();
        return new UserAuthAdminResponses.Effective(base, roles, scope, depts, menus);
    }

    /** 엑셀: 사유 필수, 개인정보 접근 이력 기록(실패 시 차단). 기존 엑셀 쿼리·컬럼을 재사용한다. */
    public ExportFile export(UserAuthAdminRequests.Export request, String clientIp) {
        String loginId = administratorChecker.requireAdministrator();
        UserAuthorityExportRequest legacy = new UserAuthorityExportRequest();
        legacy.setUserIds(request.userIds());
        legacy.setDeptId(request.deptId());
        legacy.setKeyword(request.keyword());
        legacy.setStatusCode(request.statusCode());
        ExportFile file = userAuthorityService.exportAuthorities(legacy);
        logRecorder.recordPersonalDataAccess(loginId, LOG_TARGET_TYPE, LogRecorder.TARGET_LIST, AccessAction.EXPORT.code(),
                StringUtils.truncate("사용자 권한 엑셀 - " + request.reason(), REASON_MAX), clientIp);
        return file;
    }

    // ------------------------------------------------------------------ [3 단계] 일괄 저장

    /**
     * 메소드명 : saveAuthorities
     * 하는 일  : 개인 예외 변경 목록을 한 트랜잭션에서 회수 → 연장 → 추가 순으로 처리하고 변경마다 이력을 남긴다.
     *            [1] 사용자 행 잠금 → [2] 순서대로 검증·반영 → [3] 이력 일괄 저장
     * @throws BusinessException UAU_006 계정상태, UAU_007 본인, UAU_008/009 기간, UAU_010 그룹 보유, UAU_011 겹침, UAU_012 종료됨, COM_409 동시 수정
     */
    @Transactional
    public UserAuthAdminResponses.SaveResult saveAuthorities(Long userId, UserAuthAdminRequests.Save request) {
        String actor = administratorChecker.requireAdministrator();
        CamelHashMap user = lockUser(userId);
        LocalDate today = DateTimeUtils.today();
        List<UserAuthorityHistory> histories = new ArrayList<>();
        int revoked = 0;
        int updated = 0;
        int granted = 0;
        List<UserAuthAdminRequests.Change> ordered = request.changes().stream()
                .sorted(Comparator.comparingInt(c -> actionOrder(c.action()))).toList();
        for (UserAuthAdminRequests.Change change : ordered) {
            switch (change.action()) {
                case REVOKE -> {
                    histories.add(revoke(userId, change, request.requestReason(), actor, today));
                    revoked++;
                }
                case UPDATE_PERIOD -> {
                    histories.add(extend(user, change, request.requestReason(), actor, today));
                    updated++;
                }
                case GRANT -> {
                    histories.add(grant(user, change.sysId(), change.authorGrpId(), change.dataScopeCode(), change.validFrom(),
                            change.validTo(), change.grantReason(), request.requestReason(), actor, today));
                    granted++;
                }
                default -> throw new BusinessException(UserAuthorityErrorCode.INVALID_CHANGE_REQUEST);
            }
        }
        userAuthorityMapper.insertHistories(histories);
        log.info("[개인예외권한] 저장: userId={}, 추가={}, 연장={}, 회수={}", userId, granted, updated, revoked);
        return new UserAuthAdminResponses.SaveResult(granted, updated, revoked);
    }

    /** 일괄회수: 종료되지 않은 개인 예외를 모두 회수(시작 전은 삭제, 시작된 것은 어제로 종료). 계정 상태와 무관하게 허용한다. */
    @Transactional
    public UserAuthAdminResponses.RevokeAllResult revokeAll(Long userId, UserAuthAdminRequests.RevokeAll request) {
        String actor = administratorChecker.requireAdministrator();
        lockUser(userId);
        LocalDate today = DateTimeUtils.today();
        List<UserAuthorityHistory> histories = new ArrayList<>();
        for (CamelHashMap row : adminMapper.selectRevokeAllTargets(userId, request.sysId(), today)) {
            histories.add(endAuthority(row, request.reason(), actor, today));
        }
        if (!histories.isEmpty()) {
            userAuthorityMapper.insertHistories(histories);
        }
        log.info("[개인예외권한] 일괄회수: userId={}, 건수={}", userId, histories.size());
        return new UserAuthAdminResponses.RevokeAllResult(histories.size());
    }

    /**
     * 메소드명 : copyAuthorities
     * 하는 일  : 원본 사용자의 개인 예외 중 선택한 역할을 새 기간으로 대상자들에게 부여한다. 대상자·역할별로 검증 후 반영하며
     *            검증 실패(중복·만료초과·계정상태 등)는 건별 결과로 돌려주고 다른 건은 계속 처리한다.
     * @throws BusinessException COM_404 원본 없음, UAU_008 기간, UAU_013 사유
     */
    @Transactional
    public UserAuthAdminResponses.CopyResult copyAuthorities(UserAuthAdminRequests.Copy request) {
        String actor = administratorChecker.requireAdministrator();
        findUser(request.sourceUserId());
        LocalDate today = DateTimeUtils.today();
        validateNewPeriod(request.validFrom(), request.validTo(), today);
        Set<Long> targets = new HashSet<>(request.targetUserIds()); // 같은 대상자는 한 번만
        List<CamelHashMap> sources = userAuthorityMapper.selectAuthoritiesByIds(request.sourceUserId(), request.authorityIds());

        List<UserAuthorityHistory> histories = new ArrayList<>();
        List<UserAuthAdminResponses.CopyLine> lines = new ArrayList<>();
        for (Long targetId : targets) {
            for (CamelHashMap source : sources) {
                lines.add(copyLine(targetId, source, request, actor, today, histories));
            }
        }
        if (!histories.isEmpty()) {
            userAuthorityMapper.insertHistories(histories);
        }

        int success = countLines(lines, COPY_OK);
        int dup = countLines(lines, COPY_DUP);
        int expired = countLines(lines, COPY_EXPIRED);
        // 원본이 소유하지 않은 권한 ID 는 대상자 수만큼 실패로 더한다
        int invalidSource = (request.authorityIds().size() - sources.size()) * targets.size();
        int fail = invalidSource + lines.size() - success - dup - expired;
        log.info("[개인예외권한] 복사: 원본={}, 성공={}, 중복={}, 만료초과={}, 실패={}", request.sourceUserId(), success, dup, expired, fail);
        return new UserAuthAdminResponses.CopyResult(success, dup, expired, fail, lines);
    }

    /** 대상자 1명에게 권한 1건을 부여하고 결과를 돌려준다. 업무 검증 실패는 예외 대신 결과 줄에 담는다. */
    private UserAuthAdminResponses.CopyLine copyLine(Long targetId, CamelHashMap source, UserAuthAdminRequests.Copy request,
            String actor, LocalDate today, List<UserAuthorityHistory> histories) {
        Long grpId = source.getLong("authorGrpId");
        try {
            CamelHashMap target = lockUser(targetId);
            histories.add(grant(target, source.getLong("sysId"), grpId, null, request.validFrom(), request.validTo(),
                    "권한복사 (원본 사용자 " + request.sourceUserId() + ")", request.reason(), actor, today));
            return new UserAuthAdminResponses.CopyLine(targetId, grpId, COPY_OK, null);
        } catch (BusinessException e) {
            return new UserAuthAdminResponses.CopyLine(targetId, grpId, copyResultOf(e), e.getErrorCode().getMessage());
        }
    }

    private static int countLines(List<UserAuthAdminResponses.CopyLine> lines, String result) {
        return (int) lines.stream().filter(line -> result.equals(line.result())).count();
    }

    /**
     * 만료 배치: 종료일이 지난 개인 예외를 EXPIRE 이력으로 한 번만 기록한다(expire_logged_yn 으로 멱등).
     * 실효 권한은 기준일 비교로 계산되므로 이 배치가 권한을 직접 회수하지 않는다.
     * @return 기록 건수
     */
    @Transactional
    public int logExpiredAuthorities() {
        List<CamelHashMap> rows = adminMapper.selectExpiredUnlogged(DateTimeUtils.today(), EXPIRE_BATCH_LIMIT);
        if (rows.isEmpty()) {
            return 0;
        }
        List<UserAuthorityHistory> histories = new ArrayList<>();
        List<Long> ids = new ArrayList<>();
        for (CamelHashMap row : rows) {
            ids.add(row.getLong("userAuthorId"));
            histories.add(UserAuthorityHistory.of(AuthorityAction.EXPIRE, row.getLong("userId"), row.getLong("sysId"),
                    row.getLong("authorGrpId"), row.getLong("userAuthorId"), row.getLocalDate("validFrom"), row.getLocalDate("validTo"),
                    null, null, EXPIRE_REASON, SYSTEM_ACTOR));
        }
        userAuthorityMapper.insertHistories(histories);
        adminMapper.markExpireLogged(ids);
        return rows.size();
    }

    // ------------------------------------------------------------------ 내부 처리

    /**
     * GRANT 1건 검증·반영(복사에서도 재사용). 이력 모델을 돌려준다.
     * [변경 2026.12.29] 검증·재사용·신규 등록을 메서드로 분리 — 동작 변경 없음
     */
    private UserAuthorityHistory grant(CamelHashMap user, Long sysId, Long authorGrpId, String scope, LocalDate from, LocalDate to,
            String grantReason, String requestReason, String actor, LocalDate today) {
        Long userId = user.getLong("userId");
        // 1) 검증 (순서를 바꾸면 사용자가 받는 오류 메시지가 달라진다)
        requireReason(requestReason);
        if (sysId == null || authorGrpId == null || grantReason == null || grantReason.isBlank()) {
            throw new BusinessException(UserAuthorityErrorCode.INVALID_CHANGE_REQUEST);
        }
        requireActiveNotSelf(user, actor);
        validateNewPeriod(from, to, today);
        requireWithinAccount(user, to);
        requireAvailableRole(sysId, authorGrpId);
        requireNotHeld(userId, sysId, authorGrpId, from, to);

        // 2) 저장: 같은 역할의 행이 있으면 다시 쓰고, 없으면 새로 만든다
        String storedReason = StringUtils.truncate(grantReason.trim(), REASON_MAX);
        List<CamelHashMap> existing = adminMapper.selectMappingByRole(userId, authorGrpId);
        Long userAuthorId = existing.isEmpty()
                ? insertMapping(userId, sysId, authorGrpId, scope, from, to, storedReason, actor)
                : reuseEndedMapping(existing.get(0), sysId, scope, from, to, storedReason, actor, today);
        return UserAuthorityHistory.of(AuthorityAction.GRANT, userId, sysId, authorGrpId, userAuthorId, from, to, null, null,
                requestReason, actor);
    }

    /** 사용 중인 시스템의, 그 시스템에 속한 사용 중 역할만 줄 수 있다. */
    private void requireAvailableRole(Long sysId, Long authorGrpId) {
        if (userAuthorityMapper.countActiveSystem(sysId) == 0) {
            throw new BusinessException(UserAuthorityErrorCode.SYSTEM_NOT_AVAILABLE);
        }
        if (userAuthorityMapper.countActiveRoleGroupInSystem(sysId, authorGrpId) == 0) {
            throw new BusinessException(UserAuthorityErrorCode.ROLE_GROUP_NOT_AVAILABLE);
        }
    }

    /** 같은 기간에 그룹이나 개인 예외로 이미 받은 역할은 다시 줄 수 없다. */
    private void requireNotHeld(Long userId, Long sysId, Long authorGrpId, LocalDate from, LocalDate to) {
        if (adminMapper.countGroupHeld(userId, sysId, authorGrpId, from, to) > 0) {
            throw new BusinessException(UserAuthorityErrorCode.INHERITED_ROLE);
        }
        if (adminMapper.countPersonalOverlap(userId, sysId, authorGrpId, from, to, null) > 0) {
            throw new BusinessException(UserAuthorityErrorCode.PERIOD_OVERLAP);
        }
    }

    /**
     * [주의] uk_tb_user_author(user_id, author_grp_id) 때문에 사용자·역할당 한 행뿐이다.
     * 끝난 행만 새 기간으로 다시 쓰고, 아직 끝나지 않았거나 예정된 행이 있으면 연장을 쓰도록 거부한다.
     */
    private Long reuseEndedMapping(CamelHashMap old, Long sysId, String scope, LocalDate from, LocalDate to, String reason,
            String actor, LocalDate today) {
        LocalDate oldTo = old.getLocalDate("validTo");
        if (oldTo == null || !oldTo.isBefore(today)) {
            throw new BusinessException(UserAuthorityErrorCode.PERIOD_OVERLAP);
        }
        Long userAuthorId = old.getLong("userAuthorId");
        adminMapper.updateUserAuthorityReuse(userAuthorId, sysId, from, to, reason, scope, actor);
        return userAuthorId;
    }

    private Long insertMapping(Long userId, Long sysId, Long authorGrpId, String scope, LocalDate from, LocalDate to,
            String reason, String actor) {
        UserAuthority mapping = new UserAuthority();
        mapping.setUserId(userId);
        mapping.setSysId(sysId);
        mapping.setAuthorGrpId(authorGrpId);
        mapping.setValidFrom(from);
        mapping.setValidTo(to);
        mapping.setGrantReason(reason);
        mapping.setDataScopeCode(scope);
        mapping.markCreatedBy(actor);
        userAuthorityMapper.insertUserAuthority(mapping);
        return mapping.getUserAuthorId();
    }

    /** UPDATE_PERIOD: 아직 끝나지 않은 개인 예외의 종료일을 뒤로 연장한다(시작일부터 최대 1년, 비직원은 계정 만료일 이내). */
    private UserAuthorityHistory extend(CamelHashMap user, UserAuthAdminRequests.Change change, String requestReason, String actor,
            LocalDate today) {
        requireReason(requestReason);
        CamelHashMap existing = requireOwned(user.getLong("userId"), change.userAuthorId(), change.version());
        requireActiveNotSelf(user, actor);
        LocalDate oldTo = existing.getLocalDate("validTo");
        LocalDate from = existing.getLocalDate("validFrom");
        LocalDate newTo = change.validTo();
        if (oldTo != null && oldTo.isBefore(today)) {
            throw new BusinessException(UserAuthorityErrorCode.ALREADY_ENDED);
        }
        if (newTo == null || (oldTo != null && !newTo.isAfter(oldTo)) || newTo.isBefore(today)
                || (from != null && ChronoUnit.DAYS.between(from, newTo) > MAX_PERIOD_DAYS)) {
            throw new BusinessException(UserAuthorityErrorCode.PERIOD_INVALID);
        }
        requireWithinAccount(user, newTo);
        Long sysId = existing.getLong("sysId");
        Long grpId = existing.getLong("authorGrpId");
        LocalDate checkFrom = oldTo == null ? today : oldTo.plusDays(1);
        if (adminMapper.countGroupHeld(user.getLong("userId"), sysId, grpId, checkFrom, newTo) > 0) {
            throw new BusinessException(UserAuthorityErrorCode.INHERITED_ROLE);
        }
        if (adminMapper.countPersonalOverlap(user.getLong("userId"), sysId, grpId, checkFrom, newTo, change.userAuthorId()) > 0) {
            throw new BusinessException(UserAuthorityErrorCode.PERIOD_OVERLAP);
        }
        if (userAuthorityMapper.updateUserAuthorityPeriod(change.userAuthorId(), from, newTo, actor, change.version()) == 0) {
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        String reason = change.reason() == null || change.reason().isBlank() ? requestReason : requestReason + " / " + change.reason();
        return UserAuthorityHistory.of(AuthorityAction.UPDATE_PERIOD, user.getLong("userId"), sysId, grpId, change.userAuthorId(), from,
                newTo, from, oldTo, StringUtils.truncate(reason, REASON_MAX), actor);
    }

    /** REVOKE: 개인 예외 회수. userAuthorId 없이 그룹 보유 역할을 지정하면 상속 역할 회수 시도로 보고 거부한다. */
    private UserAuthorityHistory revoke(Long userId, UserAuthAdminRequests.Change change, String requestReason, String actor,
            LocalDate today) {
        requireReason(requestReason);
        if (change.userAuthorId() == null) {
            boolean inherited = change.sysId() != null && change.authorGrpId() != null
                    && adminMapper.countGroupHeld(userId, change.sysId(), change.authorGrpId(), today, today) > 0;
            throw new BusinessException(inherited ? UserAuthorityErrorCode.INHERITED_ROLE : UserAuthorityErrorCode.INVALID_CHANGE_REQUEST);
        }
        CamelHashMap existing = requireOwned(userId, change.userAuthorId(), change.version());
        return endAuthority(existing, requestReason, actor, today);
    }

    /** 시작 전(valid_from 이 오늘 이후)이면 삭제, 시작된 것은 종료일을 어제로 바꿔 이력을 남긴다(기간 CHECK 유지). */
    private UserAuthorityHistory endAuthority(CamelHashMap row, String reason, String actor, LocalDate today) {
        Long id = row.getLong("userAuthorId");
        LocalDate from = row.getLocalDate("validFrom");
        LocalDate to = row.getLocalDate("validTo");
        if (to != null && to.isBefore(today)) {
            throw new BusinessException(UserAuthorityErrorCode.ALREADY_ENDED);
        }
        boolean planned = from != null && !from.isBefore(today);
        int affected = planned ? userAuthorityMapper.deleteUserAuthority(id, row.getLocalDateTime("updatedAt"))
                : adminMapper.updateUserAuthorityEnd(id, today.minusDays(1), actor, row.getLocalDateTime("updatedAt"));
        if (affected == 0) {
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        return UserAuthorityHistory.of(AuthorityAction.REVOKE, row.getLong("userId"), row.getLong("sysId"), row.getLong("authorGrpId"),
                id, null, planned ? null : today.minusDays(1), from, to, StringUtils.truncate(reason, REASON_MAX), actor);
    }

    /** 변경 대상 매핑이 요청 사용자 소유이고 version 이 있는지 확인(IDOR 방지). 반환 행에 userId 가 포함된다. */
    private CamelHashMap requireOwned(Long userId, Long userAuthorId, java.time.LocalDateTime version) {
        if (userAuthorId == null || version == null) {
            throw new BusinessException(UserAuthorityErrorCode.INVALID_CHANGE_REQUEST);
        }
        CamelHashMap existing = userAuthorityMapper.selectUserAuthority(userAuthorId)
                .orElseThrow(() -> new BusinessException(CommonErrorCode.NOT_FOUND));
        if (!userId.equals(existing.getLong("userId"))) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND);
        }
        existing.set("updatedAt", version); // 화면이 본 버전으로 낙관적 잠금 비교
        return existing;
    }

    private void requireActiveNotSelf(CamelHashMap user, String actor) {
        if (!STATUS_ACTIVE.equals(user.getString("statusCode"))) {
            throw new BusinessException(UserAuthorityErrorCode.ACCOUNT_NOT_ACTIVE);
        }
        if (Objects.equals(user.getString("loginId"), actor)) {
            throw new BusinessException(UserAuthorityErrorCode.SELF_GRANT_FORBIDDEN);
        }
    }

    /** 신규 기간: 시작·종료 필수, 시작은 오늘 이후, 종료는 시작 이후, 최대 365일. */
    private void validateNewPeriod(LocalDate from, LocalDate to, LocalDate today) {
        if (from == null || to == null || from.isBefore(today) || to.isBefore(from)
                || ChronoUnit.DAYS.between(from, to) > MAX_PERIOD_DAYS) {
            throw new BusinessException(UserAuthorityErrorCode.PERIOD_INVALID);
        }
    }

    /** 비직원은 개인 예외 종료일이 계정 만료일을 넘을 수 없다. */
    private void requireWithinAccount(CamelHashMap user, LocalDate to) {
        boolean nonEmployee = user.getLong("employeeId") == null;
        LocalDate accountTo = user.getLocalDate("validTo");
        if (nonEmployee && accountTo != null && to.isAfter(accountTo)) {
            throw new BusinessException(UserAuthorityErrorCode.ACCOUNT_EXPIRY_EXCEEDED);
        }
    }

    private void requireReason(String reason) {
        int length = reason == null ? 0 : reason.trim().length();
        if (length < UserAuthAdminRequests.REASON_MIN || length > REASON_MAX) {
            throw new BusinessException(UserAuthorityErrorCode.REASON_REQUIRED);
        }
    }

    /** 사용자 행 잠금. 없으면 404. */
    private CamelHashMap lockUser(Long userId) {
        return adminMapper.selectUserForUpdate(userId).orElseThrow(() -> new BusinessException(CommonErrorCode.NOT_FOUND));
    }

    private CamelHashMap findUser(Long userId) {
        return adminMapper.selectUserDetail(userId).orElseThrow(() -> new BusinessException(CommonErrorCode.NOT_FOUND));
    }

    private static String copyResultOf(BusinessException e) {
        String code = e.getErrorCode().getCode();
        if (UserAuthorityErrorCode.PERIOD_OVERLAP.getCode().equals(code) || UserAuthorityErrorCode.INHERITED_ROLE.getCode().equals(code)) {
            return COPY_DUP;
        }
        return UserAuthorityErrorCode.ACCOUNT_EXPIRY_EXCEEDED.getCode().equals(code) ? COPY_EXPIRED : COPY_FAIL;
    }

    /** 처리 순서: 회수 → 연장 → 추가 (회수로 비운 역할을 같은 요청에서 다시 추가할 수 있다). */
    private static int actionOrder(AuthorityAction action) {
        return switch (action) {
            case REVOKE -> 0;
            case UPDATE_PERIOD -> 1;
            default -> 2;
        };
    }

    private static int scopeRank(String scope) {
        return SCOPE_RANK.getOrDefault(scope, 1);
    }

    private static UserAuthAdminResponses.UserItem toUserItem(CamelHashMap row, LocalDate today) {
        LocalDate minTo = row.getLocalDate("minValidTo");
        Integer days = minTo == null ? null : (int) ChronoUnit.DAYS.between(today, minTo);
        return new UserAuthAdminResponses.UserItem(row.getLong("userId"), row.getString("loginId"), row.getString("userNm"),
                row.getString("deptNm"), row.getString("userTypeCode"), row.getString("acctStatus"), days,
                row.getInt("revokeNeeded", 0) == 1);
    }

    private static UserAuthAdminResponses.PersonalItem toPersonalItem(CamelHashMap row, LocalDate today) {
        LocalDate from = row.getLocalDate("validFrom");
        LocalDate to = row.getLocalDate("validTo");
        Integer dDay = to == null ? null : (int) ChronoUnit.DAYS.between(today, to);
        String status;
        if (to != null && to.isBefore(today)) {
            status = "ENDED";
        } else if (from != null && from.isAfter(today)) {
            status = "PLANNED";
        } else {
            status = dDay != null && dDay <= DEFAULT_EXPIRING_DAYS ? "EXPIRING" : "ACTIVE";
        }
        return new UserAuthAdminResponses.PersonalItem(row.getLong("userAuthorId"), row.getLong("sysId"), row.getLong("authorGrpId"),
                row.getString("authorGrpCode"), row.getString("authorGrpNm"), row.getString("dataScopeCode"), from, to, dDay, status,
                row.getString("grantReason"), row.getString("grantedBy"), row.getString("heldByGroup"), row.getLocalDateTime("updatedAt"));
    }

    private static UserAuthAdminResponses.InheritedItem toInheritedItem(CamelHashMap row) {
        return new UserAuthAdminResponses.InheritedItem(row.getLong("userGroupId"), row.getString("groupCode"), row.getString("groupNm"),
                row.getString("joinTypeCode"), row.getLong("authorGrpId"), row.getString("authorGrpCode"), row.getString("authorGrpNm"),
                row.getString("dataScopeCode"), row.getLocalDate("validFrom"), row.getLocalDate("validTo"));
    }

    private static UserAuthAdminResponses.EffectiveMenu toEffectiveMenu(CamelHashMap row) {
        Map<String, Boolean> sources = new LinkedHashMap<>();
        sources.put("GROUP", row.getInt("groupFlag", 0) == 1);
        sources.put("PERSONAL", row.getInt("personalFlag", 0) == 1);
        String joined = String.join("+", sources.entrySet().stream().filter(Map.Entry::getValue).map(Map.Entry::getKey).toList());
        return new UserAuthAdminResponses.EffectiveMenu(row.getLong("menuId"), row.getString("menuCode"), row.getString("menuNm"),
                row.getLong("parentMenuId"), row.getString("inquireYn"), row.getString("createYn"), row.getString("updateYn"),
                row.getString("deleteYn"), row.getString("exportYn"), joined);
    }
}
