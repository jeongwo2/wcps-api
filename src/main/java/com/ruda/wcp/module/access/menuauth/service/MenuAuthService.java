package com.ruda.wcp.module.access.menuauth.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.api.ExportFile;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.excel.ExcelUtils;
import com.ruda.wcp.global.excel.ExcelUtils.ExcelColumn;
import com.ruda.wcp.global.util.MaskingUtils;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.access.menuauth.MenuAuthErrorCode;
import com.ruda.wcp.module.access.menuauth.dto.MenuAuthRequests;
import com.ruda.wcp.module.access.menuauth.dto.MenuAuthRequests.MenuAction;
import com.ruda.wcp.module.access.menuauth.dto.MenuAuthResponses;
import com.ruda.wcp.module.access.menuauth.mapper.MenuAuthMapper;
import com.ruda.wcp.module.access.userrole.mapper.UserAuthorityAdminMapper;
import com.ruda.wcp.global.security.AdministratorChecker;
import com.ruda.wcp.global.code.PlatformCodes;
import com.ruda.wcp.global.audit.HistoryRecorder;
import com.ruda.wcp.global.audit.AccessAction;
import com.ruda.wcp.global.audit.LogRecorder;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.menuauth.service.MenuAuthService
 * 프로그램 목적: 메뉴권한 관리(AMM_MENU_AUTH) - 역할별 메뉴·버튼 권한 매트릭스 조회·저장·전체초기화, 보유자 명단, 변경이력, 엑셀, 사용자 시뮬레이션
 *  - 업무 설명: 역할(tb_author_grp)마다 메뉴(tb_menu) x 5개 행위(조회·등록·수정·삭제·엑셀, tb_author_menu)를 정한다.
 *    저장은 변경분(diff)만 받아 "현재 값 + 요청 = 목표 상태"를 만들고, 규칙을 모두 검증한 뒤 반영한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 역할 목록·메뉴 트리·매트릭스 조회  2) 매트릭스 저장(검증→diff 반영→이력)  3) 전체초기화
 *             4) 보유자 명단(마스킹+접근 이력)  5) 변경이력·엑셀  6) 사용자 실효 권한 시뮬레이션
 * 코딩 순서 : ① 관리자 확인 → ② 역할 행 잠금·낙관적 잠금 → ③ 목표 상태 계산 → ④ 규칙 검증 → ⑤ 반영 → ⑥ 이력
 *  - 허용 의존 : global, shared, module.access.userrole.mapper(실효 역할 조회 재사용)
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.14  WCPS    최초작성 (설계서 SDS-AMM_MENU_AUTH v0.1)
 * ============================================================================
 */
@Slf4j
@Service // 업무 로직 Bean
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본은 조회 전용, 변경 메서드만 @Transactional
public class MenuAuthService {

    private static final String MENU_TYPE_PAGE = "PAGE";
    private static final String ACTION_SAVE = "SAVE";
    private static final String ACTION_UNLOCK_SAVE = "UNLOCK_SAVE";
    private static final String ACTION_RESET = "RESET";
    private static final String LOG_TARGET_TYPE = "ROLE_HOLDER";
    private static final String SOURCE_PERSONAL = "PERSONAL";
    private static final String SOURCE_GROUP = "GROUP";
    private static final int HISTORY_VALUE_MAX = 500;
    private static final int HISTORY_MAX_DAYS = 366;
    private static final int BASE_DATE_RANGE_YEARS = 1;
    private static final String EXPORT_FILE_PREFIX = "role-menu-matrix";
    private static final String EXPORT_SHEET_NAME = "메뉴권한";

    /** 저장·표시 대상 행위(UNMASK 는 tb_author_menu 컬럼이 없어 제외). */
    private static final List<MenuAction> STORED_ACTIONS =
            List.of(MenuAction.READ, MenuAction.CREATE, MenuAction.UPDATE, MenuAction.DELETE, MenuAction.EXCEL);

    private final MenuAuthMapper menuAuthMapper;
    private final UserAuthorityAdminMapper userAuthorityAdminMapper;
    private final AdministratorChecker administratorChecker;
    private final HistoryRecorder historyRecorder;
    private final LogRecorder logRecorder;

    // ------------------------------------------------------------------ [1~2 단계] 조회

    /** 역할 목록(메뉴 수·보유자 수 포함)과 기본/업무 건수. */
    public MenuAuthResponses.RoleList searchRoles(MenuAuthRequests.RoleSearch condition) {
        administratorChecker.requireAdministrator();
        LocalDate today = DateTimeUtils.today();
        List<MenuAuthResponses.RoleItem> items = menuAuthMapper.selectRoleList(condition, today).stream()
                .map(r -> new MenuAuthResponses.RoleItem(r.getLong("roleId"), r.getString("roleCode"), r.getString("roleNm"),
                        r.getString("roleTypeCode"), r.getString("sysDfltYn"), r.getString("useYn"),
                        r.getInteger("menuCnt"), r.getInteger("userCnt"), r.getLocalDateTime("version")))
                .toList();
        int total = menuAuthMapper.countRoles(condition);
        Map<String, Integer> byType = menuAuthMapper.selectRoleTypeCounts(condition).stream()
                .collect(Collectors.toMap(r -> r.getString("roleTypeCode"), r -> r.getInteger("cnt")));
        return new MenuAuthResponses.RoleList(items, total, condition.getPage(), condition.getSize(),
                byType.getOrDefault("SYS", 0), byType.getOrDefault("BIZ", 0));
    }

    /** 시스템 메뉴 트리(지원 행위·시스템 메뉴 표시 포함). 숨김(display_yn=N) 메뉴도 부모 상속 행으로 내려준다. */
    public List<MenuAuthResponses.MenuNode> getMenuTree(Long sysId) {
        administratorChecker.requireAdministrator();
        return menuAuthMapper.selectMenusBySystem(sysId).stream()
                .map(m -> new MenuAuthResponses.MenuNode(m.getLong("menuId"), m.getLong("parentMenuId"), m.getString("menuNm"),
                        m.getString("menuTypeCode"), m.getString("displayYn"), m.getString("sysMenuYn"), m.getInteger("sortOrdr"),
                        supportedActions(m)))
                .toList();
    }

    /** 역할의 메뉴 권한 매트릭스. version(역할 updated_at)을 저장 때 되돌려 보내 동시 수정을 막는다. */
    public MenuAuthResponses.Matrix getMatrix(Long roleId) {
        administratorChecker.requireAdministrator();
        CamelHashMap role = findRole(roleId);
        List<MenuAuthResponses.MatrixItem> items = toPermMap(menuAuthMapper.selectRoleMatrix(roleId, role.getLong("sysId"))).entrySet().stream()
                .filter(e -> !e.getValue().isEmpty())
                .map(e -> new MenuAuthResponses.MatrixItem(e.getKey(), ordered(e.getValue())))
                .toList();
        return new MenuAuthResponses.Matrix(roleId, role.getString("roleCode"), role.getString("roleNm"), role.getString("sysDfltYn"),
                role.getString("useYn"), role.getString("dataScopeCode"), role.getLocalDateTime("version"), role.getString("updatedBy"),
                role.getLocalDateTime("version"), items);
    }

    // ------------------------------------------------------------------ [3 단계] 저장·초기화

    /**
     * 메소드명 : saveMatrix
     * 하는 일  : 변경분을 목표 상태로 합쳐 검증한 뒤 반영한다. 하나라도 위반하면 전체 롤백(부분 저장 없음).
     *            [1] 역할 행 잠금·기본 역할·버전 확인 → [2] 목표 상태 계산 → [3] 규칙 검증 → [4] diff 반영 → [5] 이력
     * @throws BusinessException MAU_001~010, COM_404, COM_409(동시 수정)
     */
    @Transactional
    public MenuAuthResponses.SaveResult saveMatrix(Long roleId, MenuAuthRequests.Save request) {
        String actor = administratorChecker.requireAdministrator();
        if (request.items().size() > MenuAuthRequests.MAX_ITEMS) {
            throw new BusinessException(MenuAuthErrorCode.SIZE_EXCEEDED);
        }
        CamelHashMap role = lockRole(roleId, request.version());
        boolean sysRole = isProtectedRole(role);
        if (sysRole && !validReason(request.unlockReason(), MenuAuthRequests.UNLOCK_REASON_MIN)) {
            throw new BusinessException(MenuAuthErrorCode.SYS_ROLE_LOCKED);
        }

        // current = 저장된 권한, target = 요청을 반영한 권한
        Long sysId = role.getLong("sysId");
        Map<Long, CamelHashMap> menus = menuMap(sysId);
        Map<Long, Set<MenuAction>> current = toPermMap(menuAuthMapper.selectRoleMatrix(roleId, sysId));
        Map<Long, Set<MenuAction>> target = new HashMap<>(current);
        applyItems(request.items(), menus, target);
        validateTarget(request.items(), menus, current, target);
        requireReasonWhenExcelAdded(request, current, target);

        int changed = request.items().stream().mapToInt(i -> symmetricDiff(current.getOrDefault(i.menuId(), Set.of()), target.get(i.menuId()))).sum();
        int affected = menuAuthMapper.countRoleHolders(roleId, DateTimeUtils.today());
        if (changed == 0) {
            return new MenuAuthResponses.SaveResult(0, request.version(), affected);
        }
        persistDiff(roleId, request.items(), current, target, actor);
        touchRole(roleId, request.version(), actor);
        recordMatrixChange(role, roleId, request, current, target);
        log.info("[메뉴권한] 매트릭스 저장: roleId={}, changed={}", roleId, changed);
        return new MenuAuthResponses.SaveResult(changed, findRole(roleId).getLocalDateTime("version"), affected);
    }

    /** 엑셀 다운로드 권한을 새로 주는 경우에는 변경 사유가 필요하다. */
    private void requireReasonWhenExcelAdded(MenuAuthRequests.Save request, Map<Long, Set<MenuAction>> current,
            Map<Long, Set<MenuAction>> target) {
        boolean excelAdded = request.items().stream().anyMatch(i -> target.get(i.menuId()).contains(MenuAction.EXCEL)
                && !current.getOrDefault(i.menuId(), Set.of()).contains(MenuAction.EXCEL));
        if (excelAdded && !validReason(request.changeReason(), MenuAuthRequests.REASON_MIN)) {
            throw new BusinessException(MenuAuthErrorCode.REASON_REQUIRED);
        }
    }

    /** 변경 전후를 이력에 남긴다. 보호 역할은 잠금 해제 사유를 함께 기록한다. */
    private void recordMatrixChange(CamelHashMap role, Long roleId, MenuAuthRequests.Save request,
            Map<Long, Set<MenuAction>> current, Map<Long, Set<MenuAction>> target) {
        boolean sysRole = isProtectedRole(role);
        String reason = sysRole ? request.unlockReason() + " / " + nvl(request.changeReason()) : request.changeReason();
        historyRecorder.recordMasterChange(HistoryRecorder.TARGET_ROLE_MATRIX, role.getString("roleCode"), role.getString("roleNm"), roleId,
                sysRole ? ACTION_UNLOCK_SAVE : ACTION_SAVE, describe(request.items(), current), describe(request.items(), target),
                StringUtils.truncate(reason, MenuAuthRequests.REASON_MAX * 2));
    }

    /** 전체초기화: 역할의 시스템 내 메뉴 권한을 모두 지우고(옵션: API 권한도) 이력을 남긴다. 기본 역할은 금지. */
    @Transactional
    public MenuAuthResponses.ResetResult resetMatrix(Long roleId, MenuAuthRequests.Reset request) {
        String actor = administratorChecker.requireAdministrator();
        CamelHashMap role = lockRole(roleId, request.version());
        if (isProtectedRole(role)) {
            throw new BusinessException(MenuAuthErrorCode.SYS_ROLE_RESET_FORBIDDEN);
        }
        if (!role.getString("roleCode").equals(request.confirmCode())) { // 대소문자까지 서버가 재검증
            throw new BusinessException(MenuAuthErrorCode.RESET_CONFIRM_MISMATCH);
        }
        Long sysId = role.getLong("sysId");
        int affected = menuAuthMapper.countRoleHolders(roleId, DateTimeUtils.today());
        int menuCnt = menuAuthMapper.deleteAllAuthorMenus(roleId, sysId);
        int apiCnt = YesNo.Y.equals(request.includeApi()) ? menuAuthMapper.deleteAuthorProgs(roleId, sysId) : 0;
        touchRole(roleId, request.version(), actor);
        historyRecorder.recordMasterChange(HistoryRecorder.TARGET_ROLE_MATRIX, role.getString("roleCode"), role.getString("roleNm"), roleId,
                ACTION_RESET, "메뉴 " + menuCnt + "건, API " + apiCnt + "건", "0건", StringUtils.truncate(request.resetReason(), MenuAuthRequests.REASON_MAX));
        log.info("[메뉴권한] 전체초기화: roleId={}, menu={}, api={}", roleId, menuCnt, apiCnt);
        return new MenuAuthResponses.ResetResult(menuCnt, apiCnt, findRole(roleId).getLocalDateTime("version"), affected);
    }

    // ------------------------------------------------------------------ [2 단계] 보유자·이력·엑셀·시뮬레이션

    /** 역할 보유자 명단. 성명·로그인ID 는 항상 마스킹하고 조회 사실을 개인정보 접근 이력에 남긴다(실패 시 차단). */
    public MenuAuthResponses.HolderList getHolders(Long roleId, MenuAuthRequests.HolderSearch condition, String clientIp) {
        String loginId = administratorChecker.requireAdministrator();
        findRole(roleId);
        LocalDate base = condition.getBaseDate() == null ? DateTimeUtils.today() : condition.getBaseDate();
        requireBaseDateInRange(base);
        List<MenuAuthResponses.Holder> items = menuAuthMapper.selectRoleHolders(roleId, condition, base).stream()
                .map(h -> new MenuAuthResponses.Holder(h.getLong("userId"), maskLoginId(h.getString("loginId")),
                        MaskingUtils.maskName(h.getString("userNm")), h.getString("deptNm"), h.getString("sourceType"),
                        h.getString("groupNm"), h.getLocalDate("validFrom"), h.getLocalDate("validTo"), h.getString("statusCode")))
                .toList();
        logRecorder.recordPersonalDataAccess(loginId, LOG_TARGET_TYPE, String.valueOf(roleId), AccessAction.VIEW.code(),
                "역할 보유자 명단 조회", clientIp);
        return new MenuAuthResponses.HolderList(items, menuAuthMapper.countRoleHolderRows(roleId, condition, base), condition.getPage(),
                condition.getSize(), menuAuthMapper.countRoleHoldersBySource(roleId, base, SOURCE_PERSONAL),
                menuAuthMapper.countRoleHoldersBySource(roleId, base, SOURCE_GROUP));
    }

    /** 매트릭스 변경이력(기간 최대 1년). */
    public MenuAuthResponses.HistoryList getHistory(Long roleId, MenuAuthRequests.HistorySearch condition) {
        administratorChecker.requireAdministrator();
        findRole(roleId);
        LocalDate from = condition.getFromDate();
        LocalDate to = condition.getToDate();
        if (from != null && to != null && (to.isBefore(from) || from.plusDays(HISTORY_MAX_DAYS).isBefore(to))) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        List<MenuAuthResponses.HistoryItem> items = menuAuthMapper.selectMatrixHistory(roleId, condition).stream()
                .map(h -> new MenuAuthResponses.HistoryItem(h.getLong("changeHisId"), h.getLocalDateTime("createdAt"), h.getString("createdBy"),
                        h.getString("actionCode"), h.getString("targetNm"), h.getString("beforeVal"), h.getString("afterVal"),
                        h.getString("changeReason")))
                .toList();
        return new MenuAuthResponses.HistoryList(items, menuAuthMapper.countMatrixHistory(roleId, condition), condition.getPage(), condition.getSize());
    }

    /** 저장된 값 기준 메뉴 x 행위 표(엑셀). 허용/미허용/미지원을 구분한다. */
    @Transactional
    public ExportFile exportMatrix(Long roleId, String reason, String clientIp) {
        String loginId = administratorChecker.requireAdministrator();
        reason = reason.strip();
        if (reason.length() < 5) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        ExportFile file = exportMatrix(roleId);
        logRecorder.recordPersonalDataAccess(loginId, LOG_TARGET_TYPE, String.valueOf(roleId), "EXPORT", reason, clientIp);
        return file;
    }

    public ExportFile exportMatrix(Long roleId) {
        administratorChecker.requireAdministrator();
        CamelHashMap role = findRole(roleId);
        Long sysId = role.getLong("sysId");
        List<CamelHashMap> menus = menuAuthMapper.selectMenusBySystem(sysId);
        Map<Long, Set<MenuAction>> perms = toPermMap(menuAuthMapper.selectRoleMatrix(roleId, sysId));
        List<ExcelColumn<CamelHashMap>> columns = new ArrayList<>();
        columns.add(new ExcelColumn<>("메뉴", m -> (m.getLong("parentMenuId") == null ? "" : "  └ ") + m.getString("menuNm")));
        for (MenuAction action : STORED_ACTIONS) {
            columns.add(new ExcelColumn<>(actionLabel(action), m -> cellText(m, action, perms.getOrDefault(m.getLong("menuId"), Set.of()))));
        }
        return ExcelUtils.toTimestampedExportFile(EXPORT_FILE_PREFIX, EXPORT_SHEET_NAME, columns, menus);
    }

    /**
     * 사용자 실효 권한 시뮬레이션: 저장하지 않고 roleId 의 권한을 items 로 바꿨을 때 사용자의 메뉴별 허용 행위가 어떻게 달라지는지 계산한다.
     * 사용자가 그 역할을 기준일에 보유하지 않으면 변화가 없다(holdsRole=false).
     */
    public MenuAuthResponses.Simulation simulate(Long userId, MenuAuthRequests.Simulate request) {
        administratorChecker.requireAdministrator();
        userAuthorityAdminMapper.selectUserDetail(userId).orElseThrow(() -> new BusinessException(CommonErrorCode.NOT_FOUND));
        LocalDate base = request.baseDate() == null ? DateTimeUtils.today() : request.baseDate();
        requireBaseDateInRange(base);
        CamelHashMap role = findRole(request.roleId());
        if (!request.sysId().equals(role.getLong("sysId"))) {
            throw new BusinessException(MenuAuthErrorCode.MENU_NOT_IN_SYSTEM);
        }
        List<Long> roleIds = userAuthorityAdminMapper.selectEffectiveRoles(userId, request.sysId(), base).stream()
                .map(r -> r.getLong("authorGrpId")).distinct().toList();
        if (!roleIds.contains(request.roleId())) {
            return new MenuAuthResponses.Simulation(userId, request.roleId(), false, base, List.of());
        }

        Map<Long, CamelHashMap> menus = menuMap(request.sysId());
        Map<Long, Map<Long, Set<MenuAction>>> byRole = permissionsByRole(roleIds, request.sysId());
        // 대상 역할만 요청 내용으로 바꾼 뒤, 전체 역할을 합친 결과를 전후 비교한다
        Map<Long, Set<MenuAction>> replaced = new HashMap<>(byRole.getOrDefault(request.roleId(), Map.of()));
        applyItems(request.items(), menus, replaced);
        Map<Long, Map<Long, Set<MenuAction>>> afterRoles = new HashMap<>(byRole);
        afterRoles.put(request.roleId(), replaced);

        List<MenuAuthResponses.SimulatedMenu> changes =
                changedMenus(mergeRoles(byRole.values()), mergeRoles(afterRoles.values()), menus);
        return new MenuAuthResponses.Simulation(userId, request.roleId(), true, base, changes);
    }

    /** 역할 ID → (메뉴 ID → 허용 행위). */
    private Map<Long, Map<Long, Set<MenuAction>>> permissionsByRole(List<Long> roleIds, Long sysId) {
        Map<Long, Map<Long, Set<MenuAction>>> byRole = new HashMap<>();
        for (CamelHashMap row : menuAuthMapper.selectMatrixByRoles(roleIds, sysId)) {
            byRole.computeIfAbsent(row.getLong("roleId"), k -> new HashMap<>()).put(row.getLong("menuId"), actionsOf(row));
        }
        return byRole;
    }

    /** 허용 행위가 달라지는 메뉴만 메뉴 ID 순으로 돌려준다. */
    private List<MenuAuthResponses.SimulatedMenu> changedMenus(Map<Long, Set<MenuAction>> before,
            Map<Long, Set<MenuAction>> after, Map<Long, CamelHashMap> menus) {
        List<MenuAuthResponses.SimulatedMenu> changes = new ArrayList<>();
        for (Long menuId : new TreeSet<>(union(before.keySet(), after.keySet()))) {
            Set<MenuAction> b = before.getOrDefault(menuId, Set.of());
            Set<MenuAction> a = after.getOrDefault(menuId, Set.of());
            if (!b.equals(a)) {
                changes.add(new MenuAuthResponses.SimulatedMenu(menuId, menus.containsKey(menuId) ? menus.get(menuId).getString("menuNm") : null,
                        ordered(b), ordered(a)));
            }
        }
        return changes;
    }

    /** 기존 데이터에서 기본 역할 플래그가 빠졌더라도 최고관리자 역할은 보호한다. */
    private boolean isProtectedRole(CamelHashMap role) {
        return YesNo.Y.equals(role.getString("sysDfltYn"))
                || PlatformCodes.ADMIN_AUTHOR_GRP_CODE.equals(role.getString("roleCode"));
    }

    // ------------------------------------------------------------------ 내부: 목표 상태·검증·반영

    /** 요청 items 를 목표 상태에 덮어쓴다(메뉴가 시스템에 없으면 거부, 모두 N 이면 빈 집합). UNMASK 는 검증 단계에서 거부한다. */
    private void applyItems(List<MenuAuthRequests.Item> items, Map<Long, CamelHashMap> menus, Map<Long, Set<MenuAction>> target) {
        Set<Long> seen = new HashSet<>();
        for (MenuAuthRequests.Item item : items) {
            if (!menus.containsKey(item.menuId())) {
                throw new BusinessException(MenuAuthErrorCode.MENU_NOT_IN_SYSTEM);
            }
            if (!seen.add(item.menuId())) {
                throw new BusinessException(CommonErrorCode.INVALID_INPUT); // 같은 메뉴 중복 요청
            }
            target.put(item.menuId(), item.actions().isEmpty() ? new HashSet<>() : EnumSet.copyOf(item.actions()));
        }
    }

    /** 규칙 검증: 지원 행위 → 조회 선행 → 상위 조회 → 하위 잔존. 서버는 조용히 고치지 않고 거부한다. */
    private void validateTarget(List<MenuAuthRequests.Item> items, Map<Long, CamelHashMap> menus,
            Map<Long, Set<MenuAction>> current, Map<Long, Set<MenuAction>> target) {
        Map<Long, List<Long>> children = new HashMap<>();
        menus.values().forEach(m -> {
            if (m.getLong("parentMenuId") != null) {
                children.computeIfAbsent(m.getLong("parentMenuId"), k -> new ArrayList<>()).add(m.getLong("menuId"));
            }
        });
        for (MenuAuthRequests.Item item : items) {
            Long menuId = item.menuId();
            Set<MenuAction> actions = target.get(menuId);
            Set<MenuAction> before = current.getOrDefault(menuId, Set.of());
            if (actions.contains(MenuAction.UNMASK)) {
                throw new BusinessException(MenuAuthErrorCode.UNSUPPORTED_ACTION); // 마스킹 해제 컬럼이 없다
            }
            List<MenuAction> supported = supportedActions(menus.get(menuId));
            for (MenuAction action : actions) {
                if (!supported.contains(action) && !before.contains(action)) {
                    throw new BusinessException(MenuAuthErrorCode.UNSUPPORTED_ACTION);
                }
            }
            if (!actions.isEmpty() && !actions.contains(MenuAction.READ)) {
                throw new BusinessException(MenuAuthErrorCode.READ_REQUIRED);
            }
            Long parentId = menus.get(menuId).getLong("parentMenuId");
            if (actions.contains(MenuAction.READ) && parentId != null && menus.containsKey(parentId)
                    && !target.getOrDefault(parentId, Set.of()).contains(MenuAction.READ)) {
                throw new BusinessException(MenuAuthErrorCode.PARENT_REQUIRED);
            }
            if (!actions.contains(MenuAction.READ) && anyDescendantGranted(menuId, children, target)) {
                throw new BusinessException(MenuAuthErrorCode.CHILD_GRANTED);
            }
        }
    }

    private boolean anyDescendantGranted(Long menuId, Map<Long, List<Long>> children, Map<Long, Set<MenuAction>> target) {
        for (Long child : children.getOrDefault(menuId, List.of())) {
            if (!target.getOrDefault(child, Set.of()).isEmpty() || anyDescendantGranted(child, children, target)) {
                return true;
            }
        }
        return false;
    }

    /** 변경된 메뉴만 INSERT/UPDATE/DELETE 한다(모두 N 이면 행 삭제). */
    private void persistDiff(Long roleId, List<MenuAuthRequests.Item> items, Map<Long, Set<MenuAction>> current,
            Map<Long, Set<MenuAction>> target, String actor) {
        List<Long> deletes = new ArrayList<>();
        for (MenuAuthRequests.Item item : items) {
            Long menuId = item.menuId();
            Set<MenuAction> after = target.get(menuId);
            boolean exists = current.containsKey(menuId);
            if (after.isEmpty()) {
                if (exists) {
                    deletes.add(menuId);
                }
            } else if (!exists) {
                menuAuthMapper.insertAuthorMenu(roleId, menuId, toPerm(after), actor);
            } else if (!after.equals(current.get(menuId))) {
                menuAuthMapper.updateAuthorMenu(roleId, menuId, toPerm(after), actor);
            }
        }
        if (!deletes.isEmpty()) {
            menuAuthMapper.deleteAuthorMenus(roleId, deletes);
        }
    }

    /** 역할 행 잠금 + 사용중지·버전 확인. 버전은 화면이 읽은 updated_at 과 같아야 한다. */
    private CamelHashMap lockRole(Long roleId, LocalDateTime version) {
        CamelHashMap role = menuAuthMapper.selectRoleForUpdate(roleId).orElseThrow(() -> new BusinessException(CommonErrorCode.NOT_FOUND));
        if (YesNo.N.equals(role.getString("useYn"))) {
            throw new BusinessException(MenuAuthErrorCode.ROLE_DISABLED);
        }
        if (!version.equals(role.getLocalDateTime("version"))) {
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        return role;
    }

    /** 낙관적 잠금 갱신. 0건이면 같은 순간에 다른 사용자가 먼저 저장한 것이다. */
    private void touchRole(Long roleId, LocalDateTime version, String actor) {
        if (menuAuthMapper.updateRoleVersion(roleId, version, actor) == 0) {
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
    }

    private CamelHashMap findRole(Long roleId) {
        return menuAuthMapper.selectRole(roleId).orElseThrow(() -> new BusinessException(CommonErrorCode.NOT_FOUND));
    }

    private Map<Long, CamelHashMap> menuMap(Long sysId) {
        Map<Long, CamelHashMap> map = new LinkedHashMap<>();
        menuAuthMapper.selectMenusBySystem(sysId).forEach(m -> map.put(m.getLong("menuId"), m));
        return map;
    }

    private void requireBaseDateInRange(LocalDate base) {
        LocalDate today = DateTimeUtils.today();
        if (base.isBefore(today.minusYears(BASE_DATE_RANGE_YEARS)) || base.isAfter(today.plusYears(BASE_DATE_RANGE_YEARS))) {
            throw new BusinessException(MenuAuthErrorCode.BASE_DATE_OUT_OF_RANGE);
        }
    }

    // ------------------------------------------------------------------ 내부: 변환·표시

    private static Map<Long, Set<MenuAction>> toPermMap(List<CamelHashMap> rows) {
        Map<Long, Set<MenuAction>> map = new HashMap<>();
        rows.forEach(r -> map.put(r.getLong("menuId"), actionsOf(r)));
        return map;
    }

    private static Set<MenuAction> actionsOf(CamelHashMap row) {
        Set<MenuAction> set = EnumSet.noneOf(MenuAction.class);
        if (YesNo.Y.equals(row.getString("inquireYn"))) {
            set.add(MenuAction.READ);
        }
        if (YesNo.Y.equals(row.getString("createYn"))) {
            set.add(MenuAction.CREATE);
        }
        if (YesNo.Y.equals(row.getString("updateYn"))) {
            set.add(MenuAction.UPDATE);
        }
        if (YesNo.Y.equals(row.getString("deleteYn"))) {
            set.add(MenuAction.DELETE);
        }
        if (YesNo.Y.equals(row.getString("exportYn"))) {
            set.add(MenuAction.EXCEL);
        }
        return set;
    }

    private static CamelHashMap toPerm(Set<MenuAction> actions) {
        return new CamelHashMap().set("inquireYn", yn(actions.contains(MenuAction.READ))).set("createYn", yn(actions.contains(MenuAction.CREATE)))
                .set("updateYn", yn(actions.contains(MenuAction.UPDATE))).set("deleteYn", yn(actions.contains(MenuAction.DELETE)))
                .set("exportYn", yn(actions.contains(MenuAction.EXCEL)));
    }

    private static String yn(boolean value) {
        return value ? YesNo.Y : YesNo.N;
    }

    /** 메뉴 행의 지원 행위(READ 는 항상 지원, UNMASK 는 지원하지 않는다). */
    private static List<MenuAction> supportedActions(CamelHashMap menu) {
        List<MenuAction> list = new ArrayList<>();
        list.add(MenuAction.READ);
        if (YesNo.Y.equals(menu.getString("suppCreateYn"))) {
            list.add(MenuAction.CREATE);
        }
        if (YesNo.Y.equals(menu.getString("suppUpdateYn"))) {
            list.add(MenuAction.UPDATE);
        }
        if (YesNo.Y.equals(menu.getString("suppDeleteYn"))) {
            list.add(MenuAction.DELETE);
        }
        if (YesNo.Y.equals(menu.getString("suppExcelYn"))) {
            list.add(MenuAction.EXCEL);
        }
        return list;
    }

    private static Map<Long, Set<MenuAction>> mergeRoles(Collection<Map<Long, Set<MenuAction>>> roles) {
        Map<Long, Set<MenuAction>> merged = new HashMap<>();
        for (Map<Long, Set<MenuAction>> role : roles) {
            role.forEach((menuId, actions) -> {
                if (!actions.isEmpty()) {
                    merged.computeIfAbsent(menuId, k -> EnumSet.noneOf(MenuAction.class)).addAll(actions);
                }
            });
        }
        return merged;
    }

    private static Set<Long> union(Set<Long> a, Set<Long> b) {
        Set<Long> set = new HashSet<>(a);
        set.addAll(b);
        return set;
    }

    private static List<MenuAction> ordered(Set<MenuAction> actions) {
        return STORED_ACTIONS.stream().filter(actions::contains).toList();
    }

    private static int symmetricDiff(Set<MenuAction> a, Set<MenuAction> b) {
        Set<MenuAction> diff = new HashSet<>(a);
        diff.addAll(b);
        Set<MenuAction> same = new HashSet<>(a);
        same.retainAll(b);
        diff.removeAll(same);
        return diff.size();
    }

    private static boolean validReason(String reason, int min) {
        return reason != null && reason.trim().length() >= min && reason.trim().length() <= MenuAuthRequests.REASON_MAX;
    }

    /** 이력용 요약: 변경 요청 메뉴만 "메뉴ID:행위,행위" 로 이어 500자 이내로 자른다. */
    private static String describe(List<MenuAuthRequests.Item> items, Map<Long, Set<MenuAction>> state) {
        String text = items.stream().map(i -> i.menuId() + ":" + ordered(state.getOrDefault(i.menuId(), Set.of())).stream()
                .map(Enum::name).collect(Collectors.joining(",")))
                .collect(Collectors.joining(";"));
        return StringUtils.truncate(text, HISTORY_VALUE_MAX);
    }

    /** 로그인 ID 마스킹: 앞 2자만 보이고 나머지는 *. (이메일 형식이 아니므로 MaskingUtils 의 이메일 규칙을 쓰지 않는다) */
    private static String maskLoginId(String loginId) {
        if (loginId == null || loginId.length() <= 2) {
            return loginId;
        }
        return loginId.substring(0, 2) + "*".repeat(loginId.length() - 2);
    }

    private static String nvl(String value) {
        return value == null ? "" : value;
    }

    private static String actionLabel(MenuAction action) {
        return switch (action) {
            case READ -> "조회";
            case CREATE -> "등록";
            case UPDATE -> "수정";
            case DELETE -> "삭제";
            case EXCEL -> "엑셀";
            case UNMASK -> "해제";
        };
    }

    private static String cellText(CamelHashMap menu, MenuAction action, Set<MenuAction> granted) {
        if (!supportedActions(menu).contains(action)) {
            return "미지원";
        }
        return granted.contains(action) ? "허용" : "미허용";
    }
}

/* ============================================================================
 * [코드 리뷰] 역할별 메뉴 권한 매트릭스 서비스. 데이터 흐름: Controller → 관리자 확인 → 역할 행 잠금(version) → 목표 상태 → 검증 → diff 반영 → 이력.
 * - 보안 관련: 관리자 전용, 보유자 명단 마스킹+개인정보 접근 이력, 엑셀 권한 신규 부여 시 사유 필수, 기본 역할 잠금 해제 사유(감사) → Sonar·ZAP 점검 대상.
 * - TODO:[개선안] 마지막 관리자 보호(권한 관리 메뉴 접근자 0명 방지), 보호 메뉴(sys_menu_yn) 부여자 분리, 권한 캐시 무효화는 캐시 도입 시 AFTER_COMMIT 이벤트로.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 목표 상태(diff 저장): 화면은 바뀐 것만 보내고, 서버는 "현재 값 위에 요청을 덮어쓴 값"을 만들어 규칙을 검사한 뒤 달라진 행만 쓴다.
 * 2) 낙관적 잠금: 역할의 updated_at 을 version 으로 쓴다. 내가 읽은 시각과 같을 때만 저장되고, 다르면 다른 사람이 먼저 저장한 것이라 409 로 막는다.
 * ============================================================================
 */
