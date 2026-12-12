package com.ruda.wcp.module.system.employee.service;

import java.time.LocalDateTime;
import java.util.List;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.global.response.SaveResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.response.ExportFile;
import com.ruda.wcp.global.util.ExcelUtils;
import com.ruda.wcp.global.util.ExcelUtils.ExcelColumn;
import com.ruda.wcp.global.util.MaskingUtils;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.system.employee.EmployeeErrorCode;
import com.ruda.wcp.module.system.employee.EmployeeStatus;
import com.ruda.wcp.module.system.employee.dto.request.EmployeeCreateRequest;
import com.ruda.wcp.module.system.employee.dto.request.EmployeeDeleteRequest;
import com.ruda.wcp.module.system.employee.dto.request.EmployeeExportRequest;
import com.ruda.wcp.module.system.employee.dto.request.EmployeeSearchRequest;
import com.ruda.wcp.module.system.employee.dto.request.EmployeeUpdateRequest;
import com.ruda.wcp.module.system.employee.dto.response.EmployeeCodeOptionResponse;
import com.ruda.wcp.module.system.employee.dto.response.EmployeeDetailResponse;
import com.ruda.wcp.module.system.employee.dto.response.EmployeeResponse;
import com.ruda.wcp.module.system.employee.mapper.EmployeeMapper;
import com.ruda.wcp.module.system.employee.model.Employee;
import com.ruda.wcp.module.system.organization.mapper.DepartmentMapper;
import com.ruda.wcp.shared.auth.AdministratorChecker;
import com.ruda.wcp.shared.log.AccessAction;
import com.ruda.wcp.shared.log.LogRecorder;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.employee.service.EmployeeService
 * 프로그램 목적: 사원 인사정보의 조회·등록·수정·논리 삭제·엑셀 다운로드를 처리한다. (관리자 전용)
 *  - 업무 설명: 사원 정보는 개인정보이므로 모든 작업을 개인정보 접근 이력(tb_indvdl_info_inq_his)에 남기고,
 *               수정·삭제는 updated_at 값(version)이 같을 때만 반영하는 낙관적 잠금을 쓴다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 목록·상세 조회  2) 등록·수정·삭제(사용 중지)  3) 마스킹된 엑셀 다운로드(최대 1만 건)
 * 코딩 순서 : ① 관리자 확인 → ② 대상 조회·검증(중복·부서·상태) → ③ 변경 → ④ 접근 이력 기록
 *  - 책임      : 사원 업무 규칙과 접근 이력 기록 (SQL 은 EmployeeMapper)
 *  - 허용 의존 : global, shared(auth·log), module.system.organization.mapper(부서 사용 여부 확인)
 *  - 변경 영향 : /api/system/employees, tb_employee, 개인정보 접근 이력
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    접근 이력 행위 코드 상수화·주석 표준화 (동작 변경 없음)
 * ============================================================================
 */
@Service // 업무 로직 Bean
@Slf4j
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본은 조회 전용, 변경 메서드만 @Transactional
public class EmployeeService {

    private static final String LOG_TARGET_TYPE = "EMPLOYEE";
    static final int EXPORT_MAX_ROWS = 10_000;
    private static final String EXPORT_SHEET_NAME = "사원 목록";
    private static final String EXPORT_FILE_PREFIX = "employees_";

    private final EmployeeMapper employeeMapper;
    private final DepartmentMapper departmentMapper;
    private final AdministratorChecker administratorChecker;
    private final LogRecorder logRecorder;

    /**
     * 메소드명 : getEmployees
     * 하는 일  : 검색 조건으로 사원 목록을 페이징 조회하고 접근 이력을 남긴다.
     * @throws BusinessException COM_403 관리자 권한 없음
     * <pre>[사용처] EmployeeController.getEmployees</pre>
     */
    public PageResponse<EmployeeResponse> getEmployees(EmployeeSearchRequest condition, String clientIp) {
        String loginId = administratorChecker.requireAdministrator();
        recordAccess(loginId, LogRecorder.TARGET_LIST, AccessAction.VIEW.code(), "사원 목록 조회", clientIp);
        long totalCount = employeeMapper.countEmployees(condition);
        List<EmployeeResponse> content = totalCount == 0
                ? List.of()
                : employeeMapper.selectEmployees(condition).stream().map(EmployeeResponse::from).toList();
        return PageResponse.of(content, totalCount, condition);
    }

    /**
     * 메소드명 : exportEmployees
     * 하는 일  : [3 단계] 검색 결과를 건수 제한·개인정보 마스킹 후 엑셀로 내려주고 다운로드 이력을 기록한다.
     * @param request 검색 조건과 다운로드 사유
     * @param clientIp 요청 IP
     * @return 안전한 파일명과 XLSX 바이트
     * @throws BusinessException EMP_006 건수 초과, COM_403 관리자 권한 없음
     */
    @Transactional
    public ExportFile exportEmployees(EmployeeExportRequest request, String clientIp) {
        String loginId = administratorChecker.requireAdministrator();
        long totalCount = employeeMapper.countEmployees(request);
        if (totalCount > EXPORT_MAX_ROWS) {
            throw new BusinessException(EmployeeErrorCode.EXPORT_LIMIT_EXCEEDED);
        }

        List<CamelHashMap> rows = totalCount == 0 ? List.of() : employeeMapper.selectEmployeeExportList(request);
        recordAccess(loginId, LogRecorder.TARGET_LIST, AccessAction.EXPORT.code(),
                "[사원 엑셀 다운로드] " + rows.size() + "건 - " + request.getDownloadReason(), clientIp);

        log.info("[사원] 엑셀 내보내기: {}건", rows.size());
        return ExcelUtils.toTimestampedExportFile(EXPORT_FILE_PREFIX, EXPORT_SHEET_NAME, exportColumns(), rows);
    }

    /** 사원 등록·수정 화면의 직급·직책 선택 목록(공통코드 POSI_CODE, DUTY_CODE). 관리자만 조회한다. */
    public List<EmployeeCodeOptionResponse> getCodeOptions() {
        administratorChecker.requireAdministrator();
        return employeeMapper.selectPositionDutyOptions().stream().map(EmployeeCodeOptionResponse::from).toList();
    }

    /**
     * 메소드명 : getEmployee
     * 하는 일  : 사원 1명의 상세정보를 조회하고 접근 이력을 남긴다.
     * @throws BusinessException EMP_NOT_FOUND 대상 없음
     * <pre>[사용처] EmployeeController.getEmployee</pre>
     */
    public EmployeeDetailResponse getEmployee(Long employeeId, String clientIp) {
        String loginId = administratorChecker.requireAdministrator();
        CamelHashMap row = findEmployee(employeeId);
        recordAccess(loginId, String.valueOf(employeeId), AccessAction.VIEW.code(), "사원 상세정보 조회", clientIp);
        return EmployeeDetailResponse.from(row);
    }

    /**
     * 메소드명 : createEmployee
     * 하는 일  : 사원을 등록한다. 사번·카드번호 중복, 사용 중인 부서, 허용된 재직 상태를 검증한다.
     * @return 생성된 PK 와 version(updated_at)
     * <pre>[사용처] EmployeeController.createEmployee</pre>
     */
    @Transactional
    public SaveResponse createEmployee(EmployeeCreateRequest request, String clientIp) {
        String loginId = administratorChecker.requireAdministrator();
        departmentMapper.lockOrganization(); // 폐지 검증 후 새 소속 인원이 들어오는 경합을 방지한다.
        Employee employee = request.toModel();
        validateEmployee(employee, null);
        employee.markCreatedBy(loginId);
        employeeMapper.insertEmployee(employee);
        LocalDateTime version = employeeMapper.selectEmployeeVersion(employee.getEmployeeId());
        recordAccess(loginId, String.valueOf(employee.getEmployeeId()), AccessAction.CREATE.code(), "사원정보 등록", clientIp);
        log.info("[사원] 등록 완료: employeeId={}", employee.getEmployeeId());
        return new SaveResponse(employee.getEmployeeId(), version);
    }

    /**
     * 메소드명 : updateEmployee
     * 하는 일  : 사원 정보를 수정한다. 요청 version 이 현재 값과 다르면 다른 사용자가 먼저 수정한 것으로 보고 거부한다.
     * @throws BusinessException VERSION_CONFLICT 동시 수정
     * <pre>[사용처] EmployeeController.updateEmployee</pre>
     */
    @Transactional
    public SaveResponse updateEmployee(Long employeeId, EmployeeUpdateRequest request, String clientIp) {
        String loginId = administratorChecker.requireAdministrator();
        departmentMapper.lockOrganization();
        CamelHashMap existing = findEmployee(employeeId);
        LocalDateTime currentVersion = existing.getLocalDateTime("updatedAt");
        if (!request.getVersion().equals(currentVersion)) {
            throw new BusinessException(EmployeeErrorCode.VERSION_CONFLICT);
        }

        Employee employee = request.toModel(employeeId);
        validateEmployee(employee, employeeId);
        employee.markUpdatedBy(loginId);
        if (employeeMapper.updateEmployee(employee, request.getVersion()) == 0) {
            throw new BusinessException(EmployeeErrorCode.VERSION_CONFLICT);
        }
        LocalDateTime version = employeeMapper.selectEmployeeVersion(employeeId);
        recordAccess(loginId, String.valueOf(employeeId), AccessAction.UPDATE.code(), "사원정보 수정", clientIp);
        log.info("[사원] 수정 완료: employeeId={}", employeeId);
        return new SaveResponse(employeeId, version);
    }

    /**
     * 메소드명 : deleteEmployee
     * 하는 일  : 사원을 논리 삭제(사용 중지)한다. 행을 지우지 않고 use_yn 만 바꿔 이력을 보존한다.
     * @throws BusinessException VERSION_CONFLICT 동시 수정
     * <pre>[사용처] EmployeeController.deleteEmployee</pre>
     */
    @Transactional
    public void deleteEmployee(Long employeeId, EmployeeDeleteRequest request, String clientIp) {
        String loginId = administratorChecker.requireAdministrator();
        CamelHashMap existing = findEmployee(employeeId);
        if (!request.getVersion().equals(existing.getLocalDateTime("updatedAt"))
                || employeeMapper.softDeleteEmployee(employeeId, request.getVersion(), loginId) == 0) {
            throw new BusinessException(EmployeeErrorCode.VERSION_CONFLICT);
        }
        recordAccess(loginId, String.valueOf(employeeId), AccessAction.DELETE.code(), "사원정보 삭제(사용 중지)", clientIp);
        log.info("[사원] 삭제(사용 중지) 완료: employeeId={}", employeeId);
    }

    /** 등록·수정 공통 검증: 사번·카드번호 중복(수정 시 본인 제외), 사용 중인 부서, 허용된 재직 상태. */
    private void validateEmployee(Employee employee, Long excludeEmployeeId) {
        if (employeeMapper.countEmployeeNo(employee.getEmployeeNo(), excludeEmployeeId) > 0) {
            throw new BusinessException(EmployeeErrorCode.EMPLOYEE_NO_DUPLICATED);
        }
        if (StringUtils.isNotBlank(employee.getEmployeeCardNo())
                && employeeMapper.countEmployeeCardNo(employee.getEmployeeCardNo(), excludeEmployeeId) > 0) {
            throw new BusinessException(EmployeeErrorCode.EMPLOYEE_CARD_NO_DUPLICATED);
        }
        if (departmentMapper.countActiveDepartment(employee.getDeptId()) == 0) {
            throw new BusinessException(EmployeeErrorCode.DEPARTMENT_NOT_AVAILABLE);
        }
        if (!EmployeeStatus.contains(employee.getStatusCode())) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
    }

    /** 사원 1건 조회. 없으면 EMP_NOT_FOUND. */
    private CamelHashMap findEmployee(Long employeeId) {
        return employeeMapper.selectEmployee(employeeId)
                .orElseThrow(() -> new BusinessException(EmployeeErrorCode.EMPLOYEE_NOT_FOUND));
    }

    /** 개인정보 접근 이력 기록. 실패하면 LogRecorder 가 업무를 막는다(법적 기록). */
    private void recordAccess(String loginId, String targetId, String actionCode, String purpose, String clientIp) {
        logRecorder.recordPersonalDataAccess(loginId, LOG_TARGET_TYPE, targetId, actionCode, purpose, clientIp);
    }

    /** 엑셀 열 정의. 이름·이메일·연락처는 마스킹해서 내보낸다. */
    private static List<ExcelColumn<CamelHashMap>> exportColumns() {
        return List.of(
                new ExcelColumn<>("사번", row -> row.getString("employeeNo")),
                new ExcelColumn<>("성명", row -> MaskingUtils.maskName(row.getString("employeeNm"))),
                new ExcelColumn<>("부서", row -> row.getString("deptNm")),
                new ExcelColumn<>("직급", row -> row.getString("positionNm")),
                new ExcelColumn<>("직책·직무", row -> row.getString("dutyNm")),
                new ExcelColumn<>("재직 상태",
                        row -> StringUtils.equals(YesNo.N, row.getString("useYn"))
                                ? "삭제됨"
                                : EmployeeStatus.labelOf(row.getString("statusCode"))),
                new ExcelColumn<>("이메일", row -> MaskingUtils.maskEmail(row.getString("email"))),
                new ExcelColumn<>("연락처", row -> MaskingUtils.maskPhone(row.getString("mobileNo"))),
                new ExcelColumn<>("최종 수정", row -> row.getLocalDateTime("updatedAt")));
    }
}

/* ============================================================================
 * [코드 리뷰] 사원 관리 서비스. 데이터 흐름: Controller → 관리자 확인 → 조회·검증 → 변경 → 접근 이력 → 응답(SaveResponse 의 version).
 * - 보안 관련: 개인정보 마스킹·접근 이력·다운로드 건수 제한(1만 건)·낙관적 잠금 → SonarQube·ZAP 점검 대상.
 * - TODO:[개선안] 접근 이력 행위 코드(VIEW/EXPORT ...)는 UserService 와 같은 값을 쓴다. 2곳 이상이면 공통 enum 으로 올린다(승인 필요).
 *
 * [초보자 핵심 개념 2가지]
 * 1) 낙관적 잠금(version=updated_at): 화면이 본 시점의 값과 같을 때만 UPDATE 한다. 다르면 충돌로 처리해 덮어쓰기 사고를 막는다.
 * 2) 논리 삭제: DELETE 대신 use_yn='N' 으로 바꿔 이력과 참조 데이터를 보존한다.
 * ============================================================================
 */
