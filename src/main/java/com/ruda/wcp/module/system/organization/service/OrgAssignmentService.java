package com.ruda.wcp.module.system.organization.service;

import com.ruda.wcp.module.system.organization.DepartmentErrorCode;
import com.ruda.wcp.module.system.organization.mapper.DepartmentMapper;

import java.time.LocalDate;
import java.util.List;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.module.system.organization.OrgAssignmentErrorCode;
import com.ruda.wcp.module.system.organization.dto.admin.OrgDtos;
import com.ruda.wcp.module.system.organization.mapper.OrgAssignmentMapper;
import com.ruda.wcp.global.security.AdministratorChecker;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.organization.service.OrgAssignmentService
 * 프로그램 목적: 관리자 포털의 "겸직 관리"와 "조직·부서 관리"의 책임자·담당자 지정을 처리한다.
 *  - 업무 설명: 겸직은 사용자가 소속 부서 외에 다른 부서에서 맡는 직책과 적용 기간이다. 부서 책임자는 부서장(HEAD, 기간당 1명)·부책임자·담당자다.
 *               두 가지 모두 삭제·해제 시 행을 지우지 않고 사용 여부만 N 으로 바꿔 이력을 남긴다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 겸직 조회·등록·수정·삭제  2) 부서 책임자 조회·지정·해제
 * 코딩 순서 : ① 최고관리자 확인 → ② 사용자·부서 확인 → ③ 기간·중복 검증 → ④ 저장 → ⑤ 응답 변환
 *  - 책임      : 겸직·책임자 업무 규칙 (SQL 은 OrgAssignmentMapper)
 *  - 허용 의존 : global, module.adminportal 내부
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Service // 업무 로직 Bean
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본은 조회 전용, 변경 메서드만 @Transactional
public class OrgAssignmentService {

    private static final String TYPE_HEAD = "HEAD";

    private final OrgAssignmentMapper mapper;
    private final AdministratorChecker administratorChecker;
    private final DepartmentMapper departmentMapper;

    // ------------------------------------------------------------------------
    // [겸직]
    // ------------------------------------------------------------------------

    /**
     * 메소드명 : getConcurrentPosts
     * 하는 일  : 겸직 목록. 사용자·부서로 좁히거나 오늘 적용 중인 건만 볼 수 있다.
     * <pre>[사용처] OrgAssignmentController.getConcurrentPosts</pre>
     */
    public List<OrgDtos.Concurrent> getConcurrentPosts(Long userId, Long deptId, boolean activeOnly) {
        administratorChecker.requireAdministrator();
        LocalDate today = DateTimeUtils.today();
        return mapper.selectConcurrentPosts(userId, deptId, activeOnly, today).stream()
                .map(row -> OrgDtos.Concurrent.from(row, today)).toList();
    }

    /**
     * 메소드명 : createConcurrentPost
     * 하는 일  : 겸직을 등록한다. 사용 중인 사용자·부서만 가능하고, 같은 사용자·부서의 기간이 겹치면 거부한다.
     * @throws BusinessException ADP_001 사용자 없음, ADP_002 부서 없음, ADP_003 기간 오류, ADP_004 기간 중복
     * <pre>[사용처] OrgAssignmentController.createConcurrentPost</pre>
     */
    @Transactional
    public OrgDtos.Concurrent createConcurrentPost(OrgDtos.ConcurrentCreate request) {
        String loginId = administratorChecker.requireAdministrator();
        departmentMapper.lockOrganization();
        requireUserAndDept(request.userId(), request.deptId());
        requirePeriod(request.startDate(), request.endDate());
        if (mapper.countConcurrentOverlap(request.userId(), request.deptId(), request.startDate(), farFuture(request.endDate()), 0L) > 0) {
            throw new BusinessException(OrgAssignmentErrorCode.ASSIGNMENT_DUPLICATED);
        }
        CamelHashMap values = new CamelHashMap().set("userId", request.userId()).set("deptId", request.deptId())
                .set("dutyCode", request.dutyCode()).set("startDate", request.startDate()).set("endDate", request.endDate())
                .set("remark", StringUtils.trimToNull(request.remark())).set("loginId", loginId);
        mapper.insertConcurrentPost(values);
        return concurrent(values.getLong("concId"));
    }

    /**
     * 메소드명 : updateConcurrentPost
     * 하는 일  : 겸직의 직책·기간·비고를 수정한다(사용자·부서는 바꾸지 않는다).
     * @throws BusinessException ADP_006 없음, ADP_003 기간 오류, ADP_004 기간 중복
     * <pre>[사용처] OrgAssignmentController.updateConcurrentPost</pre>
     */
    @Transactional
    public OrgDtos.Concurrent updateConcurrentPost(Long concId, OrgDtos.ConcurrentUpdate request) {
        String loginId = administratorChecker.requireAdministrator();
        departmentMapper.lockOrganization();
        CamelHashMap current = requireConcurrent(concId);
        requirePeriod(request.startDate(), request.endDate());
        if (mapper.countConcurrentOverlap(current.getLong("userId"), current.getLong("deptId"), request.startDate(),
                farFuture(request.endDate()), concId) > 0) {
            throw new BusinessException(OrgAssignmentErrorCode.ASSIGNMENT_DUPLICATED);
        }
        CamelHashMap values = new CamelHashMap().set("concId", concId).set("dutyCode", request.dutyCode())
                .set("startDate", request.startDate()).set("endDate", request.endDate())
                .set("remark", StringUtils.trimToNull(request.remark())).set("loginId", loginId);
        if (mapper.updateConcurrentPost(values) == 0) {
            throw new BusinessException(OrgAssignmentErrorCode.ASSIGNMENT_NOT_FOUND);
        }
        return concurrent(concId);
    }

    /**
     * 메소드명 : deleteConcurrentPost
     * 하는 일  : 겸직을 삭제(사용 안 함 처리)한다.
     * @throws BusinessException ADP_006 없음
     * <pre>[사용처] OrgAssignmentController.deleteConcurrentPost</pre>
     */
    @Transactional
    public void deleteConcurrentPost(Long concId) {
        String loginId = administratorChecker.requireAdministrator();
        departmentMapper.lockOrganization();
        if (mapper.disableConcurrentPost(concId, loginId) == 0) {
            throw new BusinessException(OrgAssignmentErrorCode.ASSIGNMENT_NOT_FOUND);
        }
    }

    // ------------------------------------------------------------------------
    // [부서 책임자]
    // ------------------------------------------------------------------------

    /**
     * 메소드명 : getDeptManagers
     * 하는 일  : 부서 책임자 목록. 부서로 좁히거나 오늘 적용 중인 건만 볼 수 있다.
     * <pre>[사용처] OrgAssignmentController.getDeptManagers</pre>
     */
    public List<OrgDtos.Manager> getDeptManagers(Long deptId, boolean activeOnly) {
        administratorChecker.requireAdministrator();
        LocalDate today = DateTimeUtils.today();
        return mapper.selectDeptManagers(deptId, activeOnly, today).stream().map(row -> OrgDtos.Manager.from(row, today)).toList();
    }

    /**
     * 메소드명 : createDeptManager
     * 하는 일  : 부서 책임자(부서장·부책임자·담당자)를 지정한다. 부서장은 같은 기간에 부서당 1명이다.
     * @throws BusinessException ADP_001·002 대상 없음, ADP_003 기간 오류, ADP_004 같은 사용자 중복, ADP_005 부서장 중복
     * <pre>[사용처] OrgAssignmentController.createDeptManager</pre>
     */
    @Transactional
    public OrgDtos.Manager createDeptManager(OrgDtos.ManagerCreate request) {
        String loginId = administratorChecker.requireAdministrator();
        departmentMapper.lockOrganization();
        requireUserAndDept(request.userId(), request.deptId());
        if (TYPE_HEAD.equals(request.type()) && departmentMapper.eligibleHead(request.deptId(), request.userId(), DateTimeUtils.today()) == 0)
            throw new BusinessException(DepartmentErrorCode.INVALID_HEAD);
        requirePeriod(request.startDate(), request.endDate());
        if (mapper.countManagerOverlap(request.deptId(), request.userId(), request.type(), request.startDate(), farFuture(request.endDate())) > 0) {
            throw new BusinessException(TYPE_HEAD.equals(request.type())
                    ? OrgAssignmentErrorCode.HEAD_DUPLICATED : OrgAssignmentErrorCode.ASSIGNMENT_DUPLICATED);
        }
        CamelHashMap values = new CamelHashMap().set("deptId", request.deptId()).set("userId", request.userId())
                .set("type", request.type()).set("startDate", request.startDate()).set("endDate", request.endDate())
                .set("loginId", loginId);
        mapper.insertDeptManager(values);
        LocalDate today = DateTimeUtils.today();
        return OrgDtos.Manager.from(mapper.selectDeptManager(values.getLong("managerId")), today);
    }

    /**
     * 메소드명 : releaseDeptManager
     * 하는 일  : 부서 책임자 지정을 해제(사용 안 함 처리)한다.
     * @throws BusinessException ADP_006 없음
     * <pre>[사용처] OrgAssignmentController.releaseDeptManager</pre>
     */
    @Transactional
    public void releaseDeptManager(Long managerId) {
        String loginId = administratorChecker.requireAdministrator();
        departmentMapper.lockOrganization();
        if (mapper.disableDeptManager(managerId, loginId) == 0) {
            throw new BusinessException(OrgAssignmentErrorCode.ASSIGNMENT_NOT_FOUND);
        }
    }

    // ------------------------------------------------------------------------
    // [내부] 검증 · 조회 보조
    // ------------------------------------------------------------------------

    /**
     * 메소드명 : requireUserAndDept
     * 하는 일  : 대상 사용자와 부서가 모두 활성 상태로 존재하는지 확인한다.
     * @param userId 사용자 PK
     * @param deptId 부서 PK
     * @throws BusinessException USER_NOT_FOUND, DEPT_NOT_FOUND
     * <pre>
     *  [사용처] 겸직·보직 등록
     * </pre>
     */
    private void requireUserAndDept(Long userId, Long deptId) {
        if (mapper.countActiveUser(userId) == 0) {
            throw new BusinessException(OrgAssignmentErrorCode.USER_NOT_FOUND);
        }
        if (mapper.countActiveDept(deptId) == 0) {
            throw new BusinessException(OrgAssignmentErrorCode.DEPT_NOT_FOUND);
        }
    }

    /** 종료일이 있으면 시작일 이상이어야 한다. */
    private void requirePeriod(LocalDate start, LocalDate end) {
        if (end != null && end.isBefore(start)) {
            throw new BusinessException(OrgAssignmentErrorCode.INVALID_PERIOD);
        }
    }

    /** 종료일이 없으면(계속) 겹침 검사용으로 아주 먼 날짜를 사용한다. */
    private LocalDate farFuture(LocalDate end) {
        return end == null ? LocalDate.of(9999, 12, 31) : end;
    }

    /**
     * 메소드명 : requireConcurrent
     * 하는 일  : 겸직 1건을 조회하고 없으면 예외를 던진다.
     * @param concId 겸직 PK
     * @return 겸직 행
     * @throws BusinessException ASSIGNMENT_NOT_FOUND
     * <pre>
     *  [사용처] concurrent, 겸직 수정·종료
     * </pre>
     */
    private CamelHashMap requireConcurrent(Long concId) {
        CamelHashMap row = mapper.selectConcurrentPost(concId);
        if (row == null) {
            throw new BusinessException(OrgAssignmentErrorCode.ASSIGNMENT_NOT_FOUND);
        }
        return row;
    }

    /**
     * 메소드명 : concurrent
     * 하는 일  : 겸직 1건을 조회해 응답으로 변환한다(적용 상태는 오늘 날짜 기준).
     * @param concId 겸직 PK
     * @return 겸직 응답
     * @throws BusinessException ASSIGNMENT_NOT_FOUND
     * <pre>
     *  [사용처] 겸직 등록·수정 후 응답 조립
     * </pre>
     */
    private OrgDtos.Concurrent concurrent(Long concId) {
        return OrgDtos.Concurrent.from(requireConcurrent(concId), DateTimeUtils.today());
    }
}

/* ============================================================================
 * [코드 리뷰] 겸직·책임자 서비스. 데이터 흐름: Controller → 최고관리자 확인 → 사용자·부서·기간 검증 → 중복(기간 겹침) 검사 → 저장 → 응답.
 * - 보안 관련: 서버 인가(최고관리자), 감사 값·사용 여부를 요청으로 받지 않음 → SonarQube·ZAP 점검 대상.
 * - TODO:[개선안] 겸직 직책 코드는 공통코드(DUTY_CODE)에 있는 값인지 검증하지 않는다. 코드 검증을 넣으려면 공통코드 조회가 필요하다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 기간 겹침 검사: 두 기간 A, B 가 겹치려면 A.시작 ≤ B.종료 이고 A.종료 ≥ B.시작 이다. 종료일이 없으면(계속) 아주 먼 날짜로 본다.
 * 2) 논리 삭제: 행을 지우지 않고 use_yn = N 으로 바꿔 "누가 언제까지 겸직했는지" 이력을 보존한다.
 * ============================================================================
 */
