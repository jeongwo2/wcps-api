package com.ruda.wcp.module.access.menu.service;

import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.JsonUtils;
import com.ruda.wcp.global.util.ListUtils;
import com.ruda.wcp.module.access.menu.MenuErrorCode;
import com.ruda.wcp.module.access.menu.dto.admin.MenuAdminRequests;
import com.ruda.wcp.module.access.menu.dto.admin.MenuAdminResponses;
import com.ruda.wcp.module.access.menu.mapper.MenuAdminMapper;
import com.ruda.wcp.module.access.menu.mapper.MenuMapper;
import com.ruda.wcp.module.system.application.service.ApplicationService;
import com.ruda.wcp.global.security.AdministratorChecker;
import com.ruda.wcp.global.audit.HistoryRecorder;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.menu.service.MenuAdminService
 * 프로그램 목적: 메뉴 관리(AMM_MENU_TREE) 화면 업무 - 트리·상세·등록·수정/이동·순서·삭제·영향도·이력·프로그램 선택
 *  - 업무 설명: 9자리 ID 채번·이동 재채번은 기존 MenuService 로직을 재사용하고, 이 클래스는 화면 규칙을 덧붙인다.
 *    (version 낙관적 잠금, 시스템 메뉴 잠금, 변경 사유, 화면 프로그램 연결과 지원 버튼 정리, 변경 이력, 링크 URL 검증)
 *  - 권한: 최고관리자(AdministratorChecker)만. 개발 PL·감사 담당자 같은 역할별 행위 권한은 WCPS 에 없어 구현하지 않는다 [확인 필요].
 *  - 메뉴 캐시: WCPS 는 메뉴를 매 요청 DB 에서 읽으므로 캐시 무효화·갱신 API 는 만들지 않는다 [확인 필요].
 * 주요 기능: 1) 조회(getTree/getDetail/getImpact/getHistories/getPrograms) 2) create 3) update 4) sort 5) delete
 * 변경이력: 2026.12.14  WCPS    최초작성
 *           2026.12.29  WCPS    update·sort 를 단계별 메서드로 분리 — 동작·API 변경 없음
 * ============================================================================
 */
@Slf4j
@Service // 업무 서비스
@RequiredArgsConstructor // final 필드 생성자 주입
public class MenuAdminService {

    private static final String TARGET_CODE = "MENU";
    private static final String YES = "Y";
    private static final String NO = "N";
    private static final String DB_GROUP = "group";
    private static final String DB_MAIN = "main";
    private static final String DB_POPUP = "popup";
    private static final String DB_LINK = "link";
    private static final int SORT_STEP = 10;
    private static final int DEFAULT_SORT_GAP = 10;
    private static final int REASON_MIN = 2;
    private static final int REASON_MAX = 200;
    private static final int HISTORY_VALUE_MAX = 500;
    private static final String ACTION_CREATE = "CREATE";
    private static final String ACTION_UPDATE = "UPDATE";
    private static final String ACTION_MOVE = "MOVE";
    private static final String ACTION_SORT = "SORT";
    private static final String ACTION_DELETE = "DELETE";
    private static final String IMPACT_DELETE = "DELETE";
    private static final String IMPACT_UNUSE = "UNUSE";
    private static final String IMPACT_MOVE = "MOVE";
    private static final String WARN_PROG_LINKED = "MNU_W01";
    private static final Pattern IPV4_LITERAL = Pattern.compile("^\\d{1,3}(\\.\\d{1,3}){3}$");
    private static final List<String> BLOCKED_HOST_SUFFIX = List.of(".local", ".internal", ".localhost", ".lan", ".intranet");

    private final MenuMapper menuMapper;
    private final MenuAdminMapper adminMapper;
    private final MenuService menuService;
    private final ApplicationService applicationService;
    private final AdministratorChecker administratorChecker;
    private final HistoryRecorder historyRecorder;

    // ------------------------------------------------------------------ [1 단계] 조회

    /** 시스템 메뉴 전체(평면) + 건수 요약. 숨김·미사용 포함 여부는 파라미터로 거른다. */
    @Transactional(readOnly = true)
    public MenuAdminResponses.TreeResult getTree(Long sysId, boolean includeHidden, boolean includeUnused) {
        administratorChecker.requireAdministrator();
        applicationService.requireSystem(sysId);
        List<CamelHashMap> rows = adminMapper.selectTree(sysId);
        Map<Long, CamelHashMap> byId = ListUtils.toMap(rows, row -> row.getLong("menuId"));
        List<MenuAdminResponses.TreeItem> all = new ArrayList<>();
        for (CamelHashMap row : rows) {
            boolean effUse = effectiveUse(row, byId);
            all.add(new MenuAdminResponses.TreeItem(row.getLong("menuId"), row.getLong("parentMenuId"), row.getString("menuCode"),
                    row.getString("menuNm"), toApiType(row.getString("menuTypeCode")), levelOf(row.getLong("menuId")),
                    row.getInt("sortOrdr", 0), row.getString("displayYn"), row.getString("useYn"), effUse ? YES : NO,
                    row.getString("sysMenuYn"), row.getInt("childCnt", 0), row.getString("progCode"), row.getInt("version", 0)));
        }
        int hidden = (int) all.stream().filter(i -> NO.equals(i.displayYn())).count();
        int unused = (int) all.stream().filter(i -> NO.equals(i.useYn())).count();
        List<MenuAdminResponses.TreeItem> items = all.stream()
                .filter(i -> includeHidden || YES.equals(i.displayYn()))
                .filter(i -> includeUnused || YES.equals(i.effUseYn()))
                .toList();
        return new MenuAdminResponses.TreeResult(items, all.size(), all.size() - hidden, hidden, unused);
    }

    /** 메뉴 상세(연결 프로그램·권한 보유 요약 포함). */
    @Transactional(readOnly = true)
    public MenuAdminResponses.Detail getDetail(Long menuId) {
        administratorChecker.requireAdministrator();
        CamelHashMap row = findDetail(menuId);
        String dbType = row.getString("menuTypeCode");
        boolean link = DB_LINK.equals(dbType);
        MenuAdminResponses.ProgInfo prog = adminMapper.selectScreenProgram(menuId)
                .map(p -> new MenuAdminResponses.ProgInfo(p.getLong("progId"), p.getString("progCode"), p.getString("progNm"),
                        p.getString("progUrl"), parseButtons(p.getString("btnCodes")), adminMapper.countApiLinks(menuId)))
                .orElse(null);
        return new MenuAdminResponses.Detail(menuId, row.getLong("sysId"), row.getLong("parentMenuId"), row.getString("parentMenuNm"),
                row.getString("menuCode"), row.getString("menuNm"), toApiType(dbType), levelOf(menuId),
                link ? null : row.getString("menuUrl"), link ? row.getString("menuUrl") : null, row.getString("iconCode"),
                row.getInt("sortOrdr", 0), row.getString("displayYn"), row.getString("useYn"), row.getString("sysMenuYn"),
                row.getString("menuDesc"), row.getInt("childCnt", 0), prog, adminMapper.countRoles(menuId),
                adminMapper.countUsers(menuId), row.getString("updatedBy"), row.getLocalDateTime("updatedAt"), row.getInt("version", 0));
    }

    @Transactional(readOnly = true)
    public MenuAdminResponses.Availability checkCode(Long sysId, String code) {
        administratorChecker.requireAdministrator();
        applicationService.requireSystem(sysId);
        return new MenuAdminResponses.Availability(menuMapper.countMenuCode(sysId, code, null) == 0);
    }

    /** 삭제·미사용·이동 확인창 영향 건수. 열릴 때마다 다시 조회한다. */
    @Transactional(readOnly = true)
    public MenuAdminResponses.Impact getImpact(Long menuId, String action, Long newParentId) {
        administratorChecker.requireAdministrator();
        CamelHashMap row = findDetail(menuId);
        Long sysId = row.getLong("sysId");
        List<CamelHashMap> tree = adminMapper.selectTree(sysId);
        List<CamelHashMap> descendants = descendants(tree, menuId);
        int descendantUse = (int) descendants.stream().filter(d -> YES.equals(d.getString("useYn"))).count();
        int children = row.getInt("childCnt", 0);
        int author = menuMapper.countMenuAuthor(menuId);
        int favorite = menuMapper.countMenuFavorite(menuId);
        int prog = menuMapper.countMenuProgram(menuId);
        Long newId = null;
        Integer newLevel = null;
        if (IMPACT_MOVE.equals(action) && newParentId != null) {
            menuService.findMenu(sysId, newParentId);
            newId = menuService.nextMenuId(newParentId, new HashSet<>(menuMapper.selectAllMenuIdsSnapshot()));
            newLevel = MenuIdPolicy.level(newId);
        }
        boolean locked = YES.equals(row.getString("sysMenuYn"));
        boolean deletable = children == 0 && !locked;
        return new MenuAdminResponses.Impact(action == null ? IMPACT_DELETE : action, children, descendants.size(), descendantUse,
                author, adminMapper.countUsers(menuId), favorite, prog, deletable, locked, newId, newLevel);
    }

    @Transactional(readOnly = true)
    public PageResponse<MenuAdminResponses.HistoryItem> getHistories(Long menuId, MenuAdminRequests.HistorySearch condition) {
        administratorChecker.requireAdministrator();
        String code = findDetail(menuId).getString("menuCode");
        long total = adminMapper.countHistories(code, condition);
        List<MenuAdminResponses.HistoryItem> items = total == 0 ? List.of()
                : adminMapper.selectHistories(code, condition).stream().map(MenuAdminResponses.HistoryItem::from).toList();
        return PageResponse.of(items, total, condition);
    }

    @Transactional(readOnly = true)
    public PageResponse<MenuAdminResponses.ProgramItem> getPrograms(MenuAdminRequests.ProgramSearch condition) {
        administratorChecker.requireAdministrator();
        applicationService.requireSystem(condition.getSysId());
        long total = adminMapper.countPrograms(condition);
        List<MenuAdminResponses.ProgramItem> items = total == 0 ? List.of()
                : adminMapper.selectPrograms(condition).stream()
                        .map(p -> new MenuAdminResponses.ProgramItem(p.getLong("progId"), p.getString("progCode"), p.getString("progNm"),
                                p.getString("progUrl"), parseButtons(p.getString("btnCodes")), 0, p.getInt("linkedMenuCnt", 0)))
                        .toList();
        return PageResponse.of(items, total, condition);
    }

    // ------------------------------------------------------------------ [3 단계] 핵심 저장

    /**
     * 메소드명 : create
     * 하는 일  : 메뉴 등록. [1] 시스템·네임스페이스 잠금 → [2] 코드·부모·유형·대상 검증 → [3] 9자리 ID 채번 → [4] INSERT·화면 프로그램 연결 → [5] 이력
     * @throws BusinessException MNU_001 코드 중복, MNU_002 부모/깊이, MNU_007 최상위 유형, MNU_011~013 대상 오류
     */
    @Transactional
    public MenuAdminResponses.Saved create(MenuAdminRequests.Save request) {
        String actor = administratorChecker.requireAdministrator();
        Long sysId = request.sysId();
        if (sysId == null) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        applicationService.requireSystem(sysId);
        menuMapper.lockMenuNamespace();
        if (menuMapper.countMenuCode(sysId, request.menuCode(), null) > 0) {
            throw new BusinessException(MenuErrorCode.MENU_CODE_DUPLICATED);
        }
        checkParentAndType(sysId, null, request);
        Target target = resolveTarget(request, null);
        boolean locked = YES.equals(request.sysMenuYn());
        if (locked) {
            requireReason(request.changeReason());
        }
        long menuId = menuService.nextMenuId(request.parentMenuId(), new HashSet<>(menuMapper.selectAllMenuIds()));
        CamelHashMap menu = menuParam(menuId, sysId, request, target.dbType(), target.menuUrl(), request.menuCode(), actor,
                request.sortOrdr() != null ? request.sortOrdr() : nextSort(sysId, request.parentMenuId()));
        adminMapper.insertMenu(menu);
        List<MenuAdminResponses.Warning> warnings = new ArrayList<>();
        if (target.prog() != null) {
            linkProgram(menuId, target.prog(), actor, warnings);
        }
        record(request.menuCode(), menuId, ACTION_CREATE, null, summary(request.menuNm(), target.dbType(), request.useYn()),
                request.changeReason());
        log.info("[메뉴] 등록 완료: sysId={}, menuId={}", sysId, menuId);
        return new MenuAdminResponses.Saved(menuId, 0, 0, warnings);
    }

    /**
     * 메소드명 : update
     * 하는 일  : 메뉴 수정·이동. 상위가 바뀌면 하위 포함 재채번(기존 MenuService.reparentMenuIds) 후 화면 프로그램·버튼 권한을 정리한다.
     * @throws BusinessException MNU_010 버전 충돌, MNU_006 코드 변경, MNU_008 시스템 잠금, MNU_009 사유 필수, MNU_014 유형 변경 불가
     */
    @Transactional
    public MenuAdminResponses.Saved update(Long menuId, MenuAdminRequests.Save request) {
        String actor = administratorChecker.requireAdministrator();
        menuMapper.lockMenuNamespace();
        CamelHashMap before = findDetail(menuId);
        Long sysId = before.getLong("sysId");

        // 1) 검증 (순서를 바꾸면 사용자가 받는 오류 메시지가 달라진다)
        requireSameMenu(before, sysId, request);
        checkParentAndType(sysId, menuId, request);
        Change change = Change.of(before, request);
        requireAllowedChange(before, change, request);
        Target target = resolveTarget(request, before.getString("menuTypeCode"));

        // 2) 이동이면 ID 를 다시 채번한다. 연결 프로그램은 ID 가 바뀌기 전에 읽어 둔다
        Optional<CamelHashMap> oldProg = adminMapper.selectScreenProgram(menuId);
        long currentId = change.moved() ? menuService.reparentMenuIds(sysId, menuId, request.parentMenuId()) : menuId;

        // 3) 저장: version 이 같을 때만 갱신된다
        int sortOrdr = request.sortOrdr() != null ? request.sortOrdr() : before.getInt("sortOrdr", 0);
        CamelHashMap menu = menuParam(currentId, sysId, request, target.dbType(), target.menuUrl(), request.menuCode(), actor, sortOrdr);
        menu.set("useYn", change.useAfter()).set("sysMenuYn", change.lockAfter());
        if (adminMapper.updateMenu(menu, request.version()) == 0) {
            throw new BusinessException(MenuErrorCode.VERSION_CONFLICT);
        }

        // 4) 프로그램 연결·버튼 권한 정리 → 변경 이력
        List<MenuAdminResponses.Warning> warnings = new ArrayList<>();
        int cleaned = syncProgram(currentId, oldProg.orElse(null), target.prog(), actor, warnings);
        recordUpdate(before, request, target, change, menuId, currentId);
        log.info("[메뉴] 수정 완료: sysId={}, menuId={}, moved={}", sysId, currentId, change.moved());
        return new MenuAdminResponses.Saved(currentId, request.version() + 1, cleaned, warnings);
    }

    /** 다른 시스템의 메뉴가 아닌지, 그 사이 다른 사용자가 고치지 않았는지, 코드를 바꾸지 않았는지 확인한다. */
    private void requireSameMenu(CamelHashMap before, Long sysId, MenuAdminRequests.Save request) {
        if (request.sysId() != null && !request.sysId().equals(sysId)) {
            throw new BusinessException(MenuErrorCode.SYSTEM_MISMATCH);
        }
        if (request.version() == null || request.version() != before.getInt("version", 0)) {
            throw new BusinessException(MenuErrorCode.VERSION_CONFLICT);
        }
        if (!Objects.equals(before.getString("menuCode"), request.menuCode())) {
            throw new BusinessException(MenuErrorCode.MENU_CODE_IMMUTABLE);
        }
    }

    /**
     * 시스템 메뉴는 잠금을 유지한 채 이동·미사용할 수 없다. 이동·미사용·잠금 변경은 사유가 필요하고,
     * 하위가 있는 메뉴는 그룹이 아닌 유형으로 바꿀 수 없다.
     */
    private void requireAllowedChange(CamelHashMap before, Change change, MenuAdminRequests.Save request) {
        String lockBefore = before.getString("sysMenuYn");
        boolean movedOrUnused = change.moved() || change.unused();
        if (YES.equals(lockBefore) && YES.equals(change.lockAfter()) && movedOrUnused) {
            throw new BusinessException(MenuErrorCode.SYS_LOCKED);
        }
        if (movedOrUnused || !Objects.equals(change.lockAfter(), lockBefore)) {
            requireReason(request.changeReason());
        }
        if (before.getInt("childCnt", 0) > 0 && !MenuAdminRequests.TYPE_GROUP.equals(request.menuTypeCode())) {
            throw new BusinessException(MenuErrorCode.TYPE_CHANGE_NOT_ALLOWED);
        }
    }

    /** 수정 전·후 요약을 이력에 남긴다. 이동이면 옛 ID 와 새 ID 를 함께 적는다. */
    private void recordUpdate(CamelHashMap before, MenuAdminRequests.Save request, Target target, Change change,
            long oldId, long newId) {
        String beforeText = summary(before.getString("menuNm"), before.getString("menuTypeCode"), before.getString("useYn"));
        String afterText = summary(request.menuNm(), target.dbType(), change.useAfter())
                + (change.moved() ? " 이동 " + oldId + "->" + newId : "");
        record(request.menuCode(), newId, change.moved() ? ACTION_MOVE : ACTION_UPDATE, beforeText, afterText, request.changeReason());
    }

    /** 부모별 형제 순서 일괄 저장(10,20,30..). menu_id 오름차순으로 갱신해 교착을 막고, 하나라도 버전이 다르면 전체 롤백한다. */
    @Transactional
    public MenuAdminResponses.SortResult sort(MenuAdminRequests.Sort request) {
        String actor = administratorChecker.requireAdministrator();
        Long sysId = request.sysId();
        applicationService.requireSystem(sysId);
        menuMapper.lockMenuNamespace();
        List<CamelHashMap> tree = adminMapper.selectTree(sysId);
        Map<Long, CamelHashMap> byId = ListUtils.toMap(tree, row -> row.getLong("menuId"));

        // 1) 요청 전체를 먼저 검증해 저장 계획을 만든다
        Map<Long, SortPlan> plan = planSort(request.groups(), tree);

        // 2) menu_id 오름차순으로 저장한다
        Set<Long> changedParents = new HashSet<>();
        int updated = 0;
        for (Long id : plan.keySet().stream().sorted().toList()) {
            CamelHashMap current = byId.get(id);
            if (applySort(id, current, plan.get(id), actor)) {
                changedParents.add(current.getLong("parentMenuId"));
                updated++;
            }
        }

        // 3) 순서가 실제로 바뀐 묶음만 이력을 남긴다
        for (MenuAdminRequests.SortGroup group : request.groups()) {
            if (changedParents.contains(group.parentMenuId())) {
                recordSort(sysId, group, byId);
            }
        }
        return new MenuAdminResponses.SortResult(updated);
    }

    /** 형제 묶음마다 '보낸 순서 = 새 순서(10, 20, 30..)' 로 정한다. */
    private Map<Long, SortPlan> planSort(List<MenuAdminRequests.SortGroup> groups, List<CamelHashMap> tree) {
        Set<Long> seenParents = new HashSet<>();
        Map<Long, SortPlan> plan = new HashMap<>();
        for (MenuAdminRequests.SortGroup group : groups) {
            // 같은 형제 묶음의 두 번째 요청이 앞선 순서·버전을 덮어쓰지 않도록 한다.
            if (!seenParents.add(group.parentMenuId())) {
                throw new BusinessException(CommonErrorCode.INVALID_INPUT);
            }
            requireAllSiblings(group, tree);
            for (int i = 0; i < group.items().size(); i++) {
                MenuAdminRequests.SortItem item = group.items().get(i);
                plan.put(item.menuId(), new SortPlan((i + 1) * SORT_STEP, item.version()));
            }
        }
        return plan;
    }

    /** 형제 일부만 보내면 순서가 겹치므로, 같은 부모의 메뉴를 빠짐없이 한 번씩 보내야 한다. */
    private void requireAllSiblings(MenuAdminRequests.SortGroup group, List<CamelHashMap> tree) {
        Set<Long> siblings = new HashSet<>();
        for (CamelHashMap row : tree) {
            if (Objects.equals(row.getLong("parentMenuId"), group.parentMenuId())) {
                siblings.add(row.getLong("menuId"));
            }
        }
        List<Long> ids = group.items().stream().map(MenuAdminRequests.SortItem::menuId).toList();
        if (ListUtils.hasDuplicates(ids)) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        if (!siblings.equals(new HashSet<>(ids))) {
            throw new BusinessException(MenuErrorCode.REORDER_MISMATCH);
        }
    }

    /**
     * 메뉴 1건의 순서를 저장한다.
     * @return 실제로 바꿨으면 true. 순서가 같으면 version 만 확인하고 false
     */
    private boolean applySort(Long id, CamelHashMap current, SortPlan plan, String actor) {
        if (current.getInt("sortOrdr", 0) == plan.sortOrdr()) {
            if (current.getInt("version", 0) != plan.version()) {
                throw new BusinessException(MenuErrorCode.VERSION_CONFLICT);
            }
            return false;
        }
        if (adminMapper.updateSortVersioned(id, plan.sortOrdr(), plan.version(), actor) == 0) {
            throw new BusinessException(MenuErrorCode.VERSION_CONFLICT);
        }
        return true;
    }

    /** 최상위 묶음은 시스템(ROOT_sysId), 그 외는 부모 메뉴를 이력의 대상으로 삼는다. */
    private void recordSort(Long sysId, MenuAdminRequests.SortGroup group, Map<Long, CamelHashMap> byId) {
        Long parentId = group.parentMenuId();
        String key = parentId == null ? "ROOT_" + sysId : byId.get(parentId).getString("menuCode");
        Long refId = parentId == null ? sysId : parentId;
        String memo = StringUtils.truncate("형제 " + group.items().size() + "건 순서 저장", HISTORY_VALUE_MAX);
        historyRecorder.recordMasterChange(TARGET_CODE, key, refId, ACTION_SORT, null, memo);
    }

    /** 삭제: 하위 0건·시스템 메뉴 아님일 때만. 권한·즐겨찾기·프로그램 연결을 함께 삭제하고 삭제 전 스냅샷을 이력에 남긴다. */
    @Transactional
    public MenuAdminResponses.Deleted delete(Long menuId, Integer version, String reason) {
        administratorChecker.requireAdministrator();
        menuMapper.lockMenuNamespace();
        CamelHashMap before = findDetail(menuId);
        if (version == null || version != before.getInt("version", 0)) {
            throw new BusinessException(MenuErrorCode.VERSION_CONFLICT);
        }
        requireReason(reason);
        if (YES.equals(before.getString("sysMenuYn"))) {
            throw new BusinessException(MenuErrorCode.SYS_LOCKED);
        }
        if (before.getInt("childCnt", 0) > 0) {
            throw new BusinessException(MenuErrorCode.HAS_CHILDREN);
        }
        Long sysId = before.getLong("sysId");
        String snapshot = JsonUtils.toJson(Map.of("menu_id", menuId, "menu_code", before.getString("menuCode"),
                "menu_nm", before.getString("menuNm"), "type", before.getString("menuTypeCode"),
                "roles", adminMapper.countRoles(menuId), "favorites", menuMapper.countMenuFavorite(menuId)));
        adminMapper.deleteAuthorMenus(menuId);
        adminMapper.deleteFavorites(menuId);
        adminMapper.deleteAllProgLinks(menuId);
        if (menuMapper.deleteMenu(sysId, menuId) == 0) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND);
        }
        record(before.getString("menuCode"), menuId, ACTION_DELETE, StringUtils.truncate(snapshot, HISTORY_VALUE_MAX), null, reason);
        log.info("[메뉴] 삭제 완료: sysId={}, menuId={}", sysId, menuId);
        return new MenuAdminResponses.Deleted(menuId);
    }

    // ------------------------------------------------------------------ 내부 처리

    private CamelHashMap findDetail(Long menuId) {
        return adminMapper.selectDetail(menuId).orElseThrow(() -> new BusinessException(CommonErrorCode.NOT_FOUND));
    }

    /** 상위 메뉴 존재·순환·깊이(채번 가능 여부)와 최상위 유형을 검증한다. */
    private void checkParentAndType(Long sysId, Long menuId, MenuAdminRequests.Save request) {
        com.ruda.wcp.module.access.menu.model.Menu probe = new com.ruda.wcp.module.access.menu.model.Menu();
        probe.setSysId(sysId);
        probe.setMenuId(menuId);
        probe.setParentMenuId(request.parentMenuId());
        menuService.validateParent(probe);
        if (request.parentMenuId() == null && !MenuAdminRequests.TYPE_GROUP.equals(request.menuTypeCode())) {
            throw new BusinessException(MenuErrorCode.ROOT_MUST_BE_GROUP);
        }
        if (request.parentMenuId() != null && MenuIdPolicy.level(request.parentMenuId()) >= 3) {
            throw new BusinessException(MenuErrorCode.INVALID_PARENT); // 4단계 금지
        }
    }

    /** 유형별 대상 검증: PAGE 는 화면 프로그램 또는 URL, LINK 는 https 외부 주소, GROUP 은 대상 없음. */
    private Target resolveTarget(MenuAdminRequests.Save request, String beforeDbType) {
        String type = request.menuTypeCode();
        if (MenuAdminRequests.TYPE_GROUP.equals(type)) {
            return new Target(DB_GROUP, null, null);
        }
        if (MenuAdminRequests.TYPE_LINK.equals(type)) {
            validateLinkUrl(request.linkUrl());
            return new Target(DB_LINK, request.linkUrl(), null);
        }
        String dbType = DB_POPUP.equals(beforeDbType) ? DB_POPUP : DB_MAIN; // 기존 팝업형은 유지
        if (request.progId() != null) {
            CamelHashMap prog = adminMapper.selectProgramInfo(request.progId()).orElseThrow(() -> new BusinessException(MenuErrorCode.PROGRAM_NOT_AVAILABLE));
            boolean ok = "SCR".equals(prog.getString("progTypeCd")) && YES.equals(prog.getString("useYn"));
            if (!ok) {
                throw new BusinessException(MenuErrorCode.PROGRAM_NOT_AVAILABLE);
            }
            return new Target(dbType, prog.getString("progUrl"), prog);
        }
        if (StringUtils.isBlank(request.menuUrl())) {
            throw new BusinessException(MenuErrorCode.PAGE_TARGET_REQUIRED);
        }
        if (request.menuUrl().contains("//") || request.menuUrl().contains("..")) {
            throw new BusinessException(MenuErrorCode.PAGE_TARGET_REQUIRED);
        }
        return new Target(dbType, request.menuUrl(), null);
    }

    /** SSRF 방어: https 만, 로컬·사설·링크로컬 IP 리터럴과 내부 도메인 접미사 차단(DNS 조회는 하지 않는다). */
    private void validateLinkUrl(String url) {
        if (StringUtils.isBlank(url)) {
            throw new BusinessException(MenuErrorCode.LINK_URL_INVALID);
        }
        try {
            URI uri = new URI(url.trim());
            String host = uri.getHost();
            if (!"https".equalsIgnoreCase(uri.getScheme()) || host == null || uri.getUserInfo() != null) {
                throw new BusinessException(MenuErrorCode.LINK_URL_INVALID);
            }
            String lower = host.toLowerCase();
            if ("localhost".equals(lower) || BLOCKED_HOST_SUFFIX.stream().anyMatch(lower::endsWith)) {
                throw new BusinessException(MenuErrorCode.LINK_URL_INVALID);
            }
            boolean literal = IPV4_LITERAL.matcher(lower).matches() || lower.startsWith("[");
            if (literal && isInternalAddress(lower.replace("[", "").replace("]", ""))) {
                throw new BusinessException(MenuErrorCode.LINK_URL_INVALID);
            }
        } catch (URISyntaxException e) {
            throw new BusinessException(MenuErrorCode.LINK_URL_INVALID);
        }
    }

    private boolean isInternalAddress(String literal) {
        try {
            InetAddress address = InetAddress.getByName(literal); // 숫자 리터럴만 들어오므로 DNS 조회가 일어나지 않는다
            return address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isSiteLocalAddress()
                    || address.isLinkLocalAddress();
        } catch (UnknownHostException e) {
            return true; // 해석 불가 리터럴은 거부
        }
    }

    private CamelHashMap menuParam(long menuId, Long sysId, MenuAdminRequests.Save request, String dbType, String url, String code,
            String actor, int sortOrdr) {
        return new CamelHashMap().set("menuId", menuId).set("sysId", sysId).set("parentMenuId", request.parentMenuId())
                .set("menuCode", code).set("menuNm", request.menuNm().trim()).set("menuTypeCode", dbType).set("menuUrl", url)
                .set("iconCode", request.iconNm()).set("sortOrdr", sortOrdr)
                .set("displayYn", request.displayYn() == null ? YES : request.displayYn())
                .set("useYn", request.useYn() == null ? YES : request.useYn()).set("menuDesc", request.menuDesc())
                .set("sysMenuYn", request.sysMenuYn() == null ? NO : request.sysMenuYn()).set("actor", actor);
    }

    private int nextSort(Long sysId, Long parentId) {
        int max = 0;
        for (CamelHashMap row : adminMapper.selectTree(sysId)) {
            if (Objects.equals(row.getLong("parentMenuId"), parentId)) {
                max = Math.max(max, row.getInt("sortOrdr", 0));
            }
        }
        return max + DEFAULT_SORT_GAP;
    }

    /** 화면 프로그램 연결을 교체하고, 지원하지 않게 된 버튼 권한을 정리한다. 정리한 역할 수를 돌려준다. */
    private int syncProgram(long menuId, CamelHashMap oldProg, CamelHashMap newProg, String actor,
            List<MenuAdminResponses.Warning> warnings) {
        Long oldId = oldProg == null ? null : oldProg.getLong("progId");
        Long newId = newProg == null ? null : newProg.getLong("progId");
        if (Objects.equals(oldId, newId)) {
            return 0;
        }
        adminMapper.deleteScreenProgramLinks(menuId);
        if (newProg != null) {
            linkProgram(menuId, newProg, actor, warnings);
        }
        Set<String> removed = new HashSet<>(parseButtons(oldProg == null ? null : oldProg.getString("btnCodes")));
        if (newProg != null) {
            removed.removeAll(parseButtons(newProg.getString("btnCodes")));
        }
        if (removed.isEmpty()) {
            return 0;
        }
        CamelHashMap flags = new CamelHashMap().set("inquire", removed.contains("READ")).set("create", removed.contains("CREATE"))
                .set("update", removed.contains("UPDATE")).set("delete", removed.contains("DELETE")).set("export", removed.contains("EXCEL"));
        int roles = adminMapper.countRolesWithButtons(menuId, flags);
        if (roles > 0) {
            adminMapper.clearAuthorButtons(menuId, flags, actor);
        }
        return roles;
    }

    private void linkProgram(long menuId, CamelHashMap prog, String actor, List<MenuAdminResponses.Warning> warnings) {
        Long progId = prog.getLong("progId");
        int others = adminMapper.countProgramLinkedMenus(progId, menuId);
        adminMapper.insertMenuProg(menuId, progId, actor);
        if (others > 0) {
            warnings.add(new MenuAdminResponses.Warning(WARN_PROG_LINKED, "다른 메뉴 " + others + "개와 같은 프로그램입니다."));
        }
    }

    private void requireReason(String reason) {
        int length = reason == null ? 0 : reason.trim().length();
        if (length < REASON_MIN || length > REASON_MAX) {
            throw new BusinessException(MenuErrorCode.REASON_REQUIRED);
        }
    }

    private void record(String menuCode, long menuId, String action, String before, String after, String reason) {
        String afterWithReason = StringUtils.isBlank(reason) ? after : "[" + reason.trim() + "] " + StringUtils.defaultString(after);
        historyRecorder.recordMasterChange(TARGET_CODE, menuCode, menuId, action, StringUtils.truncate(before, HISTORY_VALUE_MAX), StringUtils.truncate(afterWithReason, HISTORY_VALUE_MAX));
    }

    private static String summary(String name, String dbType, String useYn) {
        return name + " / " + dbType + " / 사용 " + useYn;
    }

    /** 9자리 규칙을 따르지 않는 기존(레거시) ID 는 레벨 0 으로 표시한다. */
    private static int levelOf(long menuId) {
        try {
            return MenuIdPolicy.level(menuId);
        } catch (IllegalArgumentException e) {
            return 0;
        }
    }

    private static String toApiType(String dbType) {
        if (DB_GROUP.equals(dbType)) {
            return MenuAdminRequests.TYPE_GROUP;
        }
        return DB_LINK.equals(dbType) ? MenuAdminRequests.TYPE_LINK : MenuAdminRequests.TYPE_PAGE;
    }

    /** tb_prog.btn_codes(READ,CREATE,UPDATE,DELETE,EXCEL 쉼표 구분) 를 대문자 목록으로 만든다. */
    private static List<String> parseButtons(String codes) {
        if (StringUtils.isBlank(codes)) {
            return List.of();
        }
        return Arrays.stream(codes.split(",")).map(String::trim).filter(s -> !s.isEmpty()).map(String::toUpperCase).distinct().toList();
    }

    /** 상위 중 하나라도 미사용이면 실효 미사용. */
    private static boolean effectiveUse(CamelHashMap row, Map<Long, CamelHashMap> byId) {
        CamelHashMap cursor = row;
        int guard = 0;
        while (cursor != null && guard++ < 10) {
            if (NO.equals(cursor.getString("useYn"))) {
                return false;
            }
            Long parent = cursor.getLong("parentMenuId");
            cursor = parent == null ? null : byId.get(parent);
        }
        return true;
    }

    private static List<CamelHashMap> descendants(List<CamelHashMap> tree, Long rootId) {
        List<Long> queue = new ArrayList<>(List.of(rootId));
        List<CamelHashMap> result = new ArrayList<>();
        for (int i = 0; i < queue.size(); i++) {
            Long parent = queue.get(i);
            for (CamelHashMap row : tree) {
                if (Objects.equals(row.getLong("parentMenuId"), parent)) {
                    result.add(row);
                    queue.add(row.getLong("menuId"));
                }
            }
        }
        return result;
    }

    private record Target(String dbType, String menuUrl, CamelHashMap prog) {
    }

    /** 순서 저장 계획 1건: 새 정렬값과 화면이 보낸 version. */
    private record SortPlan(int sortOrdr, int version) {
    }

    /** 수정 요청이 기존 값에서 무엇을 바꾸는지. 요청에 없는(null) 값은 기존 값을 유지한다. */
    private record Change(boolean moved, boolean unused, String useAfter, String lockAfter) {

        static Change of(CamelHashMap before, MenuAdminRequests.Save request) {
            String useBefore = before.getString("useYn");
            String useAfter = request.useYn() == null ? useBefore : request.useYn();
            String lockAfter = request.sysMenuYn() == null ? before.getString("sysMenuYn") : request.sysMenuYn();
            boolean moved = !Objects.equals(before.getLong("parentMenuId"), request.parentMenuId());
            boolean unused = YES.equals(useBefore) && NO.equals(useAfter); // 사용 → 미사용으로 바뀌는 경우
            return new Change(moved, unused, useAfter, lockAfter);
        }
    }
}
