package com.ruda.wcp.module.system.user.service;

import java.time.LocalDate;
import com.ruda.wcp.global.util.DateTimeUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.api.AvailabilityResponse;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.api.ExportFile;
import com.ruda.wcp.global.excel.ExcelUtils;
import com.ruda.wcp.global.excel.ExcelUtils.ExcelColumn;
import com.ruda.wcp.global.util.ListUtils;
import com.ruda.wcp.global.util.MaskingUtils;
import com.ruda.wcp.global.util.SecureRandomUtils;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.system.organization.mapper.DepartmentMapper;
import com.ruda.wcp.module.system.user.UserErrorCode;
import com.ruda.wcp.module.system.user.dto.request.UserCreateRequest;
import com.ruda.wcp.module.system.user.dto.request.UserExportRequest;
import com.ruda.wcp.module.system.user.dto.request.UserSearchRequest;
import com.ruda.wcp.module.system.user.dto.request.UserUnlockRequest;
import com.ruda.wcp.module.system.user.dto.request.UserUpdateRequest;
import com.ruda.wcp.module.system.user.dto.response.UserCreateResponse;
import com.ruda.wcp.module.system.user.dto.response.UserDetailResponse;
import com.ruda.wcp.module.system.user.dto.response.UserResponse;
import com.ruda.wcp.module.system.user.dto.response.UserRoleResponse;
import com.ruda.wcp.module.system.user.dto.response.UserUnlockResponse;
import com.ruda.wcp.module.system.user.dto.response.UserUnlockResponse.Item;
import com.ruda.wcp.module.system.user.dto.response.UserUnlockResponse.Reason;
import com.ruda.wcp.module.system.user.dto.response.UserUnlockResponse.ResultType;
import com.ruda.wcp.module.system.user.dto.response.UserUpdateResponse;
import com.ruda.wcp.module.system.user.mapper.UserMapper;
import com.ruda.wcp.module.system.user.model.User;
import com.ruda.wcp.global.security.AdministratorChecker;
import com.ruda.wcp.global.audit.HistoryRecorder;
import com.ruda.wcp.global.audit.AccessAction;
import com.ruda.wcp.global.audit.LogRecorder;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.user.service.UserService
 * 프로그램 목적: 사용자 계정을 조회·등록·수정하고, 잠긴 계정을 해제하며, 마스킹한 사용자 목록을 엑셀로 내려준다.
 *               계정·권한을 직접 바꾸는 보안 핵심 업무이므로 최고관리자만 수행할 수 있다.
 *  - 업무 설명: 사용자(tb_user) ─< 사용자별 권한(tb_user_author) >─ 권한그룹(tb_author_grp), 부서(tb_dept)
 *               수정은 updated_at 을 버전값으로 쓰는 낙관적 잠금, 엑셀·잠금 해제는 개인정보 접근 이력(tb_indvdl_info_inq_his)에 기록
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 목록·상세·ID 중복 확인  2) 등록(임시 비밀번호 BCrypt)·수정(낙관적 잠금·권한 동기화·본인 잠금 방지)
 *             3) 계정 잠금 일괄 해제(계정별 결과)  4) 엑셀 다운로드(건수 제한·마스킹·이력)
 * 코딩 순서 : ① Mapper·XML → ② ErrorCode(USR_xxx) → ③ 조회 → ④ 등록·수정(검증 → 저장 → 권한) → ⑤ 잠금 해제 → ⑥ 엑셀
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.12  WCPS    최초작성
 * 2026.11.12  WCPS    DDL 전체 구축 스크립트 반영 (상태 코드·개인정보 접근 이력)
 * ============================================================================
 */
@Service // 업무 로직 Bean 등록
@Slf4j
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본 읽기 전용 (변경 메서드만 @Transactional 로 쓰기 허용)
public class UserService {

    /** 임시 비밀번호 길이 (영대·영소·숫자·특수 포함, SecureRandomUtils) */
    private static final int TEMPORARY_PASSWORD_LENGTH = 12;
    /** 엑셀 다운로드 최대 건수 (메모리·DB 부하 제한) */
    static final int EXPORT_MAX_ROWS = 10_000;
    // [변경 2026.11.12] 상태 코드 01/02 → ACTIVE/LOCKED, 코드그룹 USER_STAT → USER_STATUS (DDL 기본값 ACTIVE)
    /** 계정 상태 코드 (공통코드 USER_STATUS: ACTIVE 정상, LOCKED 잠김, DORMANT 휴면) */
    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String STATUS_LOCKED = "LOCKED";
    // [변경 2026.11.12] tb_indvdl_info_inq_his 에 target_type·target_id·action_code 컬럼 추가 → 기록값 상수화
    /** 개인정보 접근 이력: 대상 유형·행위 코드·대상 식별값·사유 접두어 */
    private static final String LOG_TARGET_TYPE = "USER";
    private static final String LOG_PREFIX_EXPORT = "[사용자 엑셀 다운로드] ";
    private static final String LOG_PREFIX_UNLOCK = "[계정 잠금 해제] ";
    private static final String EXPORT_SHEET_NAME = "사용자 목록";
    private static final String EXPORT_FILE_PREFIX = "users_";

    private final UserMapper userMapper;
    private final DepartmentMapper departmentMapper;
    private final AdministratorChecker administratorChecker;
    private final PasswordEncoder passwordEncoder;
    private final LogRecorder logRecorder;
    private final HistoryRecorder historyRecorder; // 사용자 변경·발령 이력 (같은 트랜잭션에서 기록)

    /**
     * 메소드명 : getUsers
     * 하는 일  : [1 단계] 검색 조건으로 사용자 목록을 페이지 단위 조회 (건수 0 이면 목록 SQL 생략)
     * @param condition 검색·정렬·페이징 조건
     * @return 현재 페이지 목록 + 전체 건수
     * @throws BusinessException COM_403 최고관리자 아님
     */
    public PageResponse<UserResponse> getUsers(UserSearchRequest condition) {
        administratorChecker.requireAdministrator();
        return findUserPage(condition);
    }

    /**
     * 메소드명 : getDepartmentUsers
     * 하는 일  : [1 단계] 부서 소속 사용자 목록. 부서 존재 확인(없으면 404) 후 목록 조회를 부서 조건으로 재사용
     * @param deptId    부서 PK (경로 값이 검색 조건 deptId 를 덮어쓴다)
     * @param condition 페이징·정렬
     * @return 사용자 페이지
     * @throws BusinessException COM_404 부서 없음, COM_403 권한 없음
     * <pre>
     *  [사용처] UserController.getDepartmentUsers (GET /api/system/departments/{deptId}/users)
     * </pre>
     */
    // [변경 2026.11.12] 신규: 조직·부서 명세의 소속 사용자 조회 (부서 조회는 DepartmentMapper 재사용, user → organization 단방향)
    public PageResponse<UserResponse> getDepartmentUsers(Long deptId, UserSearchRequest condition) {
        administratorChecker.requireAdministrator();
        if (departmentMapper.selectDepartment(deptId).isEmpty()) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND);
        }
        condition.setDeptId(deptId);
        return findUserPage(condition);
    }

    /** 목록·부서 소속 목록 공통: 건수 0 이면 목록 SQL 생략. */
    private PageResponse<UserResponse> findUserPage(UserSearchRequest condition) {
        long totalCount = userMapper.countUserList(condition);
        if (totalCount == 0) {
            return PageResponse.of(List.of(), 0, condition);
        }
        List<UserResponse> content = userMapper.selectUserList(condition).stream()
                .map(UserResponse::from)
                .toList();
        return PageResponse.of(content, totalCount, condition);
    }

    /**
     * 메소드명 : getUser
     * 하는 일  : [1 단계] 사용자 상세 (기본정보·부서·권한·잠금 상태, 비밀정보 제외) + 수정용 버전값
     * @param userId 사용자 PK
     * @return 사용자 상세
     * @throws BusinessException USR_001 없음, COM_403 권한 없음
     */
    // TODO:[개선안] 이메일·휴대전화 열람도 개인정보 접근 이력 대상인지 개인정보보호 담당자와 확인 후 기록 추가
    public UserDetailResponse getUser(Long userId) {
        administratorChecker.requireAdministrator();
        CamelHashMap user = findUser(userId);
        List<UserRoleResponse> roles = userMapper.selectUserRoles(userId).stream()
                .map(UserRoleResponse::from)
                .toList();
        return UserDetailResponse.of(user, roles);
    }

    /**
     * 메소드명 : isLoginIdAvailable
     * 하는 일  : [1 단계] 로그인 ID 사용 가능 여부 (화면 안내용, 등록 시 다시 검사)
     * @param loginId 확인할 로그인 ID (형식은 Controller 에서 검증)
     * @return 사용 가능 여부
     * @throws BusinessException COM_403 권한 없음
     */
    // [변경 2026.11.12] 전용 LoginIdAvailabilityResponse → 공통 AvailabilityResponse (부서 코드 확인과 같은 응답)
    public AvailabilityResponse isLoginIdAvailable(String loginId) {
        administratorChecker.requireAdministrator();
        return new AvailabilityResponse(loginId, userMapper.countLoginId(loginId) == 0);
    }

    /**
     * 메소드명 : createUser
     * 하는 일  : [3 단계] 사용자 등록. 로그인 ID 재검증 → 부서·권한 검증 → 임시 비밀번호 BCrypt 저장 → 권한 부여
     * @param request 등록 요청
     * @return 생성 ID + 임시 비밀번호(1회 전달)
     * @throws BusinessException USR_002 ID 중복, USR_004 부서, USR_005 권한그룹, COM_400 권한 중복, COM_403 권한 없음
     * <pre>
     *  [사용처] UserController.createUser (POST /api/system/users)
     * </pre>
     */
    @Transactional // 쓰기 트랜잭션: 사용자·권한 저장이 모두 성공해야 반영
    public UserCreateResponse createUser(UserCreateRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        departmentMapper.lockOrganization(); // 부서 폐지와 인원 배치를 같은 잠금 순서로 직렬화한다.
        validateAccount(request, null);

        // [1] 로그인 ID 최종 재검증: 중복 확인 API 이후 다른 관리자가 같은 ID 를 등록했을 수 있다
        // [주의] 동시 등록이 검사를 함께 통과하면 UNIQUE 제약 위반 → GlobalExceptionHandler 가 409(COM_409)
        if (userMapper.countLoginId(request.getLoginId()) > 0) {
            throw new BusinessException(UserErrorCode.LOGIN_ID_DUPLICATED);
        }
        validateAssignments(request.getEmployeeId(), null, request.getDeptId(), request.getAuthorGrpIds());

        // [2] 임시 비밀번호 발급 → BCrypt 해시만 저장 (평문은 응답으로 1회 전달, 로그 금지)
        String temporaryPassword = "LOCAL".equals(request.getAuthTypeCode()) ? SecureRandomUtils.temporaryPassword(TEMPORARY_PASSWORD_LENGTH) : null;
        User user = request.toModel();
        user.setPasswordHash(temporaryPassword == null ? null : passwordEncoder.encode(temporaryPassword));
        user.markCreatedBy(loginId);
        userMapper.insertUser(user);

        // [3] 권한 부여
        if (YesNo.Y.equals(request.getUseYn()) && !request.getAuthorGrpIds().isEmpty()) {
            userMapper.insertUserAuthors(user.getUserId(), request.getAuthorGrpIds(), loginId);
        }
        log.info("[사용자] 등록 완료: userId={}, 부여 권한그룹={}건", user.getUserId(), request.getAuthorGrpIds().size());
        // [변경 2026.11.15] 사용자 변경 이력: 신규 등록 (개인정보 값은 이력 내용에 넣지 않는다)
        historyRecorder.recordUser(user.getUserId(), HistoryRecorder.ACTION_USER_REGISTER, "신규 사용자 계정 등록", null);
        // TODO:[개선안] 최초 로그인 시 비밀번호 변경 강제 플래그(컬럼 추가 = DDL 승인 필요) 또는 알림 발송 연계 검토
        return new UserCreateResponse(user.getUserId(), user.getLoginId(), temporaryPassword);
    }

    /**
     * 메소드명 : updateUser
     * 하는 일  : [3 단계] 사용자 수정. 낙관적 잠금(updated_at) → 권한 동기화 → 본인 관리자 권한 상실 방지
     * @param userId  사용자 PK
     * @param request 수정 요청 (version = 상세 조회 때 받은 값)
     * @return 사용자 PK + 새 버전값
     * @throws BusinessException USR_001 없음, USR_003 버전 충돌, USR_004·USR_005 부서·권한, USR_007 본인 잠금, COM_403
     * <pre>
     *  [사용처] UserController.updateUser (PUT /api/system/users/{userId})
     * </pre>
     */
    @Transactional // 쓰기 트랜잭션: 본인 잠금 검사에 실패하면 수정·권한 변경 모두 롤백
    public UserUpdateResponse updateUser(Long userId, UserUpdateRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        departmentMapper.lockOrganization();
        CamelHashMap existing = findUser(userId);
        validateAccount(request, userId);
        boolean self = loginId.equals(existing.getString("loginId"));
        if (self) {
            requireSelfStaysActive(request, existing);
        }
        requireSameEmployee(request, existing);
        validateAssignments(request.getEmployeeId(), userId, request.getDeptId(), request.getAuthorGrpIds());

        // [1] 계정 저장 → [2] 권한 반영 → [3] 본인 권한 확인 → [4] 이력
        saveAccount(userId, request, loginId);
        applyRoles(userId, request, loginId);
        if (self) {
            requireSelfStillAdministrator(loginId);
        }
        recordUserHistory(userId, request, existing);
        log.info("[사용자] 수정 완료: userId={}, 권한그룹={}건", userId, request.getAuthorGrpIds().size());
        return new UserUpdateResponse(userId, userMapper.selectUserVersion(userId));
    }

    /** 본인 계정은 중지하거나, 유효기간 밖으로 만들거나, 인증 방식을 바꿀 수 없다(로그인 불가 방지). */
    private void requireSelfStaysActive(UserUpdateRequest request, CamelHashMap existing) {
        LocalDate today = DateTimeUtils.today();
        boolean locksSelfOut = !YesNo.Y.equals(request.getUseYn())
                || request.getValidTo().isBefore(today)
                || request.getValidFrom().isAfter(today)
                || !request.getAuthTypeCode().equals(existing.getString("authTypeCode", "LOCAL"));
        if (locksSelfOut) {
            throw new BusinessException(UserErrorCode.SELF_LOCKOUT);
        }
    }

    /** 이미 연결된 직원은 다른 직원으로 바꿀 수 없다. */
    private void requireSameEmployee(UserUpdateRequest request, CamelHashMap existing) {
        Long employeeId = existing.getLong("employeeId");
        if (employeeId != null && !employeeId.equals(request.getEmployeeId())) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
    }

    /**
     * 낙관적 잠금: 조회 이후 다른 관리자가 수정했다면 updated_at 이 달라 0건 → 덮어쓰기 방지.
     * [주의] 같은 밀리초 안의 연속 수정은 구분하지 못한다 (version 컬럼 미사용 결정에 따른 한계)
     */
    private void saveAccount(Long userId, UserUpdateRequest request, String loginId) {
        User user = request.toModel(userId);
        user.markUpdatedBy(loginId);
        if (userMapper.updateUser(user, request.getVersion()) == 0) {
            throw new BusinessException(UserErrorCode.VERSION_CONFLICT);
        }
    }

    /** 계정 중지면 역할을 모두 회수하고, 아니면 추가·회수분만 반영해 유지되는 권한의 최초 부여 이력을 보존한다. */
    private void applyRoles(Long userId, UserUpdateRequest request, String loginId) {
        if (YesNo.N.equals(request.getUseYn())) {
            revoke(userId, loginId, "관리자 계정 중지에 따른 역할 회수");
        } else {
            syncRoles(userId, request.getAuthorGrpIds(), loginId);
        }
    }

    /**
     * 본인의 SYS_ADMIN 을 회수하면 관리할 사람이 없어질 수 있어, 변경 후 상태로 다시 확인한다(실패 시 전체 롤백).
     * [주의] MyBatis 1차 캐시: 앞의 UPDATE(saveAccount)가 세션 캐시를 비워야 변경 후 값을 읽는다. 이 호출은 저장 뒤에 둔다.
     */
    private void requireSelfStillAdministrator(String loginId) {
        if (!administratorChecker.isAdministrator(loginId)) {
            throw new BusinessException(UserErrorCode.SELF_LOCKOUT);
        }
    }

    /** 사용자 변경 이력을 남기고, 직원과 연결되지 않은 사용자의 부서 변경은 전보 발령으로도 남긴다. */
    private void recordUserHistory(Long userId, UserUpdateRequest request, CamelHashMap existing) {
        historyRecorder.recordUser(userId, HistoryRecorder.ACTION_USER_MODIFY, "소속·직급·계정 상태 정보 변경", null);
        Long fromDeptId = existing.getLong("deptId");
        // 직원 연결 사용자의 부서·직급은 직원 정보(tb_employee)에서 바뀐다
        boolean notEmployee = request.getEmployeeId() == null && existing.getLong("employeeId") == null;
        if (notEmployee && !java.util.Objects.equals(fromDeptId, request.getDeptId())) {
            historyRecorder.recordTransfer(userId, fromDeptId, request.getDeptId(), existing.getString("positionCode"), request.getPositionCode());
        }
    }

    /**
     * 메소드명 : unlockUsers
     * 하는 일  : [3 단계] 계정 잠금 일괄 해제. 계정별로 성공(해제)·제외(잠기지 않음)·실패(없음)를 돌려주고 사유를 이력에 남긴다
     * @param request  대상 사용자 PK 목록 + 사유
     * @param clientIp 요청 IP (Controller 가 WebRequestUtils 로 추출)
     * @return 계정별 결과 + 건수
     * @throws BusinessException COM_400 중복 ID, COM_403 권한 없음
     * <pre>
     *  [사용처] UserController.unlockUsers (POST /api/system/users/unlock)
     * </pre>
     */
    @Transactional // 쓰기 트랜잭션: 해제·이력 기록을 함께 반영
    public UserUnlockResponse unlockUsers(UserUnlockRequest request, String clientIp) {
        String loginId = administratorChecker.requireAdministrator();
        List<Long> userIds = request.getUserIds();
        if (ListUtils.hasDuplicates(userIds)) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }

        // [1] 대상 일괄 조회 후 요청 순서대로 분류 (없는 계정은 실패, 잠기지 않은 계정은 제외)
        Map<Long, CamelHashMap> targets = ListUtils.toMap(userMapper.selectUnlockTargets(userIds), row -> row.getLong("userId"));
        List<Item> results = new ArrayList<>(userIds.size());
        for (Long userId : userIds) {
            results.add(unlockOne(userId, targets.get(userId), loginId));
        }

        // [변경 2026.11.12] 요청 1건당 1행 → 실제 해제된 계정마다 1행 (target_id 필수 컬럼 추가)
        // [2] 개인정보 접근 이력: 누가·언제·어디서·왜 해제했는지 (실제 해제된 계정마다 1행, 대상 = 사용자 PK)
        for (Item item : results) {
            if (item.result() == ResultType.SUCCESS) {
                historyRecorder.recordUser(item.userId(), HistoryRecorder.ACTION_USER_UNLOCK, "관리자 확인 후 계정 잠금 해제", clientIp);
                recordAccessLog(loginId, String.valueOf(item.userId()), AccessAction.UNLOCK.code(),
                        LOG_PREFIX_UNLOCK + request.getReason(), clientIp);
            }
        }
        log.info("[사용자] 잠금 해제 처리: 요청={}건, 해제={}건", userIds.size(),
                results.stream().filter(item -> item.result() == ResultType.SUCCESS).count());
        return UserUnlockResponse.of(results);
    }

    /**
     * 메소드명 : exportUsers
     * 하는 일  : [3 단계] 검색 조건의 사용자 목록을 마스킹해 xlsx 로 만든다. 건수 제한 → 조회 → 이력 기록 → 엑셀 생성
     * @param request  검색 조건 + 다운로드 사유
     * @param clientIp 요청 IP
     * @return 파일명 + xlsx 바이트
     * @throws BusinessException USR_006 건수 초과, COM_403 권한 없음
     * <pre>
     *  [사용처] UserController.exportUsers (POST /api/system/users/export)
     * </pre>
     */
    @Transactional // 쓰기 트랜잭션: 엑셀 생성이 실패하면 다운로드 이력도 롤백 (실제 다운로드된 것만 기록)
    public ExportFile exportUsers(UserExportRequest request, String clientIp) {
        String loginId = administratorChecker.requireAdministrator();

        // [1] 건수 제한: 대량 다운로드는 서버 메모리·개인정보 유출 위험이 크다
        long totalCount = userMapper.countUserList(request);
        if (totalCount > EXPORT_MAX_ROWS) {
            throw new BusinessException(UserErrorCode.EXPORT_LIMIT_EXCEEDED);
        }
        List<CamelHashMap> rows = userMapper.selectUserExportList(request);

        // [2] 개인정보 접근 이력 (다운로드 사유 필수)
        recordAccessLog(loginId, LogRecorder.TARGET_LIST, AccessAction.EXPORT.code(),
                LOG_PREFIX_EXPORT + rows.size() + "건 - " + request.getDownloadReason(), clientIp);

        // [3] 엑셀 생성 (성명·이메일·휴대전화 마스킹)
        log.info("[사용자] 엑셀 내보내기: {}건", rows.size());
        return ExcelUtils.toTimestampedExportFile(EXPORT_FILE_PREFIX, EXPORT_SHEET_NAME, exportColumns(), rows);
    }

    /** 잠금 해제 1건 처리 → 결과 항목. */
    private Item unlockOne(Long userId, CamelHashMap target, String loginId) {
        if (target == null) {
            return new Item(userId, ResultType.FAILED, Reason.USER_NOT_FOUND);
        }
        if (!YesNo.Y.equals(target.getString("lockYn"))) {
            return new Item(userId, ResultType.SKIPPED, Reason.NOT_LOCKED);
        }
        // 0건 = 조회 직후 다른 관리자가 먼저 해제함 → 제외로 분류
        if (userMapper.unlockUser(userId, STATUS_LOCKED, STATUS_ACTIVE, loginId) == 0) {
            return new Item(userId, ResultType.SKIPPED, Reason.NOT_LOCKED);
        }
        return new Item(userId, ResultType.SUCCESS, Reason.UNLOCKED);
    }

    private void validateAccount(com.ruda.wcp.module.system.user.dto.request.UserBaseRequest request, Long exclude) {
        if (!request.isAccountPeriodValid()) throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        if (request.getEmployeeId() == null && userMapper.countExternalNo(request.getExternalNo(), exclude) > 0)
            throw new BusinessException(UserErrorCode.MANAGEMENT_NUMBER_DUPLICATED);
    }

    private void revoke(long id, String actor, String reason) {
        userMapper.auditRevocations(id, actor, reason);
        userMapper.revokeAll(id);
    }

    public com.ruda.wcp.module.system.user.dto.response.UserWorkspace.Summary summary() {
        return summary(new UserSearchRequest());
    }

    /** 상태 카드는 상태 필터를 제외한 부서·계정유형·검색어 범위의 분포를 보여 준다. */
    public com.ruda.wcp.module.system.user.dto.response.UserWorkspace.Summary summary(UserSearchRequest condition) {
        administratorChecker.requireAdministrator();
        UserSearchRequest summaryCondition = new UserSearchRequest();
        summaryCondition.setDeptId(condition.getDeptId());
        summaryCondition.setAccountType(condition.getAccountType());
        summaryCondition.setKeyword(condition.getKeyword());
        var row = userMapper.summary(summaryCondition);
        return new com.ruda.wcp.module.system.user.dto.response.UserWorkspace.Summary(row.getLong("totalCount",0L),row.getLong("normalCount",0L),row.getLong("lockedCount",0L),row.getLong("inactiveCount",0L));
    }

    public AvailabilityResponse managementNumber(String number, Long exclude) {
        administratorChecker.requireAdministrator();
        return new AvailabilityResponse(number, userMapper.countExternalNo(number, exclude) == 0);
    }

    public AvailabilityResponse staffNumber(String number, Long exclude) {
        administratorChecker.requireAdministrator();
        return new AvailabilityResponse(number, userMapper.availableStaffNumber(number, exclude) > 0);
    }

    @Transactional
    public UserCreateResponse resetPassword(long id, com.ruda.wcp.module.system.user.dto.request.UserSecurityAction action, String ip) {
        String actor = administratorChecker.requireAdministrator();
        var row = findUser(id);
        if (!"LOCAL".equals(row.getString("authTypeCode"))) throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        String temporary = SecureRandomUtils.temporaryPassword(TEMPORARY_PASSWORD_LENGTH);
        if (userMapper.resetPassword(id,passwordEncoder.encode(temporary),action.version(),actor) != 1) throw new BusinessException(UserErrorCode.VERSION_CONFLICT);
        historyRecorder.recordUser(id, HistoryRecorder.ACTION_USER_MODIFY, "관리자 임시 비밀번호 발급 및 기존 세션 회수", ip);
        recordAccessLog(actor,String.valueOf(id),AccessAction.UPDATE.code(),"비밀번호 초기화 - " + action.reason(),ip);
        return new UserCreateResponse(id,row.getString("loginId"),temporary);
    }

    @Transactional
    public void disable(long id, com.ruda.wcp.module.system.user.dto.request.UserSecurityAction action, String ip) {
        String actor = administratorChecker.requireAdministrator();
        var row = findUser(id);
        if (actor.equals(row.getString("loginId"))) throw new BusinessException(UserErrorCode.SELF_LOCKOUT);
        if (userMapper.disable(id, action.version(), actor) != 1) throw new BusinessException(UserErrorCode.VERSION_CONFLICT);
        revoke(id,actor,action.reason());
        historyRecorder.recordUser(id,HistoryRecorder.ACTION_USER_MODIFY,"계정 중지·역할 전부 회수·기존 세션 회수",ip);
        recordAccessLog(actor,String.valueOf(id),AccessAction.UPDATE.code(),"계정 중지 - " + action.reason(),ip);
    }

    public com.ruda.wcp.module.system.user.dto.response.UserWorkspace.Activity activity(long id) {
        administratorChecker.requireAdministrator(); findUser(id);
        return new com.ruda.wcp.module.system.user.dto.response.UserWorkspace.Activity(
            userMapper.recentLogins(id).stream().map(r -> new com.ruda.wcp.module.system.user.dto.response.UserWorkspace.Event(r.getString("loginTypeCode"),r.getString("resultCode"),r.getLocalDateTime("createdAt"))).toList(),
            userMapper.recentChanges(id).stream().map(r -> new com.ruda.wcp.module.system.user.dto.response.UserWorkspace.Event(r.getString("actionCode"),"",r.getLocalDateTime("createdAt"))).toList(),
            userMapper.concurrentPosts(id).stream().map(r -> new com.ruda.wcp.module.system.user.dto.response.UserWorkspace.Concurrent(r.getString("deptNm"),r.getString("dutyCode"),r.getLocalDate("startDate"),r.getLocalDate("endDate"))).toList());
    }

    /**
     * 메소드명 : syncRoles
     * 하는 일  : 요청 권한그룹 목록과 저장된 목록을 비교해 추가분만 INSERT, 빠진 것만 DELETE (공통 ListUtils.diff)
     * @param userId       사용자 PK
     * @param authorGrpIds 요청 권한그룹 목록
     * @param loginId      감사 컬럼용 로그인 ID
     */
    private void syncRoles(Long userId, List<Long> authorGrpIds, String loginId) {
        ListUtils.Diff<Long> diff = ListUtils.diff(
                userMapper.selectUserAuthorGrpIds(userId), authorGrpIds, Function.identity());
        if (!diff.removed().isEmpty()) {
            userMapper.deleteUserAuthors(userId, diff.removed());
        }
        if (!diff.added().isEmpty()) {
            userMapper.insertUserAuthors(userId, diff.added(), loginId);
        }
    }

    /** 직원은 사용 중이고 다른 계정에 연결되지 않아야 하며, 직원 아닌 사용자의 부서는 사용 중이어야 하고, 권한그룹은 중복 없이 모두 사용 중이어야 한다. */
    private void validateAssignments(Long employeeId, Long excludeUserId, Long deptId, List<Long> authorGrpIds) {
        if (employeeId != null) {
            if (userMapper.countActiveEmployee(employeeId) == 0) {
                throw new BusinessException(UserErrorCode.EMPLOYEE_NOT_AVAILABLE);
            }
            if (userMapper.countUserByEmployee(employeeId, excludeUserId) > 0) {
                throw new BusinessException(UserErrorCode.EMPLOYEE_ALREADY_LINKED);
            }
        }
        // [변경 2026.11.12] 부서 사용 여부 SQL 을 DepartmentMapper 로 단일화 (UserMapper 중복 SQL 제거)
        // 직원 연결 사용자는 부서를 직원 정보에서 읽으므로 요청 부서는 직원 아닌 사용자일 때만 검증한다
        if (employeeId == null && deptId != null && departmentMapper.countActiveDepartment(deptId) == 0) {
            throw new BusinessException(UserErrorCode.DEPARTMENT_NOT_AVAILABLE);
        }
        if (ListUtils.hasDuplicates(authorGrpIds)) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        if (!authorGrpIds.isEmpty() && userMapper.countActiveRoles(authorGrpIds) != authorGrpIds.size()) {
            throw new BusinessException(UserErrorCode.ROLE_NOT_AVAILABLE);
        }
    }

    // [변경 2026.11.12] 접근 이력 기록을 공통 LogRecorder.recordPersonalDataAccess 로 이동 (다른 업무도 같은 방식으로 기록)
    /** 개인정보 접근 이력 기록 (대상 유형 USER 고정). 실패하면 LogRecorder 가 COM_403 으로 처리를 막는다. */
    private void recordAccessLog(String loginId, String targetId, String actionCode, String purposeDesc, String clientIp) {
        logRecorder.recordPersonalDataAccess(loginId, LOG_TARGET_TYPE, targetId, actionCode, purposeDesc, clientIp);
    }

    /** PK 로 사용자 상세 조회, 없으면 USR_001. */
    private CamelHashMap findUser(Long userId) {
        return userMapper.selectUserDetail(userId)
                .orElseThrow(() -> new BusinessException(UserErrorCode.USER_NOT_FOUND));
    }

    /** 엑셀 컬럼 정의 (개인정보는 공통 MaskingUtils 로 마스킹). */
    private static List<ExcelColumn<CamelHashMap>> exportColumns() {
        return List.of(
                new ExcelColumn<>("로그인 ID", row -> row.getString("loginId")),
                new ExcelColumn<>("사용자명", row -> MaskingUtils.maskName(row.getString("userNm"))),
                new ExcelColumn<>("부서", row -> row.getString("deptNm")),
                new ExcelColumn<>("직급", row -> row.getString("positionNm")),
                new ExcelColumn<>("직책", row -> row.getString("dutyNm")),
                new ExcelColumn<>("이메일", row -> MaskingUtils.maskEmail(row.getString("email"))),
                new ExcelColumn<>("휴대전화", row -> MaskingUtils.maskPhone(row.getString("mobileNo"))),
                new ExcelColumn<>("계정 상태", row -> row.getString("statusNm")),
                new ExcelColumn<>("잠금 여부", row -> row.getString("lockYn")),
                new ExcelColumn<>("사용 여부", row -> row.getString("useYn")),
                new ExcelColumn<>("최종 로그인", row -> row.getLocalDateTime("lastLoginAt")),
                new ExcelColumn<>("최종 변경", row -> row.getLocalDateTime("updatedAt")),
                new ExcelColumn<>("계정 유형", row -> row.getLong("employeeId") == null ? "외부·협력사" : "정직원·인사정보 연결"),
                new ExcelColumn<>("사번 / 관리번호", row -> row.getLong("employeeId") == null ? row.getString("externalNo") : row.getString("employeeNo")),
                new ExcelColumn<>("유효 시작일", row -> row.getLocalDate("validFrom")),
                new ExcelColumn<>("계정 만료일", row -> row.getLocalDate("validTo")));
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : 사용자 목록·상세·ID 확인, 등록(임시 비밀번호)·수정(낙관적 잠금·권한 동기화), 잠금 일괄 해제, 마스킹 엑셀.
 * - 데이터 흐름 : 요청 → Controller(@Valid, IP 추출) → AdministratorChecker → 업무 검증 → UserMapper → DB → 응답 DTO / xlsx.
 * - 재사용 공통 모듈 : AdministratorChecker, PageResponse, BusinessException·CommonErrorCode, BaseAuditModel(mark*),
 *                      ListUtils(hasDuplicates·toMap·diff), SecureRandomUtils, PasswordEncoder, ExcelUtils, MaskingUtils, DateTimeUtils, YesNo
 * - 개선 포인트 : 상태 코드(ACTIVE/LOCKED)는 공통코드 enum 화 검토, 직급·직책 코드의 공통코드 존재 검증(코드 그룹 확정 후) 추가.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 비밀번호 저장 : 평문·복호화 가능한 값을 저장하지 않는다. BCrypt 는 솔트를 자동으로 섞고 일부러 느리게 계산해 무차별 대입을 어렵게 한다.
 * 2) 낙관적 잠금 : 수정 SQL 의 WHERE 에 "내가 읽은 버전"을 넣는다. 그사이 누군가 바꿨다면 0건이 수정되고, 이를 충돌로 알려 준다.
 * ============================================================================
 */
