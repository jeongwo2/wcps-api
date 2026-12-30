package com.ruda.wcp.module.access.role.service;

import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.api.AvailabilityResponse;
import com.ruda.wcp.global.util.JsonUtils;
import com.ruda.wcp.global.util.ListUtils;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.access.role.RoleErrorCode;
import com.ruda.wcp.module.access.role.dto.request.MenuPermissionSaveRequest;
import com.ruda.wcp.module.access.role.dto.request.RoleSaveRequest;
import com.ruda.wcp.module.access.role.dto.request.RoleSearchRequest;
import com.ruda.wcp.module.access.role.dto.response.MenuPermissionResponse;
import com.ruda.wcp.module.access.role.dto.response.RoleOptionResponse;
import com.ruda.wcp.module.access.role.dto.response.RoleDetailResponse;
import com.ruda.wcp.module.access.role.dto.response.RoleResponse;
import com.ruda.wcp.module.access.role.mapper.RoleMapper;
import com.ruda.wcp.module.access.role.model.AuthorGroup;
import com.ruda.wcp.global.security.AdministratorChecker;
import com.ruda.wcp.global.code.PlatformCodes;
import com.ruda.wcp.global.audit.HistoryRecorder;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.role.service.RoleService
 * 프로그램 목적: 권한그룹(역할)을 관리하고, 권한그룹별로 메뉴 사용 권한(조회·등록·삭제·엑셀)과 데이터 범위를 저장한다.
 *               누가 어떤 메뉴를 쓸 수 있는지 정하는 보안 핵심 업무이므로 최고관리자만 수행할 수 있다.
 *  - 업무 설명: 권한그룹(tb_author_grp) ─< 메뉴 권한(tb_author_menu) >─ 메뉴(tb_menu), 사용자 할당(tb_user_author)
 *               최고관리자 그룹(SYS_ADMIN)은 코드 변경·미사용·삭제를 막아 관리자가 모두 잠기는 사고를 방지한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 권한그룹 조회·등록·수정·일괄 삭제  2) 메뉴 권한·데이터 범위 일괄 저장  3) 최고관리자 보호·권한 확인  4) 권한그룹 선택 목록
 * 코딩 순서 : ① Mapper·XML → ② ErrorCode(AUT_xxx) → ③ 관리자 확인·보호 규칙 → ④ CRUD → ⑤ 메뉴 권한 저장(검증 → 삭제 → upsert)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    공통 모듈 재사용: ListUtils.hasDuplicates, YesNo.Y, RoleSaveRequest.toModel / 주석 규칙 적용
 * 2026.11.12  WCPS    관리자 확인을 공통 AdministratorChecker 로 이동, 권한그룹 선택 목록(getRoleOptions) 추가
 * 2026.11.12  WCPS    DDL 전체 구축 스크립트 반영 (최고관리자 코드 SYS_ADMIN)
 * ============================================================================
 */
@Service // 업무 로직 Bean 등록
@Slf4j
@RequiredArgsConstructor // final 필드 생성자 자동 생성 → 생성자 주입(DI)
@Transactional(readOnly = true) // 기본 읽기 전용 트랜잭션 (변경 메서드만 @Transactional 로 쓰기 허용)
public class RoleService {

    /** 최고관리자 권한그룹 코드 (보호 대상) */
    // [변경 2026.11.12] "SYSTEM_ADMIN" 문자열 → PlatformCodes.ADMIN_AUTHOR_GRP_CODE(SYS_ADMIN) 공통 상수 (XML 과 같은 값 사용)
    private static final String ADMIN_GROUP_CODE = PlatformCodes.ADMIN_AUTHOR_GRP_CODE;
    /** 신규 권한그룹의 기본 데이터 범위 (ALL=전체, DEPT=부서, SELF=본인) */
    private static final String DEFAULT_DATA_SCOPE = "SELF";

    // [변경 2026.11.22] 역할 속성 기본값 (등록 시 요청에서 비운 항목에 채운다)
    private static final String DEFAULT_ROLE_TYPE = "BIZ";
    private static final int DEFAULT_PRIO_ORD = 100;

    private final RoleMapper roleMapper;
    private final AdministratorChecker administratorChecker;
    private final HistoryRecorder historyRecorder; // 역할 변경 이력(tb_master_change_his, target_code=ROLE)

    /**
     * 메소드명 : getRoles
     * 하는 일  : [1 단계] 권한그룹 목록 조회 (최고관리자 그룹이 맨 앞)
     * @param condition 검색어(코드·명 부분 일치)
     * @return 권한그룹 목록
     * @throws BusinessException COM_403 최고관리자가 아닐 때
     */
    public List<RoleResponse> getRoles(RoleSearchRequest condition) {
        administratorChecker.requireAdministrator();
        return roleMapper.selectRoleList(condition).stream()
                .map(RoleResponse::from)
                .toList();
    }

    /**
     * 메소드명 : getRoleOptions
     * 하는 일  : [1 단계] 사용자에게 지정할 수 있는 사용 중인 권한그룹 선택 목록 조회
     * @return 권한그룹 선택 목록 (ID·코드·명)
     * @throws BusinessException COM_403 최고관리자가 아닐 때
     * <pre>
     *  [사용처] RoleController.getRoleOptions (GET /api/access/roles/options) - 사용자 관리 등록·수정 화면
     * </pre>
     */
    public List<RoleOptionResponse> getRoleOptions() {
        administratorChecker.requireAdministrator();
        return roleMapper.selectActiveRoleOptions().stream()
                .map(RoleOptionResponse::from)
                .toList();
    }

    /** 등록 화면의 코드 중복확인은 저장 시 수행하는 최종 중복 검사를 대체하지 않는다. */
    public AvailabilityResponse isRoleCodeAvailable(String code) {
        administratorChecker.requireAdministrator();
        return new AvailabilityResponse(code, roleMapper.countRoleCode(code, null) == 0);
    }

    /**
     * 메소드명 : getRole
     * 하는 일  : [2 단계] 권한그룹 상세 + 전체 메뉴별 권한 (권한이 없는 메뉴는 기본값으로 표시)
     * @param authorGrpId 권한그룹 PK
     * @return 권한그룹 + 메뉴 권한 목록
     * @throws BusinessException AUT_001 없음, COM_403 권한 없음
     */
    public RoleDetailResponse getRole(Long authorGrpId) {
        administratorChecker.requireAdministrator();
        AuthorGroup role = findRole(authorGrpId);
        List<MenuPermissionResponse> menus = roleMapper.selectMenuPermissions(authorGrpId).stream()
                .map(MenuPermissionResponse::from)
                .toList();
        return new RoleDetailResponse(RoleResponse.from(role), menus);
    }

    /**
     * 메소드명 : createRole
     * 하는 일  : [2 단계] 권한그룹 등록 (코드 중복 금지, 데이터 범위 기본 ALL)
     * @param request 등록 요청 DTO
     * @return 등록된 권한그룹
     * @throws BusinessException AUT_002 코드 중복, COM_403 권한 없음
     */
    @Transactional // 쓰기 트랜잭션
    public RoleResponse createRole(RoleSaveRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        ensureCodeAvailable(request.getAuthorGrpCode(), null);

        AuthorGroup role = request.toModel(null);
        role.setDataScopeCode(DEFAULT_DATA_SCOPE);
        applyRoleDefaults(role);
        role.markCreatedBy(loginId);
        // [주의] 동시 등록으로 중복 검사를 함께 통과하면 UNIQUE 제약 위반 → GlobalExceptionHandler 가 409(COM_409) 응답
        roleMapper.insertRole(role);
        log.info("[권한그룹] 등록 완료: authorGrpId={}", role.getAuthorGrpId());
        RoleResponse created = RoleResponse.from(findRole(role.getAuthorGrpId()));
        recordRoleChange(HistoryRecorder.MASTER_CREATE, created.authorGrpCode(), created.authorGrpId(), null, created);
        return created;
    }

    /**
     * 메소드명 : updateRole
     * 하는 일  : [3 단계] 권한그룹 수정. 최고관리자 그룹은 코드 변경·미사용 전환을 막는다.
     * @param authorGrpId 권한그룹 PK
     * @param request     수정 요청 DTO
     * @return 수정된 권한그룹
     * @throws BusinessException AUT_001 없음, AUT_002 코드 중복, AUT_005 최고관리자 보호, COM_403 권한 없음
     */
    @Transactional // 쓰기 트랜잭션
    public RoleResponse updateRole(Long authorGrpId, RoleSaveRequest request) {
        String loginId = administratorChecker.requireAdministrator();

        // [1] 최고관리자 보호: 코드를 바꾸거나 미사용으로 돌리면 관리자 권한 확인(SYS_ADMIN 코드 기준)이 깨져 아무도 관리할 수 없게 된다
        AuthorGroup existing = findRole(authorGrpId);
        // [변경 2026.11.22] 최고관리자뿐 아니라 시스템 기본 역할(sys_dflt_yn=Y)도 코드·구분 변경과 미사용 전환을 막는다
        if (isProtected(existing)
                && (!existing.getAuthorGrpCode().equals(request.getAuthorGrpCode())
                        || !YesNo.Y.equals(request.getUseYn())
                        || (request.getRoleTypeCode() != null && !request.getRoleTypeCode().equals(existing.getRoleTypeCode())))) {
            throw new BusinessException(RoleErrorCode.ROLE_PROTECTED);
        }
        if (!existing.getAuthorGrpCode().equals(request.getAuthorGrpCode())) {
            throw new BusinessException(RoleErrorCode.ROLE_CODE_IMMUTABLE);
        }
        RoleResponse before = RoleResponse.from(existing); // 변경 이력의 변경 전 값

        // [2] 코드 중복 검사 (자기 자신은 제외)
        ensureCodeAvailable(request.getAuthorGrpCode(), authorGrpId);

        // [3] 저장 후 재조회
        AuthorGroup role = request.toModel(authorGrpId);
        role.markUpdatedBy(loginId);
        roleMapper.updateRole(role);
        log.info("[권한그룹] 수정 완료: authorGrpId={}", authorGrpId);
        RoleResponse after = RoleResponse.from(findRole(authorGrpId));
        recordRoleChange(HistoryRecorder.MASTER_UPDATE, after.authorGrpCode(), authorGrpId, before, after);
        return after;
    }

    /**
     * 메소드명 : deleteRoles
     * 하는 일  : [3 단계] 권한그룹 일괄 삭제. 하나라도 삭제할 수 없으면 전체를 삭제하지 않는다.
     * @param authorGrpIds 삭제할 권한그룹 PK 목록
     * @throws BusinessException COM_400 중복 ID, AUT_001 없음, AUT_005 최고관리자, AUT_003 사용자 할당됨, COM_403 권한 없음
     */
    @Transactional // 쓰기 트랜잭션: 중간에 실패하면 앞서 지운 것도 모두 롤백
    public void deleteRoles(List<Long> authorGrpIds) {
        administratorChecker.requireAdministrator();

        // [1] 같은 ID 중복 요청 거부 (공통 ListUtils 재사용)
        if (ListUtils.hasDuplicates(authorGrpIds)) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }

        // [2] 전부 삭제 가능한지 먼저 검사: 검사와 삭제를 나눠 "일부만 삭제" 상태가 생기지 않게 한다
        for (Long authorGrpId : authorGrpIds) {
            AuthorGroup role = findRole(authorGrpId);
            if (isProtected(role)) {
                throw new BusinessException(RoleErrorCode.ROLE_PROTECTED);
            }
            if (roleMapper.countRoleUsers(authorGrpId) > 0 || roleMapper.countRoleGroupLinks(authorGrpId) > 0
                    || roleMapper.countRoleProgramLinks(authorGrpId) > 0) {
                throw new BusinessException(RoleErrorCode.ROLE_IN_USE);
            }
        }

        // [3] 자식(메뉴 권한) → 부모(권한그룹) 순서로 삭제: 반대로 하면 FK 제약 위반
        // TODO:[개선안] 목록이 커지면 건별 DELETE 대신 IN 절 일괄 삭제(ListUtils.partition 으로 분할)로 SQL 횟수를 줄인다
        for (Long authorGrpId : authorGrpIds) {
            RoleResponse deleted = RoleResponse.from(findRole(authorGrpId)); // 삭제 전 값을 이력에 남긴다
            roleMapper.deleteMenuPermissions(authorGrpId);
            roleMapper.deleteRole(authorGrpId);
            recordRoleChange(HistoryRecorder.MASTER_DELETE, deleted.authorGrpCode(), authorGrpId, deleted, null);
        }
        log.info("[권한그룹] 삭제 완료: {}건", authorGrpIds.size());
    }

    /**
     * 메소드명 : saveMenuPermissions
     * 하는 일  : [3 단계] 권한그룹의 데이터 범위와 메뉴 권한 목록을 화면 상태 그대로 일괄 저장한다.
     * @param authorGrpId 권한그룹 PK
     * @param request     데이터 범위 + 메뉴별 권한 목록 (빈 목록이면 모든 메뉴 권한 삭제)
     * @throws BusinessException COM_400 중복 메뉴, AUT_004 사용할 수 없는 메뉴, AUT_001 없음, COM_403 권한 없음
     * <pre>
     *  [사용처] RoleController.saveMenuPermissions (PUT /api/access/roles/{authorGrpId}/menu-permissions)
     * </pre>
     */
    @Transactional // 쓰기 트랜잭션: 범위 변경·삭제·upsert 가 모두 성공해야 반영
    public void saveMenuPermissions(Long authorGrpId, MenuPermissionSaveRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        RoleResponse beforeScope = RoleResponse.from(findRole(authorGrpId)); // 데이터 범위 변경 이력의 변경 전 값

        List<MenuPermissionSaveRequest.MenuPermissionItem> permissions = request.getMenuPermissions();
        List<Long> menuIds = permissions.stream()
                .map(MenuPermissionSaveRequest.MenuPermissionItem::getMenuId)
                .toList();
        requireValidMenus(menuIds);                                                  // [1] 요청 검증
        changeDataScope(authorGrpId, beforeScope, request.getDataScopeCode(), loginId); // [2] 데이터 범위 변경
        replaceMenuPermissions(authorGrpId, menuIds, permissions, loginId);            // [3] 메뉴 권한 반영
        log.info("[권한그룹] 메뉴 권한 저장: authorGrpId={}, 메뉴={}건, 데이터범위={}", authorGrpId, menuIds.size(),
                request.getDataScopeCode());
    }

    /** 같은 메뉴 중복 금지, 사용 중인 메뉴만 허용(삭제·미사용 메뉴에 권한 부여 방지). */
    private void requireValidMenus(List<Long> menuIds) {
        if (ListUtils.hasDuplicates(menuIds)) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        if (!menuIds.isEmpty() && roleMapper.countActiveMenus(menuIds) != menuIds.size()) {
            throw new BusinessException(RoleErrorCode.MENU_NOT_FOUND);
        }
    }

    /** 데이터 범위를 저장하고, 값이 바뀐 경우에만 이력을 남긴다. */
    private void changeDataScope(Long authorGrpId, RoleResponse beforeScope, String dataScopeCode, String loginId) {
        roleMapper.updateDataScope(authorGrpId, dataScopeCode, loginId);
        if (!Objects.equals(beforeScope.dataScopeCode(), dataScopeCode)) {
            RoleResponse afterScope = RoleResponse.from(findRole(authorGrpId));
            recordRoleChange(HistoryRecorder.MASTER_UPDATE, afterScope.authorGrpCode(), authorGrpId, beforeScope, afterScope);
        }
    }

    /**
     * 요청에 없는 메뉴 권한은 삭제하고, 요청 메뉴는 등록 또는 수정(upsert)한다.
     * 전체 삭제 후 재등록하지 않는 이유: 기존 행의 created_at·created_by(최초 부여 이력)를 보존하기 위해서다.
     * [주의] NOT IN·다건 INSERT 는 목록이 매우 길면 SQL 크기 제한에 걸릴 수 있다 → 요청 최대 1000건(@Size)으로 제한 중
     */
    private void replaceMenuPermissions(Long authorGrpId, List<Long> menuIds,
            List<MenuPermissionSaveRequest.MenuPermissionItem> permissions, String loginId) {
        if (menuIds.isEmpty()) {
            roleMapper.deleteMenuPermissions(authorGrpId);
            return;
        }
        roleMapper.deleteMenuPermissionsNotIn(authorGrpId, menuIds);
        roleMapper.upsertMenuPermissions(authorGrpId, permissions, loginId);
    }

    /** 권한그룹 코드 중복이면 AUT_002. excludeAuthorGrpId 는 수정 시 자기 자신 제외용. */
    /**
     * 메소드명 : applyRoleDefaults
     * 하는 일  : 등록 요청에서 비운 역할 속성(구분·우선순위·기본 권한 7종)에 기본값을 채운다. 시스템 기본 역할 여부는 항상 N(서버만 Y 로 지정).
     * @param role 등록할 권한그룹 모델
     */
    private static void applyRoleDefaults(AuthorGroup role) {
        if (role.getRoleTypeCode() == null) role.setRoleTypeCode(DEFAULT_ROLE_TYPE);
        if (role.getPrioOrd() == null) role.setPrioOrd(DEFAULT_PRIO_ORD);
        if (role.getActReadYn() == null) role.setActReadYn(YesNo.Y); // 조회만 기본 허용, 나머지는 명시적으로 부여
        if (role.getActCreateYn() == null) role.setActCreateYn(YesNo.N);
        if (role.getActUpdateYn() == null) role.setActUpdateYn(YesNo.N);
        if (role.getActDeleteYn() == null) role.setActDeleteYn(YesNo.N);
        if (role.getActApprYn() == null) role.setActApprYn(YesNo.N);
        if (role.getActExcelYn() == null) role.setActExcelYn(YesNo.N);
        if (role.getActUnmaskYn() == null) role.setActUnmaskYn(YesNo.N);
        role.setSysDfltYn(YesNo.N);
    }

    /** 보호 대상 역할인지 판단: 최고관리자 코드이거나 시스템 기본 역할(sys_dflt_yn=Y). 삭제·코드 변경·미사용 전환을 막는다. */
    private static boolean isProtected(AuthorGroup role) {
        return ADMIN_GROUP_CODE.equals(role.getAuthorGrpCode()) || YesNo.Y.equals(role.getSysDfltYn());
    }

    /**
     * 메소드명 : recordRoleChange
     * 하는 일  : 역할 정책 변경 이력(변경 전·후 JSON)을 같은 트랜잭션에서 tb_master_change_his 에 남긴다. 값이 같으면 남기지 않는다.
     * @param action 행위 코드(CREATE/UPDATE/DELETE)
     * @param code   역할 코드(대상 키)
     * @param id     역할 PK
     * @param before 변경 전 값(등록이면 null)
     * @param after  변경 후 값(삭제면 null)
     */
    private void recordRoleChange(String action, String code, Long id, RoleResponse before, RoleResponse after) {
        if (Objects.equals(before, after)) {
            return;
        }
        historyRecorder.recordMasterChange(HistoryRecorder.TARGET_ROLE, code, id, action,
                before == null ? null : JsonUtils.toJson(before), after == null ? null : JsonUtils.toJson(after));
    }

    private void ensureCodeAvailable(String authorGrpCode, Long excludeAuthorGrpId) {
        if (roleMapper.countRoleCode(authorGrpCode, excludeAuthorGrpId) > 0) {
            throw new BusinessException(RoleErrorCode.ROLE_DUPLICATED);
        }
    }

    /** PK 로 권한그룹 조회, 없으면 AUT_001 (Optional.orElseThrow: 값이 없을 때 예외). */
    private AuthorGroup findRole(Long authorGrpId) {
        return roleMapper.selectRole(authorGrpId)
                .orElseThrow(() -> new BusinessException(RoleErrorCode.ROLE_NOT_FOUND));
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : 권한그룹 CRUD, 메뉴 권한·데이터 범위 일괄 저장, 최고관리자 보호.
 * - 데이터 흐름 : 요청 → Controller(@Valid) → AdministratorChecker(권한 확인) → 업무 규칙 검사 → RoleMapper → DB → 응답 DTO.
 * - 재사용 공통 모듈 : BusinessException·CommonErrorCode, AdministratorChecker, BaseAuditModel(mark*), ListUtils.hasDuplicates, YesNo.Y
 * - 개선 포인트 : 데이터 범위 값(ALL/DEPT/SELF)·SYS_ADMIN 은 공통코드 또는 enum 으로 관리 검토(XML 에도 'SYS_ADMIN' 상수 사용 중).
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 트랜잭션과 "검사 먼저, 변경 나중" : 모든 검사를 끝낸 뒤 변경하면 실패 시 되돌릴 일이 적다. 그래도 실패하면 @Transactional 이 전부 롤백한다.
 * 2) Upsert(ON DUPLICATE KEY UPDATE) : 있으면 수정, 없으면 등록을 SQL 한 번으로 처리한다. 조회 후 분기하는 코드보다 짧고 동시성에 강하다.
 * ============================================================================
 */
