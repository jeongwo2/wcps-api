package com.ruda.wcp.module.access.userrole.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.api.ExportFile;
import com.ruda.wcp.global.excel.ExcelUtils;
import com.ruda.wcp.global.excel.ExcelUtils.ExcelColumn;
import com.ruda.wcp.global.util.ListUtils;
import com.ruda.wcp.global.util.StringUtils;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.access.userrole.UserAuthorityErrorCode;
import com.ruda.wcp.module.access.userrole.dto.request.AuthorityAction;
import com.ruda.wcp.module.access.userrole.dto.request.UserAuthorityCopyRequest;
import com.ruda.wcp.module.access.userrole.dto.request.UserAuthorityExportRequest;
import com.ruda.wcp.module.access.userrole.dto.request.UserAuthorityHistorySearchRequest;
import com.ruda.wcp.module.access.userrole.dto.request.RoleUserAssignmentRequest;
import com.ruda.wcp.module.access.userrole.dto.request.UserAuthoritySaveRequest;
import com.ruda.wcp.module.access.userrole.dto.request.UserAuthoritySaveRequest.Change;
import com.ruda.wcp.module.access.userrole.dto.response.SystemRoleGroupResponse;
import com.ruda.wcp.module.access.userrole.dto.response.UserAuthorityCopyResultResponse;
import com.ruda.wcp.module.access.userrole.dto.response.UserAuthorityDetailResponse;
import com.ruda.wcp.module.access.userrole.dto.response.UserAuthorityHistoryResponse;
import com.ruda.wcp.module.access.userrole.dto.response.UserAuthoritySaveResultResponse;
import com.ruda.wcp.module.access.userrole.dto.response.RoleUserAssignmentResultResponse;
import com.ruda.wcp.module.access.userrole.mapper.UserAuthorityMapper;
import com.ruda.wcp.module.access.userrole.model.UserAuthority;
import com.ruda.wcp.module.access.userrole.model.UserAuthorityHistory;
import com.ruda.wcp.global.security.AdministratorChecker;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.userrole.service.UserAuthorityService
 * 프로그램 목적: 사용자 1명의 시스템 권한(tb_user_author)을 조회·일괄변경(부여/기간변경/회수)·복사·엑셀·이력 조회한다.
 *  - 업무 설명: 저장은 변경 목록을 한 트랜잭션으로 처리하고, 변경 1건마다 이력(tb_user_author_his)을 남긴다.
 *               동시성은 '행별 updated_at 낙관적 잠금'으로, 기간변경·회수는 각 변경의 version 으로 확인한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 권한 상세·시스템별 권한그룹(부여 여부)  2) 일괄 저장(검증→적용→이력)  3) 부서원 권한 복사  4) 엑셀  5) 변경 이력
 * 코딩 순서 : ① 관리자 확인 → ② 사용자·시스템·권한그룹·기간·중복 검증 → ③ 권한 적용 → ④ 이력 저장 → ⑤ 결과 반환
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성 (권한별 사원)
 * ============================================================================
 */
@Service // 업무 로직 Bean 등록
@Slf4j
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본 읽기 전용 (변경 메서드만 쓰기 허용)
public class UserAuthorityService {

    private static final String EXPORT_SHEET_NAME = "사용자 권한";
    private static final String EXPORT_FILE_PREFIX = "사용자권한_";
    private static final String COPY_REASON_PREFIX = "부서원 권한 복사 (원본 사용자 ";

    private final UserAuthorityMapper userAuthorityMapper;
    private final AdministratorChecker administratorChecker;

    /**
     * 메소드명 : getAuthorities
     * 하는 일  : [1 단계] 사용자 기본 정보 + 부여된 시스템 권한 목록 (sysId 가 있으면 해당 시스템만)
     * @throws BusinessException COM_404 사용자 없음, COM_403
     */
    public UserAuthorityDetailResponse getAuthorities(Long userId, Long sysId) {
        administratorChecker.requireAdministrator();
        CamelHashMap userRow = findUser(userId);
        List<CamelHashMap> authorities = userAuthorityMapper.selectUserAuthorities(userId, sysId);
        return UserAuthorityDetailResponse.of(userRow, authorities);
    }

    /**
     * 메소드명 : getSystemRoleGroups
     * 하는 일  : [1 단계] 특정 시스템의 사용 중 권한그룹과 대상 사용자 부여 여부
     * @throws BusinessException COM_404 사용자 없음, COM_403
     */
    public List<SystemRoleGroupResponse> getSystemRoleGroups(Long sysId, Long userId) {
        administratorChecker.requireAdministrator();
        findUser(userId); // 대상 사용자 확인
        return userAuthorityMapper.selectSystemRoleGroups(sysId, userId).stream()
                .map(SystemRoleGroupResponse::from)
                .toList();
    }

    /**
     * 메소드명 : saveAuthorities
     * 하는 일  : [3 단계] 사용자 권한 변경 목록을 한 트랜잭션으로 처리(부여/기간변경/회수)하고 이력을 남긴다
     * @param userId  대상 사용자 PK
     * @param request 변경 사유 + 변경 목록
     * @return 변경 건수(부여·기간변경·회수) + 저장 후 최신 버전
     * @throws BusinessException COM_404 대상/매핑 없음, COM_409 버전 충돌, UAU_001~005, COM_403
     * <pre>
     *  [사용처] UserAuthorityController.saveAuthorities (PUT /api/access/users/{userId}/authorities)
     * </pre>
     */
    @Transactional // 쓰기 트랜잭션: 권한 변경과 이력 저장을 하나로 처리 (일부 실패 시 전부 롤백)
    public UserAuthoritySaveResultResponse saveAuthorities(Long userId, UserAuthoritySaveRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        findUser(userId); // 대상 사용자 확인

        int granted = 0;
        int updated = 0;
        int revoked = 0;
        List<UserAuthorityHistory> histories = new ArrayList<>();

        for (Change change : request.getChanges()) {
            switch (change.getAction()) {
                case GRANT -> {
                    histories.add(applyGrant(userId, change, request.getRequestReason(), loginId));
                    granted++;
                }
                case UPDATE_PERIOD -> {
                    histories.add(applyUpdatePeriod(userId, change, request.getRequestReason(), loginId));
                    updated++;
                }
                case REVOKE -> {
                    histories.add(applyRevoke(userId, change, request.getRequestReason(), loginId));
                    revoked++;
                }
                default -> throw new BusinessException(UserAuthorityErrorCode.INVALID_CHANGE_REQUEST);
            }
        }
        if (!histories.isEmpty()) {
            userAuthorityMapper.insertHistories(histories);
        }
        log.info("[사용자권한] 저장 완료: userId={}, 부여={}, 기간변경={}, 회수={}", userId, granted, updated, revoked);
        return new UserAuthoritySaveResultResponse(userId, granted, updated, revoked,
                userAuthorityMapper.selectMaxVersion(userId));
    }

    /**
     * 메소드명 : updateRoleUsers
     * 하는 일  : [3 단계] 하나의 권한그룹에 선택 사용자를 일괄 등록·회수하고 사용자별 이력을 남긴다.
     * @param authorGrpId 대상 권한그룹 PK
     * @param request 추가·회수 사용자와 변경 사유
     * @return 처리 건수
     * @throws BusinessException 권한그룹·사용자 없음, 중복·잘못된 요청, 동시 변경, 관리자 권한 없음
     */
    @Transactional
    public RoleUserAssignmentResultResponse updateRoleUsers(Long authorGrpId, RoleUserAssignmentRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        CamelHashMap role = userAuthorityMapper.selectRoleGroup(authorGrpId)
                .orElseThrow(() -> new BusinessException(CommonErrorCode.NOT_FOUND));
        Long sysId = role.getLong("sysId");

        List<Long> addUserIds = request.getAddUserIds();
        List<Long> removeUserIds = request.getRemoveUserIds();
        validateRoleUserRequest(role, sysId, addUserIds, removeUserIds);

        List<UserAuthorityHistory> histories = new ArrayList<>();
        for (Long userId : addUserIds) {
            histories.add(grantRoleToUser(userId, sysId, authorGrpId, request.getRequestReason(), loginId));
        }
        for (Long userId : removeUserIds) {
            histories.add(revokeRoleFromUser(userId, sysId, authorGrpId, request.getRequestReason(), loginId));
        }

        userAuthorityMapper.insertHistories(histories);
        log.info("[사용자권한] 권한그룹 사용자 변경: authorGrpId={}, 추가={}건, 제거={}건", authorGrpId, addUserIds.size(),
                removeUserIds.size());
        return new RoleUserAssignmentResultResponse(authorGrpId, addUserIds.size(), removeUserIds.size());
    }

    /** 권한그룹 사용자 일괄 변경 요청 검증: 중복·충돌 → 권한그룹 사용 여부 → 시스템 사용 여부 (추가 대상이 있을 때만). */
    private void validateRoleUserRequest(CamelHashMap role, Long sysId, List<Long> addUserIds,
            List<Long> removeUserIds) {
        if (ListUtils.hasDuplicates(addUserIds) || ListUtils.hasDuplicates(removeUserIds)
                || addUserIds.stream().anyMatch(removeUserIds::contains)) {
            throw new BusinessException(UserAuthorityErrorCode.INVALID_CHANGE_REQUEST);
        }
        if (!addUserIds.isEmpty() && !YesNo.Y.equals(role.getString("useYn"))) {
            throw new BusinessException(UserAuthorityErrorCode.ROLE_GROUP_NOT_AVAILABLE);
        }
        if (!addUserIds.isEmpty() && userAuthorityMapper.countActiveSystem(sysId) == 0) {
            throw new BusinessException(UserAuthorityErrorCode.SYSTEM_NOT_AVAILABLE);
        }
    }

    /** 권한그룹 일괄 등록의 사용자 1명 처리: 사용자·권한그룹 유효성, 중복 검사 후 부여(기간 없음). */
    private UserAuthorityHistory grantRoleToUser(Long userId, Long sysId, Long authorGrpId, String reason,
            String loginId) {
        findUser(userId);
        if (userAuthorityMapper.countActiveUser(userId) == 0) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND);
        }
        if (userAuthorityMapper.countActiveRoleGroupInSystem(sysId, authorGrpId) == 0) {
            throw new BusinessException(UserAuthorityErrorCode.ROLE_GROUP_NOT_AVAILABLE);
        }
        if (userAuthorityMapper.countDuplicateAuthority(userId, sysId, authorGrpId) > 0) {
            throw new BusinessException(UserAuthorityErrorCode.AUTHORITY_ALREADY_GRANTED);
        }
        UserAuthority mapping = insertMapping(userId, sysId, authorGrpId, null, null, loginId);
        return UserAuthorityHistory.of(AuthorityAction.GRANT, userId, sysId, authorGrpId,
                mapping.getUserAuthorId(), null, null, null, null, reason, loginId);
    }

    /** 권한그룹 일괄 회수의 사용자 1명 처리: 부여 매핑 조회 후 낙관적 잠금으로 삭제(0건이면 409). */
    private UserAuthorityHistory revokeRoleFromUser(Long userId, Long sysId, Long authorGrpId, String reason,
            String loginId) {
        findUser(userId);
        CamelHashMap mapping = userAuthorityMapper.selectUserAuthorities(userId, sysId).stream()
                .filter(item -> authorGrpId.equals(item.getLong("authorGrpId")))
                .findFirst()
                .orElseThrow(() -> new BusinessException(UserAuthorityErrorCode.INVALID_CHANGE_REQUEST));
        Long userAuthorId = mapping.getLong("userAuthorId");
        LocalDateTime version = mapping.getLocalDateTime("updatedAt");
        if (userAuthorityMapper.deleteUserAuthority(userAuthorId, version) == 0) {
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        return UserAuthorityHistory.of(AuthorityAction.REVOKE, userId, sysId, authorGrpId,
                userAuthorId, null, null, mapping.getLocalDate("validFrom"), mapping.getLocalDate("validTo"),
                reason, loginId);
    }

    /** 사용자 권한 매핑 INSERT 공통 (감사 컬럼 세팅 포함). 생성된 PK 는 반환 모델에 채워진다. */
    private UserAuthority insertMapping(Long userId, Long sysId, Long authorGrpId, LocalDate validFrom,
            LocalDate validTo, String loginId) {
        UserAuthority mapping = new UserAuthority();
        mapping.setUserId(userId);
        mapping.setSysId(sysId);
        mapping.setAuthorGrpId(authorGrpId);
        mapping.setValidFrom(validFrom);
        mapping.setValidTo(validTo);
        mapping.markCreatedBy(loginId);
        userAuthorityMapper.insertUserAuthority(mapping);
        return mapping;
    }

    /** GRANT: 새 권한그룹 부여. 시스템·권한그룹 유효성 → 기간 → 중복 검사 후 등록. */
    private UserAuthorityHistory applyGrant(Long userId, Change change, String reason, String loginId) {
        if (change.getSysId() == null || change.getAuthorGrpId() == null) {
            throw new BusinessException(UserAuthorityErrorCode.INVALID_CHANGE_REQUEST);
        }
        validatePeriod(change.getValidFrom(), change.getValidTo());
        if (userAuthorityMapper.countActiveSystem(change.getSysId()) == 0) {
            throw new BusinessException(UserAuthorityErrorCode.SYSTEM_NOT_AVAILABLE);
        }
        if (userAuthorityMapper.countActiveRoleGroupInSystem(change.getSysId(), change.getAuthorGrpId()) == 0) {
            throw new BusinessException(UserAuthorityErrorCode.ROLE_GROUP_NOT_AVAILABLE);
        }
        if (userAuthorityMapper.countDuplicateAuthority(userId, change.getSysId(), change.getAuthorGrpId()) > 0) {
            throw new BusinessException(UserAuthorityErrorCode.AUTHORITY_ALREADY_GRANTED);
        }
        UserAuthority mapping = insertMapping(userId, change.getSysId(), change.getAuthorGrpId(),
                change.getValidFrom(), change.getValidTo(), loginId);
        return UserAuthorityHistory.of(AuthorityAction.GRANT, userId, change.getSysId(), change.getAuthorGrpId(),
                mapping.getUserAuthorId(), change.getValidFrom(), change.getValidTo(), null, null, reason, loginId);
    }

    /** UPDATE_PERIOD: 기존 부여의 유효기간 변경 (대상 소유·기간 검증, 낙관적 잠금). */
    private UserAuthorityHistory applyUpdatePeriod(Long userId, Change change, String reason, String loginId) {
        CamelHashMap existing = requireOwnedMapping(userId, change);
        validatePeriod(change.getValidFrom(), change.getValidTo());
        if (userAuthorityMapper.updateUserAuthorityPeriod(change.getUserAuthorId(), change.getValidFrom(),
                change.getValidTo(), loginId, change.getVersion()) == 0) {
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        return UserAuthorityHistory.of(AuthorityAction.UPDATE_PERIOD, userId, existing.getLong("sysId"),
                existing.getLong("authorGrpId"), change.getUserAuthorId(), change.getValidFrom(), change.getValidTo(),
                existing.getLocalDate("validFrom"), existing.getLocalDate("validTo"), reason, loginId);
    }

    /** REVOKE: 기존 부여 회수(삭제) (대상 소유 검증, 낙관적 잠금). */
    private UserAuthorityHistory applyRevoke(Long userId, Change change, String reason, String loginId) {
        CamelHashMap existing = requireOwnedMapping(userId, change);
        if (userAuthorityMapper.deleteUserAuthority(change.getUserAuthorId(), change.getVersion()) == 0) {
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        return UserAuthorityHistory.of(AuthorityAction.REVOKE, userId, existing.getLong("sysId"),
                existing.getLong("authorGrpId"), change.getUserAuthorId(), null, null,
                existing.getLocalDate("validFrom"), existing.getLocalDate("validTo"), reason, loginId);
    }

    /**
     * 메소드명 : copyAuthorities
     * 하는 일  : [3 단계] 원본 사용자의 선택 권한을 대상 사용자들에게 복사 (중복 건너뜀, 유효하지 않으면 실패로 집계)
     * @return 성공·중복·실패 건수
     * @throws BusinessException COM_404 원본 사용자 없음, COM_403
     */
    @Transactional // 쓰기 트랜잭션: 복사와 이력 저장을 하나로 처리
    public UserAuthorityCopyResultResponse copyAuthorities(UserAuthorityCopyRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        CamelHashMap sourceUser = findUser(request.getSourceUserId()); // 원본 사용자 확인
        requireSameDepartment(sourceUser.getLong("deptId"), request.getTargetUserIds());

        // 원본이 실제 소유한 권한만 복사 대상으로 삼는다 (임의 매핑 ID 복사 차단)
        List<CamelHashMap> sources = userAuthorityMapper.selectAuthoritiesByIds(
                request.getSourceUserId(), request.getAuthorityIds());
        String reason = COPY_REASON_PREFIX + request.getSourceUserId() + ")";

        int success = 0;
        int duplicate = 0;
        // 요청한 권한 ID 중 원본이 소유하지 않은 것은 대상 수만큼 실패로 집계
        int failed = (request.getAuthorityIds().size() - sources.size()) * request.getTargetUserIds().size();
        List<UserAuthorityHistory> histories = new ArrayList<>();

        for (Long targetUserId : request.getTargetUserIds()) {
            boolean targetUsable = userAuthorityMapper.countActiveUser(targetUserId) > 0;
            for (CamelHashMap source : sources) {
                switch (copyOne(targetUserId, targetUsable, source, reason, loginId, histories)) {
                    case SUCCESS -> success++;
                    case DUPLICATE -> duplicate++;
                    case FAILED -> failed++;
                }
            }
        }
        if (!histories.isEmpty()) {
            userAuthorityMapper.insertHistories(histories);
        }
        log.info("[사용자권한] 복사 완료: 원본 userId={}, 성공={}, 중복={}, 실패={}", request.getSourceUserId(), success, duplicate,
                failed);
        return new UserAuthorityCopyResultResponse(success, duplicate, failed);
    }

    /** 복사 1건의 결과. */
    private enum CopyOutcome { SUCCESS, DUPLICATE, FAILED }

    /** 대상 사용자 1명에게 권한 1건을 복사한다. 성공하면 histories 에 이력을 담는다. */
    private CopyOutcome copyOne(Long targetUserId, boolean targetUsable, CamelHashMap source, String reason,
            String loginId, List<UserAuthorityHistory> histories) {
        Long sysId = source.getLong("sysId");
        Long authorGrpId = source.getLong("authorGrpId");
        if (!targetUsable || userAuthorityMapper.countActiveRoleGroupInSystem(sysId, authorGrpId) == 0) {
            return CopyOutcome.FAILED; // 중지된 사용자이거나 사용할 수 없는 역할
        }
        if (userAuthorityMapper.countDuplicateAuthority(targetUserId, sysId, authorGrpId) > 0) {
            return CopyOutcome.DUPLICATE;
        }
        UserAuthority mapping = insertMapping(targetUserId, sysId, authorGrpId,
                source.getLocalDate("validFrom"), source.getLocalDate("validTo"), loginId);
        histories.add(UserAuthorityHistory.of(AuthorityAction.GRANT, targetUserId, sysId, authorGrpId,
                mapping.getUserAuthorId(), mapping.getValidFrom(), mapping.getValidTo(), null, null, reason, loginId));
        return CopyOutcome.SUCCESS;
    }

    /** 부서원 복사 전제: 원본 부서가 있고 모든 대상 사용자가 같은 부서여야 한다(아니면 INVALID_CHANGE_REQUEST). */
    private void requireSameDepartment(Long sourceDeptId, List<Long> targetUserIds) {
        if (sourceDeptId == null) {
            throw new BusinessException(UserAuthorityErrorCode.INVALID_CHANGE_REQUEST);
        }
        for (Long targetUserId : targetUserIds) {
            if (!sourceDeptId.equals(findUser(targetUserId).getLong("deptId"))) {
                throw new BusinessException(UserAuthorityErrorCode.INVALID_CHANGE_REQUEST);
            }
        }
    }

    /**
     * 메소드명 : getHistory
     * 하는 일  : [2 단계] 사용자 권한 변경 이력 (기간 필터 + 페이징, 최신순)
     * @throws BusinessException COM_404 사용자 없음, UAU_002 기간 역전, COM_403
     */
    public PageResponse<UserAuthorityHistoryResponse> getHistory(Long userId, UserAuthorityHistorySearchRequest cond) {
        administratorChecker.requireAdministrator();
        findUser(userId);
        validatePeriod(cond.getFromDate(), cond.getToDate());
        long totalCount = userAuthorityMapper.countHistory(userId, cond);
        List<UserAuthorityHistoryResponse> content = totalCount == 0 ? List.of()
                : userAuthorityMapper.selectHistory(userId, cond).stream()
                        .map(UserAuthorityHistoryResponse::from).toList();
        return PageResponse.of(content, totalCount, cond);
    }

    /**
     * 메소드명 : exportAuthorities
     * 하는 일  : [2 단계] 선택 사용자 또는 검색 조건의 사용자 권한을 xlsx 로 만든다
     * @throws BusinessException COM_403
     */
    public ExportFile exportAuthorities(UserAuthorityExportRequest request) {
        administratorChecker.requireAdministrator();
        List<CamelHashMap> rows = userAuthorityMapper.selectAuthorityExportList(request);
        return ExcelUtils.toTimestampedExportFile(EXPORT_FILE_PREFIX, EXPORT_SHEET_NAME, exportColumns(), rows);
    }

    /** UPDATE_PERIOD·REVOKE 공통: 대상 매핑이 존재하고 요청 사용자 소유이며 version 이 있는지 확인. */
    private CamelHashMap requireOwnedMapping(Long userId, Change change) {
        if (change.getUserAuthorId() == null || change.getVersion() == null) {
            throw new BusinessException(UserAuthorityErrorCode.INVALID_CHANGE_REQUEST);
        }
        CamelHashMap existing = userAuthorityMapper.selectUserAuthority(change.getUserAuthorId())
                .orElseThrow(() -> new BusinessException(CommonErrorCode.NOT_FOUND));
        // 다른 사용자의 매핑을 경로 userId 로 변경하려는 시도 차단
        if (!userId.equals(existing.getLong("userId"))) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND);
        }
        return existing;
    }

    /** 유효기간 역전 검증 (둘 다 있을 때 종료일이 시작일보다 빠르면 오류). */
    private void validatePeriod(LocalDate from, LocalDate to) {
        if (from != null && to != null && to.isBefore(from)) {
            throw new BusinessException(UserAuthorityErrorCode.INVALID_VALID_PERIOD);
        }
    }

    /** 사용자 헤더 조회, 없으면 COM_404. */
    private CamelHashMap findUser(Long userId) {
        return userAuthorityMapper.selectUserHeader(userId)
                .orElseThrow(() -> new BusinessException(CommonErrorCode.NOT_FOUND));
    }

    /** 엑셀 컬럼 정의. 날짜는 문자열로 변환해 수식/형식 문제를 피한다. */
    private static List<ExcelColumn<CamelHashMap>> exportColumns() {
        return List.of(
                new ExcelColumn<>("로그인 ID", row -> row.getString("loginId")),
                new ExcelColumn<>("사용자명", row -> row.getString("userNm")),
                new ExcelColumn<>("부서", row -> row.getString("deptNm")),
                new ExcelColumn<>("시스템 코드", row -> row.getString("sysCode")),
                new ExcelColumn<>("시스템명", row -> row.getString("sysNm")),
                new ExcelColumn<>("권한그룹 코드", row -> row.getString("authorGrpCode")),
                new ExcelColumn<>("권한그룹명", row -> row.getString("authorGrpNm")),
                new ExcelColumn<>("유효 시작일", row -> StringUtils.nvl(row.getLocalDate("validFrom"), "")),
                new ExcelColumn<>("유효 종료일", row -> StringUtils.nvl(row.getLocalDate("validTo"), "")));
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : 사용자 권한 상세·시스템별 권한그룹·일괄 저장(부여/기간변경/회수)·부서원 복사·엑셀·변경 이력.
 * - 의존 방향 : access.userrole → global·shared 만 (자체 Mapper 로 tb_user/tb_sys/tb_author_grp 를 조회, 타 모듈 Service 미참조).
 * - 데이터 흐름 : 요청 → Controller(@Valid) → AdministratorChecker → 검증(사용자·시스템·권한그룹·기간·중복) → 매핑 변경 → 이력 저장 → 결과.
 * - 재사용 공통 모듈 : AdministratorChecker, PageResponse, CamelHashMap, ExcelUtils, DateTimeUtils, CommonErrorCode(404/409).
 * - 보안[주의]: 모든 기능이 서버에서 관리자 권한 재확인. 기간변경·회수는 경로 userId 소유 매핑만 허용(타 사용자 매핑 변경 차단).
 * - 동시성 : 기간변경·회수는 updated_at(version) 일치 시에만 반영(0건이면 409). 변경 전체는 한 트랜잭션이라 일부 실패 시 전부 롤백.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 행별 낙관적 잠금 : 화면이 받은 version(updated_at)을 되돌려주고, DB 값과 다르면 "다른 사람이 먼저 변경"으로 보고 409 처리.
 * 2) append-only 이력 : 권한 변경은 되돌리기보다 '무슨 일이 있었는지'를 이력으로 남긴다. 그룹·사용자가 지워져도 이력은 보존된다.
 * ============================================================================
 */
