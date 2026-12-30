package com.ruda.wcp.module.access.usergroup.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.api.ExportFile;
import com.ruda.wcp.global.excel.ExcelUtils;
import com.ruda.wcp.global.excel.ExcelUtils.ExcelColumn;
import com.ruda.wcp.global.util.StringUtils;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.access.usergroup.UserGroupErrorCode;
import com.ruda.wcp.module.access.usergroup.dto.request.AuthGroupLinkRequest;
import com.ruda.wcp.module.access.usergroup.dto.request.AuthGroupSearchRequest;
import com.ruda.wcp.module.access.usergroup.dto.request.GroupMemberSearchRequest;
import com.ruda.wcp.module.access.usergroup.dto.request.MemberAddRequest;
import com.ruda.wcp.module.access.usergroup.dto.request.MemberCandidateSearchRequest;
import com.ruda.wcp.module.access.usergroup.dto.request.UserGroupBulkEndRequest;
import com.ruda.wcp.module.access.usergroup.dto.request.UserGroupCreateRequest;
import com.ruda.wcp.module.access.usergroup.dto.request.UserGroupSearchRequest;
import com.ruda.wcp.module.access.usergroup.dto.request.UserGroupStatusRequest;
import com.ruda.wcp.module.access.usergroup.dto.request.UserGroupUpdateRequest;
import com.ruda.wcp.module.access.usergroup.dto.response.AuthGroupCandidateResponse;
import com.ruda.wcp.module.access.usergroup.dto.response.MemberAddResultResponse;
import com.ruda.wcp.module.access.usergroup.dto.response.MemberCandidateResponse;
import com.ruda.wcp.module.access.usergroup.dto.response.UserGroupAuthResponse;
import com.ruda.wcp.module.access.usergroup.dto.response.UserGroupMemberResponse;
import com.ruda.wcp.module.access.usergroup.dto.response.UserGroupResponse;
import com.ruda.wcp.module.access.usergroup.mapper.UserGroupMapper;
import com.ruda.wcp.module.access.usergroup.model.UserGroup;
import com.ruda.wcp.module.access.usergroup.model.UserGroupAuth;
import com.ruda.wcp.module.access.usergroup.model.UserGroupMember;
import com.ruda.wcp.global.security.AdministratorChecker;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.usergroup.service.UserGroupService
 * 프로그램 목적: 사용자그룹·구성원·권한그룹 연계를 조회·등록·수정·상태변경·구성원/연계 관리한다.
 *  - 업무 설명: 모든 기능은 최고관리자만(AdministratorChecker). 그룹 수정·상태변경은 updated_at(version) 낙관적 잠금.
 *               구성원·연계 "종료"는 삭제가 아니라 valid_to 설정(소프트 종료). 변경이력 전용 테이블은 두지 않는다(승인 범위).
 *               권한그룹 연계 알림(notifyYn)·유효권한 재계산은 미연동(요청만 수신).
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 그룹 목록·상세·등록·수정·상태  2) 구성원 후보·목록·추가·종료  3) 권한그룹 후보·연계·연계종료  4) 엑셀
 * 코딩 순서 : ① 관리자 확인 → ② 대상/사용가능/기간/상위/중복 검증 → ③ 변경 적용(낙관적 잠금/소프트 종료) → ④ 결과
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성 (사용자그룹 관리)
 * ============================================================================
 */
@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserGroupService {

    private static final String EXPORT_SHEET_NAME = "사용자그룹";
    private static final String EXPORT_FILE_PREFIX = "사용자그룹_";
    private static final int MAX_PARENT_DEPTH = 100;

    private final UserGroupMapper userGroupMapper;
    private final AdministratorChecker administratorChecker;

    // ---------------------------------------------------------------- 그룹
    /** [2단계] 그룹 목록 (유형·상태·명·구성원 키워드 + 페이징). */
    public PageResponse<UserGroupResponse> searchGroups(UserGroupSearchRequest condition) {
        administratorChecker.requireAdministrator();
        long totalCount = userGroupMapper.countGroupPage(condition);
        if (totalCount == 0) {
            return PageResponse.of(List.of(), 0, condition);
        }
        List<UserGroupResponse> content = userGroupMapper.selectGroupPage(condition).stream()
                .map(UserGroupResponse::from)
                .toList();
        return PageResponse.of(content, totalCount, condition);
    }

    /** [2단계] 그룹 상세 (구성원/연계 수 포함). */
    public UserGroupResponse getGroup(Long groupId) {
        administratorChecker.requireAdministrator();
        return UserGroupResponse.from(findGroupDetail(groupId));
    }

    /** [3단계] 그룹 등록 (코드 중복·기간·상위 검증). */
    @Transactional
    public UserGroupResponse createGroup(UserGroupCreateRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        if (userGroupMapper.countByCode(request.getGroupCode(), null) > 0) {
            throw new BusinessException(UserGroupErrorCode.GROUP_CODE_DUPLICATED);
        }
        validatePeriod(request.getValidFrom(), request.getValidTo());
        validateParent(null, request.getParentGroupId());

        UserGroup group = request.toModel();
        group.setUseYn(YesNo.Y); // 등록 시 사용
        group.markCreatedBy(loginId);
        userGroupMapper.insertGroup(group);
        log.info("[사용자그룹] 등록 완료: userGroupId={}", group.getUserGroupId());
        return UserGroupResponse.from(findGroupDetail(group.getUserGroupId()));
    }

    /** [3단계] 그룹 수정 (코드·사용여부 제외, 낙관적 잠금). */
    @Transactional
    public UserGroupResponse updateGroup(Long groupId, UserGroupUpdateRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        findGroup(groupId);
        validatePeriod(request.getValidFrom(), request.getValidTo());
        validateParent(groupId, request.getParentGroupId());

        UserGroup group = request.toModel(groupId);
        group.markUpdatedBy(loginId);
        if (userGroupMapper.updateGroup(group, request.getVersion()) == 0) {
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        log.info("[사용자그룹] 수정 완료: userGroupId={}", groupId);
        return UserGroupResponse.from(findGroupDetail(groupId));
    }

    /** [2단계] 그룹 사용여부 변경 (낙관적 잠금). */
    @Transactional
    public UserGroupResponse changeStatus(Long groupId, UserGroupStatusRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        findGroup(groupId);
        if (userGroupMapper.updateGroupStatus(groupId, request.getUseYn(), loginId, request.getVersion()) == 0) {
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        log.info("[사용자그룹] 사용 여부 변경: userGroupId={}, useYn={}", groupId, request.getUseYn());
        return UserGroupResponse.from(findGroupDetail(groupId));
    }

    // ---------------------------------------------------------------- 구성원
    /** [2단계] 구성원 후보(사용자) 목록. */
    public PageResponse<MemberCandidateResponse> searchMemberCandidates(Long groupId,
            MemberCandidateSearchRequest condition) {
        administratorChecker.requireAdministrator();
        findGroup(groupId);
        condition.setGroupId(groupId); // 경로값으로 고정(클라이언트 입력 무시)
        long totalCount = userGroupMapper.countMemberCandidatePage(condition);
        if (totalCount == 0) {
            return PageResponse.of(List.of(), 0, condition);
        }
        List<MemberCandidateResponse> content = userGroupMapper.selectMemberCandidatePage(condition).stream()
                .map(MemberCandidateResponse::from)
                .toList();
        return PageResponse.of(content, totalCount, condition);
    }

    /** [2단계] 그룹 구성원 목록. */
    public PageResponse<UserGroupMemberResponse> searchMembers(Long groupId, GroupMemberSearchRequest condition) {
        administratorChecker.requireAdministrator();
        findGroup(groupId);
        condition.setGroupId(groupId);
        LocalDate baseDate = today();
        long totalCount = userGroupMapper.countMemberPage(condition);
        if (totalCount == 0) {
            return PageResponse.of(List.of(), 0, condition);
        }
        List<UserGroupMemberResponse> content = userGroupMapper.selectMemberPage(condition).stream()
                .map(row -> UserGroupMemberResponse.from(row, baseDate))
                .toList();
        return PageResponse.of(content, totalCount, condition);
    }

    /** [3단계] 구성원 일괄 추가 (사용가능·기간·중복 검증, 중복/실패는 건너뛰고 집계). */
    /** [3단계] 구성원 일괄 추가 (사용가능·기간·중복 검증, 중복/실패는 건너뛰고 집계). */
    @Transactional
    public MemberAddResultResponse addMembers(Long groupId, MemberAddRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        UserGroup group = findGroup(groupId);
        requireActiveGroup(group);
        LocalDate baseDate = today();

        int success = 0;
        int duplicate = 0;
        int failed = 0;
        for (MemberAddRequest.Member m : request.getMembers()) {
            switch (addMember(groupId, m, request.getChangeReason(), baseDate, loginId)) {
                case ADDED -> success++;
                case DUPLICATE -> duplicate++;
                case FAILED -> failed++;
            }
        }
        return new MemberAddResultResponse(success, duplicate, failed);
    }

    /** 구성원 1명 추가 결과. */
    private enum AddOutcome { ADDED, DUPLICATE, FAILED }

    /** 구성원 1명을 추가한다. 검증 실패는 전체를 롤백하지 않고 결과로 돌려준다. */
    private AddOutcome addMember(Long groupId, MemberAddRequest.Member m, String changeReason, LocalDate baseDate, String loginId) {
        boolean reversedPeriod = m.getValidFrom() != null && m.getValidTo() != null && m.getValidTo().isBefore(m.getValidFrom());
        if (reversedPeriod || userGroupMapper.countUsableUser(m.getUserId()) == 0) {
            return AddOutcome.FAILED;
        }
        if (userGroupMapper.countActiveMembership(groupId, m.getUserId(), baseDate) > 0) {
            return AddOutcome.DUPLICATE;
        }
        UserGroupMember member = new UserGroupMember();
        member.setUserGroupId(groupId);
        member.setUserId(m.getUserId());
        member.setGroupRoleCode(m.getGroupRoleCode());
        member.setValidFrom(m.getValidFrom());
        member.setValidTo(m.getValidTo());
        member.setChangeReason(changeReason);
        member.markCreatedBy(loginId);
        userGroupMapper.insertMember(member);
        return AddOutcome.ADDED;
    }

    /** [2단계] 구성원 일괄 종료(valid_to 설정). */
    @Transactional
    public int endMembers(Long groupId, UserGroupBulkEndRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        findGroup(groupId);
        return userGroupMapper.endMembers(request.getIds(), groupId, request.getEndDate(),
                request.getChangeReason(), loginId);
    }

    // ---------------------------------------------------------------- 권한연계
    /** [2단계] 권한그룹 후보 목록(연계 여부 포함). */
    public PageResponse<AuthGroupCandidateResponse> searchAuthCandidates(Long groupId,
            AuthGroupSearchRequest condition) {
        administratorChecker.requireAdministrator();
        findGroup(groupId);
        condition.setGroupId(groupId);
        long totalCount = userGroupMapper.countAuthCandidatePage(condition);
        if (totalCount == 0) {
            return PageResponse.of(List.of(), 0, condition);
        }
        List<AuthGroupCandidateResponse> content = userGroupMapper.selectAuthCandidatePage(condition).stream()
                .map(AuthGroupCandidateResponse::from)
                .toList();
        return PageResponse.of(content, totalCount, condition);
    }

    /** [2단계] 그룹에 연계된 권한그룹 목록(활성). */
    public PageResponse<UserGroupAuthResponse> searchAuthLinks(Long groupId, AuthGroupSearchRequest condition) {
        administratorChecker.requireAdministrator();
        findGroup(groupId);
        condition.setGroupId(groupId);
        long totalCount = userGroupMapper.countAuthLinkPage(condition);
        if (totalCount == 0) {
            return PageResponse.of(List.of(), 0, condition);
        }
        List<UserGroupAuthResponse> content = userGroupMapper.selectAuthLinkPage(condition).stream()
                .map(UserGroupAuthResponse::from)
                .toList();
        return PageResponse.of(content, totalCount, condition);
    }

    /** [3단계] 권한그룹 연계 (사용가능·기간·중복 검증). notifyYn 발송은 미연동. */
    @Transactional
    public Long linkAuthGroup(Long groupId, AuthGroupLinkRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        UserGroup group = findGroup(groupId);
        requireActiveGroup(group);
        validatePeriod(request.getValidFrom(), request.getValidTo());
        if (userGroupMapper.countUsableAuthGroup(request.getAuthGroupId()) == 0) {
            throw new BusinessException(UserGroupErrorCode.AUTH_GROUP_NOT_AVAILABLE);
        }
        if (userGroupMapper.countActiveAuthLink(groupId, request.getAuthGroupId(), today()) > 0) {
            throw new BusinessException(UserGroupErrorCode.AUTH_ALREADY_LINKED);
        }
        UserGroupAuth auth = new UserGroupAuth();
        auth.setUserGroupId(groupId);
        auth.setAuthorGrpId(request.getAuthGroupId());
        auth.setDataScopeCode(request.getDataScopeCode());
        auth.setValidFrom(request.getValidFrom());
        auth.setValidTo(request.getValidTo());
        auth.markCreatedBy(loginId);
        userGroupMapper.insertAuthLink(auth);
        return auth.getUserGroupAuthId();
    }

    /** [2단계] 권한그룹 연계 일괄 종료(valid_to 설정). */
    @Transactional
    public int endAuthLinks(Long groupId, UserGroupBulkEndRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        findGroup(groupId);
        return userGroupMapper.endAuthLinks(request.getIds(), groupId, request.getEndDate(), loginId);
    }

    // ---------------------------------------------------------------- 엑셀
    /** [2단계] 그룹 목록 엑셀 다운로드. */
    public ExportFile exportGroups(UserGroupSearchRequest condition) {
        administratorChecker.requireAdministrator();
        List<CamelHashMap> rows = userGroupMapper.selectGroupExportList(condition);
        return ExcelUtils.toTimestampedExportFile(EXPORT_FILE_PREFIX, EXPORT_SHEET_NAME, exportColumns(), rows);
    }

    // ---------------------------------------------------------------- 내부 공통
    /** 유효기간 역전 검증. */
    private void validatePeriod(LocalDate from, LocalDate to) {
        if (from != null && to != null && to.isBefore(from)) {
            throw new BusinessException(UserGroupErrorCode.INVALID_VALID_PERIOD);
        }
    }

    /** 상위 그룹 검증: 존재 + 자기 자신 아님 + 순환 참조 없음. */
    private void validateParent(Long selfId, Long parentId) {
        if (parentId == null) {
            return;
        }
        if (parentId.equals(selfId)) {
            throw new BusinessException(UserGroupErrorCode.INVALID_PARENT);
        }
        userGroupMapper.selectGroup(parentId)
                .orElseThrow(() -> new BusinessException(UserGroupErrorCode.INVALID_PARENT));
        assertNoCycle(selfId, parentId);
    }

    /** 새 상위의 조상 체인에 자기 자신이 있으면 순환 → 오류 (등록은 selfId=null). */
    private void assertNoCycle(Long selfId, Long parentId) {
        if (selfId == null) {
            return;
        }
        Long ancestor = parentId;
        for (int depth = 0; ancestor != null && depth < MAX_PARENT_DEPTH; depth++) {
            if (ancestor.equals(selfId)) {
                throw new BusinessException(UserGroupErrorCode.INVALID_PARENT);
            }
            ancestor = userGroupMapper.selectParentGroupId(ancestor);
        }
    }

    /** 사용 중지(use_yn=N) 그룹이면 구성원·연계 추가 불가. */
    private void requireActiveGroup(UserGroup group) {
        if (!YesNo.Y.equals(group.getUseYn())) {
            throw new BusinessException(UserGroupErrorCode.GROUP_INACTIVE);
        }
    }

    /** PK 로 그룹 조회(모델), 없으면 UG_001(404). */
    private UserGroup findGroup(Long groupId) {
        return userGroupMapper.selectGroup(groupId)
                .orElseThrow(() -> new BusinessException(UserGroupErrorCode.GROUP_NOT_FOUND));
    }

    /** PK 로 그룹 상세(집계 포함) 조회, 없으면 UG_001(404). */
    private CamelHashMap findGroupDetail(Long groupId) {
        return userGroupMapper.selectGroupDetail(groupId)
                .orElseThrow(() -> new BusinessException(UserGroupErrorCode.GROUP_NOT_FOUND));
    }

    /** 오늘 (Asia/Seoul). */
    private LocalDate today() {
        return DateTimeUtils.now().toLocalDate();
    }

    /** 엑셀 컬럼 정의. */
    private static List<ExcelColumn<CamelHashMap>> exportColumns() {
        return List.of(
                new ExcelColumn<>("그룹 코드", row -> row.getString("groupCode")),
                new ExcelColumn<>("그룹명", row -> row.getString("groupNm")),
                new ExcelColumn<>("유형", row -> row.getString("groupTypeCode")),
                new ExcelColumn<>("상위 그룹", row -> row.getString("parentGroupNm")),
                new ExcelColumn<>("구성원 수", row -> String.valueOf(row.getInt("memberCount", 0))),
                new ExcelColumn<>("연계 권한그룹 수", row -> String.valueOf(row.getInt("authCount", 0))),
                new ExcelColumn<>("사용여부", row -> row.getString("useYn")),
                new ExcelColumn<>("적용시작일", row -> StringUtils.nvl(row.getLocalDate("validFrom"), "")),
                new ExcelColumn<>("적용종료일", row -> StringUtils.nvl(row.getLocalDate("validTo"), "")),
                new ExcelColumn<>("설명", row -> row.getString("groupDesc")));
    }

}

/* ============================================================================
 * [코드 리뷰]
 * - 의존 방향 : access.usergroup → global·shared 만. 자체 Mapper 로 그룹·사용자·권한그룹 테이블을 조회(타 모듈 Service 미참조).
 * - 재사용 공통 모듈 : AdministratorChecker, PageResponse, CamelHashMap, ExcelUtils, DateTimeUtils, CommonErrorCode(409).
 * - 보안[주의]: 전 기능 서버 관리자 재확인. 하위 리소스 검색·종료는 경로 groupId 로 범위를 고정(타 그룹 데이터 접근 차단).
 * - 동시성 : 그룹 수정·상태변경은 updated_at(version) 일치 시에만 반영(0건이면 409). 구성원·연계 종료는 소프트 종료.
 * - 승인 범위: 변경이력 테이블 없음 → change_reason 은 멤버 행에만 보관(그룹·연계는 미보관). 알림·유효권한 재계산 미연동.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 일괄 처리 집계 : 구성원 추가는 건별로 중복/실패를 집계해 부분 성공을 허용한다(전체 롤백 대신).
 * 2) 소프트 종료 : 멤버십·연계는 삭제하지 않고 valid_to 를 설정해 과거 기록을 보존한다.
 * ============================================================================
 */
