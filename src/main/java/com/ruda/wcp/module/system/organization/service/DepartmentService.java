package com.ruda.wcp.module.system.organization.service;

import com.ruda.wcp.global.api.ExportFile;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.excel.ExcelUtils;
import com.ruda.wcp.module.system.organization.dto.request.DepartmentMemberSearch;
import com.ruda.wcp.module.system.organization.dto.request.DepartmentAdminSearchRequest;
import com.ruda.wcp.module.system.organization.dto.request.DepartmentOrderRequest;
import com.ruda.wcp.module.system.organization.dto.response.DepartmentMemberResponse;
import java.util.HashSet;
import java.util.Objects;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.api.AvailabilityResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.ListUtils;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.system.organization.DepartmentErrorCode;
import com.ruda.wcp.module.system.organization.dto.request.DepartmentBaseRequest;
import com.ruda.wcp.module.system.organization.dto.request.DepartmentUpdateRequest;
import com.ruda.wcp.module.system.organization.dto.response.DepartmentDeactivationResponse;
import com.ruda.wcp.module.system.organization.dto.response.DepartmentDetailResponse;
import com.ruda.wcp.module.system.organization.dto.response.DepartmentOptionResponse;
import com.ruda.wcp.module.system.organization.dto.response.DepartmentTreeResponse;
import com.ruda.wcp.module.system.organization.mapper.DepartmentMapper;
import com.ruda.wcp.module.system.organization.model.Department;
import com.ruda.wcp.global.security.AdministratorChecker;
import com.ruda.wcp.global.audit.HistoryRecorder;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.organization.service.DepartmentService
 * 프로그램 목적: 조직·부서 트리를 조회·등록·수정·상태 변경·삭제한다. 계층 경로·깊이는 서버가 계산해 저장한다.
 *  - 업무 설명: 부서(tb_dept, 자기 참조 트리) ─< 사용자(tb_user.dept_id). 미사용(use_yn = N)이 소프트 삭제이고,
 *               실제 삭제는 하위 부서·소속 사용자가 없을 때만 허용한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 트리·검색(상위 경로 유지)·선택 목록·상세  2) 코드 중복 확인
 *             3) 등록·수정(상위 검증·순환 방지·낙관적 잠금·경로 재계산)  4) 사용 상태 변경  5) 조건부 삭제
 * 코딩 순서 : ① 관리자 확인 → ② 평면 목록 조회 → ③ 검증(코드·상위·하위) → ④ 저장 → ⑤ 경로·깊이 재계산 → ⑥ 상세 응답
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.12  WCPS    최초작성 (사용자 관리 부서 선택 목록)
 * 2026.11.12  WCPS    조직·부서 관리 API 추가 (트리·등록·수정·상태·삭제)
 * ============================================================================
 */
@Service // 업무 로직 Bean 등록
@Slf4j
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본 읽기 전용 (변경 메서드만 쓰기 허용)
public class DepartmentService {

    private static final String NO_PARENT_LABEL = "(최상위)";

    private static final String PATH_DELIMITER = "/";

    private final DepartmentMapper departmentMapper;
    private final AdministratorChecker administratorChecker;
    private final HistoryRecorder historyRecorder; // 조직 개편 이력 (같은 트랜잭션에서 기록)

    /**
     * 메소드명 : getDepartmentOptions
     * 하는 일  : [1 단계] 사용 중인 부서 선택 목록 (ID·상위 부서·명칭)
     * @return 부서 선택 목록
     * @throws BusinessException COM_403 최고관리자가 아닐 때
     * <pre>
     *  [사용처] DepartmentController.getDepartmentOptions (GET /api/system/departments/options)
     * </pre>
     */
    // [변경 2026.11.12] 전용 SQL(selectActiveDepartmentOptions) → 공통 목록 SQL(selectDepartmentList) 재사용
    public List<DepartmentOptionResponse> getDepartmentOptions() {
        administratorChecker.requireAdministrator();
        return departmentMapper.selectDepartmentList(false).stream()
                .map(DepartmentOptionResponse::from)
                .toList();
    }

    /**
     * 메소드명 : getDepartmentTree
     * 하는 일  : [2 단계] 부서 트리. 키워드가 있으면 부서명·코드 일치 부서 + 상위 경로만 남긴다
     * @param keyword         검색어 (선택)
     * @param includeInactive 미사용 부서 포함 여부
     * @return 최상위 부서 목록 (children 포함 계층 JSON)
     * @throws BusinessException COM_403
     */
    public List<DepartmentTreeResponse> getDepartmentTree(String keyword, boolean includeInactive) {
        administratorChecker.requireAdministrator();
        List<CamelHashMap> rows = departmentMapper.selectDepartmentList(includeInactive);
        if (StringUtils.isNotBlank(keyword)) {
            String word = keyword.trim();
            // 공통 ListUtils.filterWithAncestors: 일치 부서 + 상위 경로 (메뉴 트리 검색과 같은 규칙)
            rows = ListUtils.filterWithAncestors(rows, row -> StringUtils.containsIgnoreCase(row.getString("deptNm"), word)
                            || StringUtils.containsIgnoreCase(row.getString("deptCode"), word),
                    row -> row.getLong("deptId"), row -> row.getLong("parentId"));
        }
        return ListUtils.buildTree(rows, row -> row.getLong("deptId"), row -> row.getLong("parentId"),
                        (row, children) -> row.put(DepartmentTreeResponse.CHILDREN_KEY, children))
                .stream()
                .map(DepartmentTreeResponse::from)
                .toList();
    }

    /** 검색 결과에 이르는 상위 경로를 유지한 관리자 조직 트리. */
    public List<DepartmentTreeResponse> getAdminTree(DepartmentAdminSearchRequest search) {
        administratorChecker.requireAdministrator();
        String useYn = search.isIncludeInactive() && YesNo.Y.equals(search.getUseYn())
                ? "ALL" : search.getUseYn();
        List<CamelHashMap> rows = departmentMapper.selectDepartmentList(!YesNo.Y.equals(useYn));
        String keyword = StringUtils.trimToEmpty(search.getKeyword());
        String mgrKeyword = StringUtils.trimToEmpty(search.getMgrKeyword());
        Set<Long> managerIds = mgrKeyword.isEmpty() ? Set.of()
                : new HashSet<>(departmentMapper.selectManagerDepartmentIds(mgrKeyword));
        rows = ListUtils.filterWithAncestors(rows, row ->
                        (keyword.isEmpty() || StringUtils.containsIgnoreCase(row.getString("deptNm"), keyword)
                                || StringUtils.containsIgnoreCase(row.getString("deptCode"), keyword))
                                && (mgrKeyword.isEmpty() || managerIds.contains(row.getLong("deptId")))
                                && ("ALL".equals(search.getSrcTypeCode())
                                        || search.getSrcTypeCode().equals(row.getString("sourceCode")))
                                && ("ALL".equals(useYn) || useYn.equals(row.getString("useYn"))),
                row -> row.getLong("deptId"), row -> row.getLong("parentId"));
        return ListUtils.buildTree(rows, row -> row.getLong("deptId"), row -> row.getLong("parentId"),
                        (row, children) -> row.put(DepartmentTreeResponse.CHILDREN_KEY, children))
                .stream().map(DepartmentTreeResponse::from).toList();
    }

    /**
     * 메소드명 : getDepartment
     * 하는 일  : [1 단계] 부서 상세
     * @throws BusinessException COM_404 없음, COM_403
     */
    public DepartmentDetailResponse getDepartment(Long deptId) {
        administratorChecker.requireAdministrator();
        return DepartmentDetailResponse.from(findDepartment(deptId));
    }

    /**
     * 메소드명 : checkDeptCode
     * 하는 일  : [1 단계] 부서 코드 사용 가능 여부 (화면 안내용, 저장 시 다시 검사)
     * @param deptCode      확인할 코드
     * @param excludeDeptId 수정 중인 부서 PK (자기 자신 제외, 선택)
     * @throws BusinessException COM_403
     */
    public AvailabilityResponse checkDeptCode(String deptCode, Long excludeDeptId) {
        administratorChecker.requireAdministrator();
        return new AvailabilityResponse(deptCode, departmentMapper.countDeptCode(deptCode, excludeDeptId) == 0);
    }

    /**
     * 메소드명 : createDepartment
     * 하는 일  : [3 단계] 부서 등록. 코드 중복 → 상위 부서(존재·사용) → 저장 → 경로·깊이 계산 저장
     * @return 등록된 부서 상세 (생성 PK 포함)
     * @throws BusinessException DEPT_001 코드 중복, DEPT_005 상위 부서 불가, COM_403
     * <pre>
     *  [사용처] DepartmentController.createDepartment (POST /api/system/departments)
     * </pre>
     */
    @Transactional // 쓰기 트랜잭션: 등록과 경로 계산을 함께 반영
    public DepartmentDetailResponse createDepartment(DepartmentBaseRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        departmentMapper.lockOrganization();
        Department department = request.toModel(null);
        validateCode(department);
        validateParent(department);

        department.markCreatedBy(loginId);
        // [주의] 동시 등록이 코드 검사를 함께 통과하면 UNIQUE 위반 → GlobalExceptionHandler 가 409(COM_409)
        departmentMapper.insertDepartment(department);
        saveHead(department.getDeptId(), request, loginId);
        log.info("[부서] 등록 완료: deptId={}", department.getDeptId());
        // 경로에 자기 PK 가 들어가므로 등록 후 계산한다
        refreshPaths(department.getDeptId());
        // [변경 2026.11.15] 조직 개편 이력: 신설
        historyRecorder.recordDept(department.getDeptId(), department.getDeptCode(), department.getDeptNm(),
                HistoryRecorder.ACTION_DEPT_CREATE, null, department.getDeptNm());
        return DepartmentDetailResponse.from(findDepartment(department.getDeptId()));
    }

    /**
     * 메소드명 : updateDepartment
     * 하는 일  : [3 단계] 부서 수정. 존재 → 코드 중복 → 상위(사용·순환) → 미사용 시 하위 확인 → 낙관적 잠금 수정 → 자신·하위 경로 재계산
     * @return 수정된 부서 상세 (새 version)
     * @throws BusinessException COM_404, DEPT_001, DEPT_002 사용 중인 하위 부서, DEPT_004 순환, DEPT_005, COM_409 버전 충돌, COM_403
     */
    @Transactional // 쓰기 트랜잭션: 부서 수정과 하위 부서 경로 갱신을 하나로 처리
    public DepartmentDetailResponse updateDepartment(Long deptId, DepartmentUpdateRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        departmentMapper.lockOrganization();
        CamelHashMap before = findDepartment(deptId); // 개편 이력의 변경 전 값

        Department department = request.toModel(deptId);
        validateHr(before, department);
        if (!Objects.equals(before.getString("deptCode"), department.getDeptCode()))
            throw new BusinessException(DepartmentErrorCode.DEPARTMENT_CODE_IMMUTABLE);
        validateCode(department);
        validateParent(department);
        validateDeactivation(deptId, department.getUseYn());
        department.markUpdatedBy(loginId);
        // [1] 낙관적 잠금: 조회 이후 다른 관리자가 수정했다면 updated_at 이 달라 0건 → 공통 409(COM_409)
        if (departmentMapper.updateDepartment(department, request.getVersion()) == 0) {
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        saveHead(deptId, request, loginId);
        // [2] 상위가 바뀌면 자신과 모든 하위 부서의 경로·깊이가 달라진다 → 같은 트랜잭션에서 재계산
        refreshPaths(deptId);
        recordReorganization(before, department);
        recordClosure(before, department.getUseYn());
        log.info("[부서] 수정 완료: deptId={}", deptId);
        return DepartmentDetailResponse.from(findDepartment(deptId));
    }

    /** 부서명이 바뀌면 명칭변경, 상위 부서가 바뀌면 이동 이력을 남긴다 (둘 다 바뀌면 두 건). */
    private void recordReorganization(CamelHashMap before, Department after) {
        String oldName = before.getString("deptNm");
        if (!Objects.equals(oldName, after.getDeptNm())) {
            historyRecorder.recordDept(after.getDeptId(), after.getDeptCode(), after.getDeptNm(),
                    HistoryRecorder.ACTION_DEPT_RENAME, oldName, after.getDeptNm());
        }
        if (!Objects.equals(before.getLong("parentId"), after.getParentId())) {
            String newParent = after.getParentId() == null ? NO_PARENT_LABEL : findDepartment(after.getParentId()).getString("deptNm");
            String oldParent = before.getLong("parentId") == null ? NO_PARENT_LABEL : before.getString("parentDeptNm");
            historyRecorder.recordDept(after.getDeptId(), after.getDeptCode(), after.getDeptNm(),
                    HistoryRecorder.ACTION_DEPT_MOVE, oldParent, newParent);
        }
    }

    /**
     * 메소드명 : changeStatus
     * 하는 일  : [2 단계] 사용 상태 변경. 미사용은 사용 중인 하위 부서가 없어야 하고, 사용은 상위 부서가 사용 중이어야 한다
     * @return 변경된 부서 상세
     * @throws BusinessException COM_404, DEPT_002, DEPT_005, COM_403
     */
    @Transactional // 쓰기 트랜잭션
    public DepartmentDetailResponse changeStatus(Long deptId, String useYn) {
        String loginId = administratorChecker.requireAdministrator();
        departmentMapper.lockOrganization();
        CamelHashMap existing = findDepartment(deptId);
        if ("HR".equals(existing.getString("sourceCode")) && !useYn.equals(existing.getString("useYn")))
            throw new BusinessException(DepartmentErrorCode.HR_DEPARTMENT_LOCKED);
        validateDeactivation(deptId, useYn);
        Long parentId = existing.getLong("parentId");
        if (YesNo.Y.equals(useYn) && parentId != null && departmentMapper.countActiveDepartment(parentId) == 0) {
            throw new BusinessException(DepartmentErrorCode.PARENT_DEPARTMENT_NOT_AVAILABLE);
        }
        departmentMapper.updateUseYn(deptId, useYn, loginId);
        log.info("[부서] 사용 여부 변경: deptId={}, useYn={}", deptId, useYn);
        recordClosure(existing, useYn);
        return DepartmentDetailResponse.from(findDepartment(deptId));
    }

    /** 상세 수정과 상태 변경에서 실제로 폐지된 경우에만 같은 트랜잭션에 이력을 남긴다. */
    private void recordClosure(CamelHashMap before, String useYn) {
        if (YesNo.N.equals(useYn) && YesNo.Y.equals(before.getString("useYn"))) {
            historyRecorder.recordDept(before.getLong("deptId"), before.getString("deptCode"), before.getString("deptNm"),
                    HistoryRecorder.ACTION_DEPT_CLOSE, before.getString("deptNm"), "폐지(미사용)");
        }
    }

    /**
     * 메소드명 : deleteDepartment
     * 하는 일  : [2 단계] 부서 실제 삭제. 하위 부서(미사용 포함)·소속 사용자가 있으면 거부 → 미사용(PATCH status) 안내
     * @throws BusinessException COM_404, DEPT_002 하위 부서, DEPT_003 소속 사용자, COM_403
     */
    @Transactional // 쓰기 트랜잭션
    public void deleteDepartment(Long deptId) {
        administratorChecker.requireAdministrator();
        departmentMapper.lockOrganization();
        CamelHashMap existing = findDepartment(deptId);
        if ("HR".equals(existing.getString("sourceCode"))) throw new BusinessException(DepartmentErrorCode.HR_DEPARTMENT_LOCKED);
        if (departmentMapper.countChildDepartments(deptId, false) > 0) {
            throw new BusinessException(DepartmentErrorCode.DEPARTMENT_HAS_CHILDREN);
        }
        // 소속 사용자가 있는 부서를 지우면 사용자 부서가 조용히 비워지므로(FK SET NULL) 먼저 이동하게 한다
        if (departmentMapper.countDepartmentUsers(deptId) > 0 || departmentMapper.activeAssignments(deptId, DateTimeUtils.today()) > 0) {
            throw new BusinessException(DepartmentErrorCode.DEPARTMENT_HAS_USERS);
        }
        departmentMapper.deleteDepartment(deptId);
        log.info("[부서] 삭제 완료: deptId={}", deptId);
        historyRecorder.recordDept(null, existing.getString("deptCode"), existing.getString("deptNm"),
                HistoryRecorder.ACTION_DEPT_CLOSE, existing.getString("deptNm"), "삭제"); // 삭제 후에는 PK 가 사라지므로 부서 ID 는 비운다
    }

    /** 부서 코드는 전체에서 중복될 수 없다 (수정은 자기 자신 제외). */
    private void validateCode(Department department) {
        if (departmentMapper.countDeptCode(department.getDeptCode(), department.getDeptId()) > 0) {
            throw new BusinessException(DepartmentErrorCode.DEPARTMENT_CODE_DUPLICATED);
        }
    }

    /**
     * 메소드명 : validateParent
     * 하는 일  : 상위 부서는 존재해야 하고(사용 중 부서는 사용 중인 상위만), 자기 자신·하위 부서는 상위가 될 수 없다
     * @throws BusinessException DEPT_005 상위 없음·미사용, DEPT_004 순환
     */
    private void validateParent(Department department) {
        Long parentId = department.getParentId();
        if (parentId == null) {
            return;
        }
        Map<Long, CamelHashMap> byId = ListUtils.toMap(departmentMapper.selectDepartmentList(true), row -> row.getLong("deptId"));
        CamelHashMap parent = byId.get(parentId);
        if (parent == null || (YesNo.Y.equals(department.getUseYn()) && !YesNo.Y.equals(parent.getString("useYn")))) {
            throw new BusinessException(DepartmentErrorCode.PARENT_DEPARTMENT_NOT_AVAILABLE);
        }
        // 새 상위에서 최상위까지의 경로(공통 ListUtils.ancestorIds)에 자기 자신이 있으면 순환
        if (department.getDeptId() != null
                && ListUtils.ancestorIds(byId, parentId, row -> row.getLong("parentId")).contains(department.getDeptId())) {
            throw new BusinessException(DepartmentErrorCode.DEPARTMENT_CYCLE_DETECTED);
        }
    }

    /** [2 단계] 저장에 쓰는 차단 조건으로 사전점검한다. 저장 요청은 최신 상태를 다시 조회한다. */
    public DepartmentDeactivationResponse checkDeactivation(Long deptId) {
        administratorChecker.requireAdministrator();
        CamelHashMap department = findDepartment(deptId);
        int children = departmentMapper.countChildDepartments(deptId, true);
        int members = departmentMapper.countDepartmentUsers(deptId);
        int assignments = departmentMapper.activeAssignments(deptId, DateTimeUtils.today());
        boolean allowed = !"HR".equals(department.getString("sourceCode"))
                && children == 0 && members == 0 && assignments == 0;
        return new DepartmentDeactivationResponse(children, members, assignments, allowed ? YesNo.Y : YesNo.N);
    }

    /** 미사용으로 바꾸려면 사용 중인 하위 부서가 없어야 한다 (트리에서 하위가 고아로 보이는 것 방지). */
    private void validateDeactivation(Long deptId, String useYn) {
        if (YesNo.N.equals(useYn) && departmentMapper.countChildDepartments(deptId, true) > 0) {
            throw new BusinessException(DepartmentErrorCode.DEPARTMENT_HAS_CHILDREN);
        }
        if (YesNo.N.equals(useYn) && (departmentMapper.countDepartmentUsers(deptId) > 0
                || departmentMapper.activeAssignments(deptId, DateTimeUtils.today()) > 0))
            throw new BusinessException(DepartmentErrorCode.DEPARTMENT_HAS_USERS);
    }

    /** 원천의 식별·계층·명칭·유효성은 HR에서만 변경하고 포털 노출·정렬·결재 기본설정은 별도 관리한다. */
    private void validateHr(CamelHashMap before, Department after) {
        if (!"HR".equals(before.getString("sourceCode"))) return;
        if (!Objects.equals(before.getString("deptCode"), after.getDeptCode())
                || !Objects.equals(before.getString("deptNm"), after.getDeptNm())
                || !Objects.equals(before.getString("deptNmEn"), after.getDeptNmEn())
                || !Objects.equals(before.getLong("parentId"), after.getParentId())
                || !Objects.equals(before.getString("deptTypeCode"), after.getDeptTypeCode())
                || !Objects.equals(before.getString("useYn"), after.getUseYn())
                || !Objects.equals(before.getLocalDate("validFrom"), after.getValidFrom())
                || !Objects.equals(before.getLocalDate("validTo"), after.getValidTo()))
            throw new BusinessException(DepartmentErrorCode.HR_DEPARTMENT_LOCKED);
    }

    private void saveHead(Long deptId, DepartmentBaseRequest request, String actor) {
        var today = DateTimeUtils.today();
        if (request.isManagerChanged()) {
            if (request.getManagerUserId() != null && departmentMapper.eligibleHead(deptId, request.getManagerUserId(), today) == 0)
                throw new BusinessException(DepartmentErrorCode.INVALID_HEAD);
            if (departmentMapper.futureHeads(deptId, today) > 0) throw new BusinessException(DepartmentErrorCode.HEAD_SCHEDULE_EXISTS);
            departmentMapper.closeHeads(deptId, actor);
            if (request.getManagerUserId() != null) departmentMapper.assignHead(deptId, request.getManagerUserId(), today, actor);
        }
        if (YesNo.Y.equals(request.getApprovalAutoYn())) {
            Long head = findDepartment(deptId).getLong("managerUserId");
            if (head == null || departmentMapper.eligibleHead(deptId, head, today) == 0) throw new BusinessException(DepartmentErrorCode.INVALID_HEAD);
        }
    }

    public PageResponse<DepartmentMemberResponse> members(
            long deptId, DepartmentMemberSearch search) {
        administratorChecker.requireAdministrator(); findDepartment(deptId);
        var today = DateTimeUtils.today();
        return PageResponse.of(departmentMapper.members(deptId, search, today).stream()
                .map(DepartmentMemberResponse::from).toList(), departmentMapper.memberCount(deptId, search, today), search);
    }

    @Transactional
    public void saveOrder(DepartmentOrderRequest request) {
        String actor = administratorChecker.requireAdministrator(); departmentMapper.lockOrganization();
        var ids = new HashSet<Long>();
        Long parentId = null;
        boolean first = true;
        // 형제 관계와 전체 버전을 먼저 검증해 잘못된 묶음 요청은 첫 행조차 변경하지 않는다.
        for (var item : request.items()) {
            if (!ids.add(item.deptId())) throw new BusinessException(CommonErrorCode.INVALID_INPUT);
            CamelHashMap department = findDepartment(item.deptId());
            if (first) {
                parentId = department.getLong("parentId");
                first = false;
            } else if (!Objects.equals(parentId, department.getLong("parentId"))) {
                throw new BusinessException(CommonErrorCode.INVALID_INPUT);
            }
            if (!Objects.equals(department.getLocalDateTime("updatedAt"), item.version()))
                throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        for (var item : request.items()) {
            if (departmentMapper.updateOrder(item.deptId(), item.sortOrdr(), item.version(), actor) != 1)
                throw new BusinessException(CommonErrorCode.CONFLICT);
        }
    }

    public ExportFile export() {
        administratorChecker.requireAdministrator();
        return ExcelUtils.toExportFile("organization.xlsx", "조직도", List.of(
                new ExcelUtils.ExcelColumn<CamelHashMap>("부서코드", r -> r.getString("deptCode")),
                new ExcelUtils.ExcelColumn<CamelHashMap>("부서명", r -> r.getString("deptNm")),
                new ExcelUtils.ExcelColumn<CamelHashMap>("계층경로", r -> r.getString("deptPath")),
                new ExcelUtils.ExcelColumn<CamelHashMap>("원천", r -> r.getString("sourceCode")),
                new ExcelUtils.ExcelColumn<CamelHashMap>("사용여부", r -> r.getString("useYn")),
                new ExcelUtils.ExcelColumn<CamelHashMap>("포털노출", r -> r.getString("portalVisibleYn")),
                new ExcelUtils.ExcelColumn<CamelHashMap>("정렬순서", r -> r.getInt("sortOrdr", 0))),
                departmentMapper.selectDepartmentList(true));
    }

    /**
     * 메소드명 : refreshPaths
     * 하는 일  : 기준 부서와 그 하위 부서 전체의 계층 경로(/1/2/5/)·깊이를 상위 관계로 다시 계산해 저장 (클라이언트 값 사용 안 함)
     * @param rootDeptId 등록·수정한 부서 PK
     */
    private void refreshPaths(Long rootDeptId) {
        // [주의] 앞의 INSERT·UPDATE 가 MyBatis 1차 캐시를 비우므로 여기서는 변경 후 목록을 읽는다
        Map<Long, CamelHashMap> byId = ListUtils.toMap(departmentMapper.selectDepartmentList(true), row -> row.getLong("deptId"));
        for (Long deptId : byId.keySet()) {
            // 자기부터 최상위까지 → 뒤집으면 최상위부터 자기까지 = 경로
            List<Long> ancestors = new ArrayList<>(ListUtils.ancestorIds(byId, deptId, row -> row.getLong("parentId")));
            if (!ancestors.contains(rootDeptId)) {
                continue; // 기준 부서의 하위가 아니면 경로가 바뀌지 않는다
            }
            Collections.reverse(ancestors);
            String path = ancestors.stream().map(String::valueOf)
                    .collect(Collectors.joining(PATH_DELIMITER, PATH_DELIMITER, PATH_DELIMITER));
            departmentMapper.updateDepartmentPath(deptId, path, ancestors.size());
        }
    }

    /** PK 로 부서 상세 조회, 없으면 COM_404. */
    private CamelHashMap findDepartment(Long deptId) {
        return departmentMapper.selectDepartment(deptId)
                .orElseThrow(() -> new BusinessException(CommonErrorCode.NOT_FOUND));
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : 부서 트리·검색·선택 목록·상세·소속 사용자·코드 확인·등록·수정·상태 변경·삭제.
 * - 의존 방향 : organization → global·shared 만 (소속 사용자는 user 모듈 API 재사용, organization → user 참조 금지)
 * - 데이터 흐름 : 요청 → Controller(@Valid) → AdministratorChecker → 검증 → DepartmentMapper → refreshPaths → 상세 응답.
 * - 재사용 공통 모듈 : AdministratorChecker, ListUtils(buildTree·filterWithAncestors·ancestorIds·toMap), CamelHashMap(getMapList),
 *                      AvailabilityResponse, CommonErrorCode(NOT_FOUND·CONFLICT), YesNo
 * - 개선 포인트 : 부서 수가 수천 건을 넘으면 refreshPaths 를 LIKE 경로 일괄 UPDATE 로 바꾸고 트리 조회를 캐시한다.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 계층 경로(Materialized Path) : /1/2/5/ 처럼 최상위부터의 PK 를 저장해 두면 "2번 아래 전체"를 LIKE '/1/2/%' 한 번으로 찾을 수 있다.
 * 2) 하나의 트랜잭션 : 부서 수정과 하위 경로 갱신 중 하나라도 실패하면 모두 되돌린다. 경로가 반만 바뀐 상태가 남지 않는다.
 * ============================================================================
 */
