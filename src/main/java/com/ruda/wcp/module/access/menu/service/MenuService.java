package com.ruda.wcp.module.access.menu.service;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.ArrayList;
import java.util.LinkedHashMap;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.api.SaveResponse;
import com.ruda.wcp.global.api.AvailabilityResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.ListUtils;
import com.ruda.wcp.module.access.menu.MenuErrorCode;
import com.ruda.wcp.module.access.menu.dto.request.MenuBaseRequest;
import com.ruda.wcp.module.access.menu.dto.request.MenuReorderRequest;
import com.ruda.wcp.module.access.menu.dto.request.MenuUpdateRequest;
import com.ruda.wcp.module.access.menu.dto.response.MenuDetailResponse;
import com.ruda.wcp.module.access.menu.dto.response.MenuDeleteCheckResponse;
import com.ruda.wcp.module.access.menu.dto.response.MenuNextIdResponse;
import com.ruda.wcp.module.access.menu.dto.response.MenuTreeResponse;
import com.ruda.wcp.module.access.menu.mapper.MenuMapper;
import com.ruda.wcp.module.access.menu.model.Menu;
import com.ruda.wcp.module.system.application.service.ApplicationService;
import com.ruda.wcp.global.security.AdministratorChecker;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.menu.service.MenuService
 * 프로그램 목적: 시스템별 메뉴 트리를 조회·등록·수정·순서 변경·삭제한다. 메뉴는 권한의 기준이라 최고관리자만 변경한다.
 *  - 업무 설명: 시스템(tb_sys) ─< 메뉴(tb_menu, 자기 참조 트리) ─< 권한그룹 메뉴 권한(tb_author_menu), 메뉴·API 연결(tb_menu_prog)
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 트리 조회(키워드 + 상위 경로 유지)  2) 상세  3) 등록·수정(코드 중복·상위 메뉴 순환 방지·낙관적 잠금)
 *             4) 형제 순서 변경  5) 삭제(하위·권한·프로그램 연결 확인)
 * 코딩 순서 : ① 관리자·시스템 확인 → ② 평면 목록 조회 → ③ 검증(코드·상위) → ④ 저장 → ⑤ 버전값 응답
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.12  WCPS    최초작성
 * ============================================================================
 */
@Service // 업무 로직 Bean 등록
@Slf4j
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본 읽기 전용 (변경 메서드만 쓰기 허용)
public class MenuService {

    private final MenuMapper menuMapper;
    private final ApplicationService applicationService;
    private final AdministratorChecker administratorChecker;

    /**
     * 메소드명 : getMenuTree
     * 하는 일  : [2 단계] 시스템 메뉴 트리. 키워드가 있으면 일치 메뉴 + 그 상위 경로만 남겨 트리 모양을 유지한다
     * @param sysId   시스템 PK
     * @param keyword 메뉴명·코드·URL 부분 일치 (선택)
     * @return 최상위 메뉴 목록 (children 포함)
     * @throws BusinessException COM_404 시스템 없음, COM_403 권한 없음
     */
    public List<MenuTreeResponse> getMenuTree(Long sysId, String keyword) {
        administratorChecker.requireAdministrator();
        applicationService.requireSystem(sysId);

        List<CamelHashMap> rows = menuMapper.selectMenuList(sysId);
        if (StringUtils.isNotBlank(keyword)) {
            String word = keyword.trim();
            // 공통 ListUtils.filterWithAncestors: 일치 메뉴 + 상위 경로
            rows = ListUtils.filterWithAncestors(rows, row -> StringUtils.containsIgnoreCase(row.getString("menuNm"), word)
                            || StringUtils.containsIgnoreCase(row.getString("menuCode"), word)
                            || StringUtils.containsIgnoreCase(row.getString("menuUrl"), word),
                    row -> row.getLong("menuId"), row -> row.getLong("parentMenuId"));
        }
        // 공통 ListUtils.buildTree: 평면 목록 → 트리 (CamelHashMap 에 children 키로 하위 목록을 채운다)
        return ListUtils.buildTree(rows, row -> row.getLong("menuId"), row -> row.getLong("parentMenuId"),
                        (row, children) -> row.put(MenuTreeResponse.CHILDREN_KEY, children))
                .stream()
                .map(MenuTreeResponse::from)
                .toList();
    }

    /**
     * 메소드명 : getMenu
     * 하는 일  : [1 단계] 메뉴 상세 (상위 메뉴명·감사 정보·버전값)
     * @throws BusinessException COM_404 메뉴 없음, COM_403 권한 없음
     */
    public MenuDetailResponse getMenu(Long sysId, Long menuId) {
        administratorChecker.requireAdministrator();
        return MenuDetailResponse.from(findMenu(sysId, menuId));
    }

    public MenuDeleteCheckResponse getDeleteCheck(Long sysId, Long menuId) {
        administratorChecker.requireAdministrator();
        findMenu(sysId, menuId);
        return new MenuDeleteCheckResponse(menuMapper.countChildMenus(menuId), menuMapper.countMenuAuthor(menuId),
                menuMapper.countMenuFavorite(menuId), menuMapper.countMenuProgram(menuId));
    }

    public AvailabilityResponse isMenuCodeAvailable(Long sysId, String code) {
        administratorChecker.requireAdministrator();
        applicationService.requireSystem(sysId);
        return new AvailabilityResponse(code, menuMapper.countMenuCode(sysId, code, null) == 0);
    }

    public MenuNextIdResponse getNextMenuId(Long sysId, Long parentMenuId) {
        administratorChecker.requireAdministrator();
        applicationService.requireSystem(sysId);
        if (parentMenuId != null) {
            findMenu(sysId, parentMenuId);
        }
        long id = nextMenuId(parentMenuId, new HashSet<>(menuMapper.selectAllMenuIdsSnapshot()));
        return new MenuNextIdResponse(id, MenuIdPolicy.level(id));
    }

    /**
     * 메소드명 : createMenu
     * 하는 일  : [2 단계] 메뉴 등록. 시스템 확인 → 코드 중복 → 상위 메뉴 확인 → 저장
     * @return 생성 PK + 버전값
     * @throws BusinessException COM_404 시스템 없음, MNU_001 코드 중복, MNU_002 상위 메뉴 오류, COM_403
     * <pre>
     *  [사용처] MenuController.createMenu (POST /api/access/systems/{sysId}/menus)
     * </pre>
     */
    @Transactional // 쓰기 트랜잭션
    public SaveResponse createMenu(Long sysId, MenuBaseRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        applicationService.requireSystem(sysId);

        Menu menu = request.toModel(sysId, null);
        menuMapper.lockMenuNamespace();
        validateCode(menu);
        validateParent(menu);
        validateRootType(menu);
        menu.setMenuId(nextMenuId(menu.getParentMenuId(), new HashSet<>(menuMapper.selectAllMenuIds())));
        menu.markCreatedBy(loginId);
        // [주의] 동시 등록이 코드 검사를 함께 통과하면 UNIQUE(sys_id, menu_code) 위반 → GlobalExceptionHandler 가 409(COM_409)
        menuMapper.insertMenu(menu);
        log.info("[메뉴] 등록 완료: sysId={}, menuId={}", sysId, menu.getMenuId());
        return new SaveResponse(menu.getMenuId(), menuMapper.selectMenuVersion(menu.getMenuId()));
    }

    /**
     * 메소드명 : updateMenu
     * 하는 일  : [3 단계] 메뉴 수정. 존재 확인 → 코드 중복(자기 제외) → 상위 메뉴(자기·하위로 이동 금지) → 낙관적 잠금 수정
     * @return PK + 새 버전값
     * @throws BusinessException COM_404 없음, MNU_001, MNU_002, COM_409 버전 충돌, COM_403
     */
    @Transactional // 쓰기 트랜잭션
    public SaveResponse updateMenu(Long sysId, Long menuId, MenuUpdateRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        menuMapper.lockMenuNamespace();
        CamelHashMap before = findMenu(sysId, menuId);

        Menu menu = request.toModel(sysId, menuId);
        if (!Objects.equals(before.getString("menuCode"), menu.getMenuCode())) {
            throw new BusinessException(MenuErrorCode.MENU_CODE_IMMUTABLE);
        }
        validateCode(menu);
        validateParent(menu);
        validateRootType(menu);
        if (!Objects.equals(before.getLong("parentMenuId"), menu.getParentMenuId())) {
            // 재채번 전에 버전을 검사해 충돌한 요청이 참조 데이터를 이동시키지 않게 한다.
            if (!Objects.equals(menuMapper.selectMenuVersion(menuId), request.getVersion())) {
                throw new BusinessException(CommonErrorCode.CONFLICT);
            }
            menuId = reparentMenuIds(sysId, menuId, menu.getParentMenuId());
            menu.setMenuId(menuId);
        }
        menu.markUpdatedBy(loginId);
        // [1] 낙관적 잠금: 조회 이후 다른 관리자가 수정했다면 updated_at 이 달라 0건 → 공통 409(COM_409)
        if (menuMapper.updateMenu(menu, request.getVersion()) == 0) {
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        log.info("[메뉴] 수정 완료: sysId={}, menuId={}", sysId, menuId);
        return new SaveResponse(menuId, menuMapper.selectMenuVersion(menuId));
    }

    /**
     * 메소드명 : reorderMenus
     * 하는 일  : [3 단계] 같은 상위 메뉴의 하위 메뉴 순서 변경. 요청 목록이 현재 형제 목록과 정확히 같아야 한다
     * @param request 상위 메뉴 PK(최상위는 null) + 최종 순서 메뉴 PK 목록
     * @throws BusinessException COM_400 중복 PK, MNU_005 형제 목록 불일치, COM_404 시스템 없음, COM_403
     */
    @Transactional // 쓰기 트랜잭션
    public void reorderMenus(Long sysId, MenuReorderRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        applicationService.requireSystem(sysId);
        menuMapper.lockMenuNamespace();
        List<Long> menuIds = request.getMenuIds();
        if (ListUtils.hasDuplicates(menuIds)) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }

        // [1] 형제 확인: 조회 이후 메뉴가 추가·이동·삭제됐으면 일부만 재정렬되어 순서가 꼬이므로 거부하고 재조회를 안내
        Set<Long> siblings = new HashSet<>();
        for (CamelHashMap row : menuMapper.selectMenuList(sysId)) {
            if (Objects.equals(row.getLong("parentMenuId"), request.getParentMenuId())) {
                siblings.add(row.getLong("menuId"));
            }
        }
        if (!siblings.equals(new HashSet<>(menuIds))) {
            throw new BusinessException(MenuErrorCode.REORDER_MISMATCH);
        }
        // [2] 요청 순서대로 1, 2, 3 ... (UPDATE 1회)
        menuMapper.updateSortOrders(sysId, menuIds, loginId);
        log.info("[메뉴] 순서 변경 완료: sysId={}, parentMenuId={}, {}건", sysId, request.getParentMenuId(), menuIds.size());
    }

    /**
     * 메소드명 : deleteMenu
     * 하는 일  : [2 단계] 메뉴 삭제. 하위 메뉴·권한·프로그램 연결이 있으면 거부 (자동 연쇄 삭제하지 않음)
     * @throws BusinessException COM_404 없음, MNU_003 하위 메뉴 있음, MNU_004 연결 있음, COM_403
     */
    @Transactional // 쓰기 트랜잭션
    public void deleteMenu(Long sysId, Long menuId) {
        administratorChecker.requireAdministrator();
        menuMapper.lockMenuNamespace();
        findMenu(sysId, menuId);
        if (menuMapper.countChildMenus(menuId) > 0) {
            throw new BusinessException(MenuErrorCode.HAS_CHILDREN);
        }
        // 권한이 걸린 메뉴를 지우면 권한 설정이 조용히 사라지므로, 관리자가 먼저 권한·프로그램 연결을 해제하게 한다
        if (menuMapper.countMenuReferences(menuId) > 0) {
            throw new BusinessException(MenuErrorCode.IN_USE);
        }
        menuMapper.deleteMenu(sysId, menuId);
        log.info("[메뉴] 삭제 완료: sysId={}, menuId={}", sysId, menuId);
    }

    /** 메뉴 코드는 시스템 안에서 중복될 수 없다 (수정은 자기 자신 제외). */
    public void validateCode(Menu menu) {
        if (menuMapper.countMenuCode(menu.getSysId(), menu.getMenuCode(), menu.getMenuId()) > 0) {
            throw new BusinessException(MenuErrorCode.MENU_CODE_DUPLICATED);
        }
    }

    /**
     * 메소드명 : nextMenuId
     * 하는 일  : 같은 부모 아래 다음 메뉴 ID 를 계산한다. 규칙(9자리·3단계) 위반은 부모 지정 오류로 바꿔 던진다.
     * @param parentId 상위 메뉴 ID(최상위면 null)
     * @param used 이미 사용 중인 메뉴 ID 집합
     * @return 새 메뉴 ID
     * @throws BusinessException INVALID_PARENT
     * <pre>
     *  [사용처] createMenu
     * </pre>
     */
    public long nextMenuId(Long parentId, Set<Long> used) {
        try {
            return MenuIdPolicy.next(parentId, used);
        } catch (IllegalArgumentException error) {
            throw new BusinessException(MenuErrorCode.INVALID_PARENT);
        }
    }

    /**
     * 상위 변경 시 하위 메뉴도 함께 재채번한다. FK를 유지한 복제·참조 이전으로 권한·감사 연결을 보존한다.
     * 호출한 updateMenu 트랜잭션이 실패하면 전체 이전도 함께 롤백된다.
     */
    public long reparentMenuIds(Long sysId, Long rootId, Long parentId) {
        List<CamelHashMap> all = menuMapper.selectMenuList(sysId);
        Map<Long, CamelHashMap> byId = ListUtils.toMap(all, row -> row.getLong("menuId"));
        List<Long> subtree = collectSubtree(all, rootId);
        // 옛 ID → 새 ID. 전체 채번을 먼저 검증한다(4레벨이 되는 이동은 복제 전에 거부).
        Map<Long, Long> mapping = planNewMenuIds(subtree, rootId, parentId, byId);

        // [1] 새 ID 로 복제 → [2] 참조 이전 → [3] 옛 메뉴 삭제 → [4] 메뉴 코드 복원
        for (Long oldId : subtree) {
            Long targetParent = newParentOf(oldId, rootId, parentId, byId, mapping);
            if (menuMapper.cloneMenuId(sysId, oldId, mapping.get(oldId), targetParent) != 1) {
                throw new BusinessException(CommonErrorCode.CONFLICT);
            }
        }
        mapping.forEach(this::moveReferences);
        for (Long oldId : subtree) {
            menuMapper.deleteMenu(sysId, oldId);
        }
        for (Long oldId : subtree) {
            menuMapper.restoreMenuCode(mapping.get(oldId), byId.get(oldId).getString("menuCode"));
        }
        return mapping.get(rootId);
    }

    /** 루트와 모든 하위 메뉴 ID. 상위가 하위보다 먼저 나온다. */
    private static List<Long> collectSubtree(List<CamelHashMap> all, Long rootId) {
        List<Long> subtree = new ArrayList<>();
        subtree.add(rootId);
        for (int index = 0; index < subtree.size(); index++) {
            Long ancestor = subtree.get(index);
            all.stream().filter(row -> Objects.equals(row.getLong("parentMenuId"), ancestor))
                    .forEach(row -> subtree.add(row.getLong("menuId")));
        }
        return subtree;
    }

    private Map<Long, Long> planNewMenuIds(List<Long> subtree, Long rootId, Long parentId, Map<Long, CamelHashMap> byId) {
        Set<Long> used = new HashSet<>(menuMapper.selectAllMenuIds());
        Map<Long, Long> mapping = new LinkedHashMap<>();
        for (Long oldId : subtree) {
            long nextId = nextMenuId(newParentOf(oldId, rootId, parentId, byId, mapping), used);
            mapping.put(oldId, nextId);
            used.add(nextId);
        }
        return mapping;
    }

    /** 이동 대상 루트는 요청한 상위로, 하위 메뉴는 원래 상위의 새 ID 로 붙인다. */
    private static Long newParentOf(Long oldId, Long rootId, Long parentId, Map<Long, CamelHashMap> byId, Map<Long, Long> mapping) {
        return oldId.equals(rootId) ? parentId : mapping.get(byId.get(oldId).getLong("parentMenuId"));
    }

    /** 하위 메뉴·권한·프로그램·즐겨찾기·감사 참조를 새 ID 로 옮긴다. */
    private void moveReferences(Long oldId, Long newId) {
        menuMapper.moveMenuParents(oldId, newId);
        menuMapper.moveAuthorReferences(oldId, newId);
        menuMapper.moveProgramReferences(oldId, newId);
        menuMapper.moveFavoriteReferences(oldId, newId);
        menuMapper.moveAuditReferences(oldId, newId);
    }

    /**
     * 메소드명 : validateParent
     * 하는 일  : 상위 메뉴는 같은 시스템에 있어야 하고, 자기 자신이나 자기 하위 메뉴로 옮기면 안 된다(순환 트리 방지)
     * @param menu 저장할 메뉴 (등록은 menuId = null)
     * @throws BusinessException MNU_002
     */
    public void validateParent(Menu menu) {
        Long parentId = menu.getParentMenuId();
        if (parentId == null) {
            return;
        }
        Map<Long, CamelHashMap> byId = ListUtils.toMap(menuMapper.selectMenuList(menu.getSysId()), row -> row.getLong("menuId"));
        if (!byId.containsKey(parentId)) {
            throw new BusinessException(MenuErrorCode.INVALID_PARENT);
        }
        // 새 상위에서 최상위까지의 경로(공통 ListUtils.ancestorIds)에 자기 자신이 있으면 순환
        if (menu.getMenuId() != null
                && ListUtils.ancestorIds(byId, parentId, row -> row.getLong("parentMenuId")).contains(menu.getMenuId())) {
            throw new BusinessException(MenuErrorCode.INVALID_PARENT);
        }
    }

    /** 9자리 대분류 블록은 화면 링크가 아닌 폴더 메뉴로 유지한다. */
    public void validateRootType(Menu menu) {
        if (menu.getParentMenuId() == null && !MenuBaseRequest.TYPE_GROUP.equals(menu.getMenuTypeCode())) {
            throw new BusinessException(MenuErrorCode.ROOT_MUST_BE_GROUP);
        }
    }

    /** 시스템·PK 로 메뉴 조회, 없으면 COM_404 (다른 시스템 메뉴도 없음으로 처리). */
    public CamelHashMap findMenu(Long sysId, Long menuId) {
        return menuMapper.selectMenu(sysId, menuId)
                .orElseThrow(() -> new BusinessException(CommonErrorCode.NOT_FOUND));
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : 메뉴 트리(검색 시 상위 경로 유지)·상세·등록·수정(순환 방지·낙관적 잠금)·형제 순서 변경·삭제(연결 확인).
 * - 데이터 흐름 : 요청 → Controller(@Valid) → AdministratorChecker·ApplicationService.requireSystem → MenuMapper → DB → 응답 DTO.
 * - 재사용 공통 모듈 : AdministratorChecker, ApplicationService.requireSystem, ListUtils(buildTree·toMap·hasDuplicates),
 *                      CamelHashMap, SaveResponse, CommonErrorCode(NOT_FOUND·CONFLICT·INVALID_INPUT), BaseAuditModel(mark*)
 * - 개선 포인트 : 메뉴 수가 매우 많아지면 트리 조회를 캐시(시스템별)하고 변경 시 무효화한다.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 트리 순환 방지 : A 의 상위를 A 의 하위로 바꾸면 A→B→A 처럼 끝없이 도는 구조가 된다. 저장 전에 상위 경로를 거슬러 올라가 확인한다.
 * 2) 공통 트리 유틸 : 순환 검사·상위 경로 검색은 ListUtils(ancestorIds·filterWithAncestors)를 써서 부서 트리와 같은 규칙을 공유한다.
 * ============================================================================
 */
