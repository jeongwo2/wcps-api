package com.ruda.wcp.module.system.organization.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.util.ListUtils;
import com.ruda.wcp.module.auth.mapper.AuthMapper;
import com.ruda.wcp.module.system.organization.dto.request.DirectorySearchRequest;
import com.ruda.wcp.module.system.organization.dto.response.DirectoryDepartmentResponse;
import com.ruda.wcp.module.system.organization.dto.response.DirectoryEmployeeResponse;
import com.ruda.wcp.module.system.organization.mapper.DepartmentMapper;
import com.ruda.wcp.module.system.position.dto.request.PositionApplyStatus;
import com.ruda.wcp.module.system.position.dto.request.PositionSearchRequest;
import com.ruda.wcp.module.system.position.mapper.PositionMapper;
import com.ruda.wcp.global.security.CurrentUserProvider;
import com.ruda.wcp.global.audit.AccessAction;
import com.ruda.wcp.global.audit.LogRecorder;

import lombok.RequiredArgsConstructor;
import com.ruda.wcp.global.validation.YesNo;

/**
 * 파일명: DirectoryService
 * 프로그램 목적: 로그인 사용자에게 권한이 부여된 조직도와 업무 연락처 검색을 제공한다.
 * 주요 기능: 메뉴 권한 확인, 공개 조직 트리 구성, 디렉터리 검색과 유효 직급·직책 필터 제공
 * 코딩 순서: ① 로그인 사용자·메뉴 권한 확인 → ② 검색·변환 → ③ 접근 이력 기록
 * 변경이력: 2026.12.28 포털 디렉터리 직급·직책 후보 조회 추가
 * 2026.11.21 WCPS 신규 작성
 */
@Service // 업무 로직 Bean
@RequiredArgsConstructor
@Transactional(readOnly = true) // 기본 조회 전용
public class DirectoryService {

    private static final Set<String> DIRECTORY_MENU_CODES = Set.of("CDV_ORG_DIR", "CDV_ORG_ADDR", "USR_ORG_ADDR");
    private static final Set<String> PORTAL_ORG_MENU_CODES = Set.of(
            "APR_REQ_SUB", "APR_LINE_MGT", "CDV_ORG_DIR", "CDV_ORG_ADDR", "USR_ORG_ADDR");
    private static final String LOG_TARGET_TYPE = "EMPLOYEE";

    private final DepartmentMapper departmentMapper;
    private final PositionMapper positionMapper;
    private final AuthMapper authMapper;
    private final CurrentUserProvider currentUserProvider;
    private final LogRecorder logRecorder;

    /**
     * 메소드명: getDepartments
     * 하는 일: 유효 기간·포털 노출·사용 상태와 상위 계층이 모두 허용된 부서만 조직 트리로 구성한다.
     * @param keyword 부서명 또는 코드 검색어
     * @return 트리형 부서 목록
     * @throws BusinessException COM_403 메뉴 권한 없음
     * [사용처] DirectoryController.getDepartments
     */
    public List<DirectoryDepartmentResponse> getDepartments(String keyword) {
        requireDirectoryPermission();
        return visibleDepartmentTree(keyword);
    }

    /** 기존 조직 메뉴 또는 기안 메뉴 권한으로 공개 부서 트리만 조회한다. 직원 검색 권한은 확장하지 않는다. */
    public List<DirectoryDepartmentResponse> getApprovalDepartments() {
        requireMenuPermission(PORTAL_ORG_MENU_CODES);
        return visibleDepartmentTree(null);
    }

    /** [2 단계] 사용자 디렉터리 메뉴 확인 후 현재 적용 중인 필터 선택값만 조회한다. */
    public List<PositionOption> getPositions(PositionSearchRequest.AdminPositionType type) {
        requireDirectoryPermission();
        PositionSearchRequest condition = new PositionSearchRequest();
        condition.setStdType(type.toStandardType());
        condition.setUseYn(YesNo.Y);
        condition.setApplyStatus(PositionApplyStatus.ACTIVE);
        condition.setBaseDate(DateTimeUtils.today());
        return positionMapper.selectDirectoryPositions(condition).stream()
                .map(row -> new PositionOption(row.getLong("positionId"), row.getString("positionNm"))).toList();
    }

    @com.fasterxml.jackson.databind.annotation.JsonNaming(
            com.fasterxml.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record PositionOption(Long positionId, String positionNm) {
    }

    private List<DirectoryDepartmentResponse> visibleDepartmentTree(String keyword) {
        LocalDate today = DateTimeUtils.today();
        List<CamelHashMap> visibleRows = visibleDepartments(today);
        if (StringUtils.isNotBlank(keyword)) {
            String search = keyword.trim();
            visibleRows = ListUtils.filterWithAncestors(visibleRows,
                    row -> StringUtils.containsIgnoreCase(row.getString("deptNm"), search)
                            || StringUtils.containsIgnoreCase(row.getString("deptCode"), search),
                    row -> row.getLong("deptId"), row -> row.getLong("parentId"));
        }
        return ListUtils.buildTree(visibleRows, row -> row.getLong("deptId"), row -> row.getLong("parentId"),
                        (row, children) -> row.put(DirectoryDepartmentResponse.CHILDREN_KEY, children))
                .stream()
                .map(DirectoryDepartmentResponse::from)
                .toList();
    }

    /**
     * 메소드명: searchEmployees
     * 하는 일: 로그인 사용자의 메뉴 권한을 확인하고 업무 연락처 검색 및 접근 이력을 처리한다.
     * @param condition 검색 조건
     * @param clientIp 접속 IP
     * @return 페이지 결과
     * @throws BusinessException COM_403 메뉴 권한 없음 또는 개인정보 접근 이력 기록 실패
     * [사용처] DirectoryController.searchEmployees
     */
    public PageResponse<DirectoryEmployeeResponse> searchEmployees(
            DirectorySearchRequest condition, String clientIp) {
        String loginId = requireDirectoryPermission();
        condition.setKeyword(StringUtils.trimToNull(condition.getKeyword()));
        LocalDate today = DateTimeUtils.today();
        List<Long> visibleDeptIds = visibleDepartments(today).stream()
                .map(row -> row.getLong("deptId"))
                .toList();
        long totalCount = departmentMapper.countDirectoryEmployees(condition, today, visibleDeptIds);
        List<DirectoryEmployeeResponse> content = totalCount == 0
                ? List.of()
                : departmentMapper.selectDirectoryEmployees(condition, today, visibleDeptIds).stream()
                        .map(DirectoryEmployeeResponse::from)
                        .toList();
        logRecorder.recordPersonalDataAccess(loginId, LOG_TARGET_TYPE, LogRecorder.TARGET_LIST,
                AccessAction.VIEW.code(), "임직원 디렉터리 검색", clientIp);
        return PageResponse.of(content, totalCount, condition);
    }

    /**
     * 메소드명: requireDirectoryPermission
     * 하는 일: 현재 사용자가 조직도 또는 임직원 찾기 메뉴를 조회할 권한이 있는지 확인한다.
     * @return 로그인 ID
     * @throws BusinessException COM_401 미인증, COM_403 메뉴 권한 없음
     * [사용처] getDepartments(), searchEmployees()
     */
    private String requireDirectoryPermission() {
        return requireMenuPermission(DIRECTORY_MENU_CODES);
    }

    private String requireMenuPermission(Set<String> menuCodes) {
        String loginId = currentUserProvider.getLoginId();
        boolean allowed = authMapper.selectAccessibleMenus(loginId).stream()
                .anyMatch(menu -> menuCodes.contains(menu.getString("menuCode")));
        if (!allowed) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN);
        }
        return loginId;
    }

    /**
     * 메소드명: isVisibleDepartment
     * 하는 일: 부서와 모든 상위 부서의 사용·포털 노출·유효기간을 확인한다.
     * @param row 검사할 부서 행
     * @param byId 부서 ID별 전체 조직 행
     * @param today 기준 일자
     * @return 계층 전체가 공개 상태면 true
     * [사용처] visibleDepartments()
     */
    private boolean isVisibleDepartment(CamelHashMap row, Map<Long, CamelHashMap> byId, LocalDate today) {
        Set<Long> visited = new java.util.HashSet<>();
        CamelHashMap current = row;
        while (current != null) {
            Long deptId = current.getLong("deptId");
            if (deptId == null || !visited.add(deptId)
                    || !YesNo.Y.equals(current.getString("useYn"))
                    || !YesNo.Y.equals(current.getString("portalVisibleYn"))
                    || (current.getLocalDate("validFrom") != null && current.getLocalDate("validFrom").isAfter(today))
                    || (current.getLocalDate("validTo") != null && current.getLocalDate("validTo").isBefore(today))) {
                return false;
            }
            Long parentId = current.getLong("parentId");
            current = parentId == null ? null : byId.get(parentId);
            if (parentId != null && current == null) return false;
        }
        return true;
    }

    /**
     * 메소드명: visibleDepartments
     * 하는 일: WCPS 부서 전체에서 현재 사용자에게 공개 가능한 부서와 계층만 반환한다.
     * @param today 기준 일자
     * @return 공개 가능한 부서 행
     * [사용처] getDepartments(), searchEmployees()
     */
    private List<CamelHashMap> visibleDepartments(LocalDate today) {
        List<CamelHashMap> rows = departmentMapper.selectDirectoryDepartments();
        Map<Long, CamelHashMap> byId = rows.stream()
                .collect(Collectors.toMap(row -> row.getLong("deptId"), row -> row));
        return rows.stream().filter(row -> isVisibleDepartment(row, byId, today)).toList();
    }
}

/*
 * [코드 리뷰] 서버에서 메뉴 권한과 부서 계층의 공개 여부를 재검증하고, 사용자 응답은 업무 연락처로 최소화한다.
 * [초보자 핵심 개념 2가지]
 * 1) 클라이언트의 메뉴 숨김은 권한 검사가 아니므로 API 서비스에서도 메뉴 코드를 확인한다.
 * 2) 상위 부서가 비공개면 하위 부서도 제외해 비공개 조직의 이름이 루트처럼 노출되는 것을 막는다.
 */
