package com.ruda.wcp.module.access.usergroup.mapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.access.usergroup.dto.request.AuthGroupSearchRequest;
import com.ruda.wcp.module.access.usergroup.dto.request.GroupMemberSearchRequest;
import com.ruda.wcp.module.access.usergroup.dto.request.MemberCandidateSearchRequest;
import com.ruda.wcp.module.access.usergroup.dto.request.UserGroupSearchRequest;
import com.ruda.wcp.module.access.usergroup.model.UserGroup;
import com.ruda.wcp.module.access.usergroup.model.UserGroupAuth;
import com.ruda.wcp.module.access.usergroup.model.UserGroupMember;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.usergroup.mapper.UserGroupMapper
 * 프로그램 목적: 사용자그룹·구성원·권한연계 테이블에 SQL 을 실행하는 창구. SQL 본문은 XML 에 있다.
 *  - 업무 설명: SQL 위치 = resources/mapper/access/usergroup/UserGroupMapper.xml
 *               조인·집계 조회는 CamelHashMap, 단일 테이블 CRUD 는 모델(UserGroup/Member/Auth).
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성 (사용자그룹 관리)
 * ============================================================================
 */
@Mapper
public interface UserGroupMapper {

    // ---------------------------------------------------------------- 그룹
    /** 그룹 목록 (검색·정렬·페이징, 구성원/연계 수·상위명 포함). */
    List<CamelHashMap> selectGroupPage(UserGroupSearchRequest condition);

    /** 그룹 목록 전체 건수. */
    long countGroupPage(UserGroupSearchRequest condition);

    /** 엑셀용 그룹 목록 (페이징 없이 같은 조건, 상한). */
    List<CamelHashMap> selectGroupExportList(UserGroupSearchRequest condition);

    /** 그룹 상세 (구성원/연계 수·상위명 포함). 없으면 empty. */
    Optional<CamelHashMap> selectGroupDetail(@Param("groupId") Long groupId);

    /** 그룹 단건 (CRUD·검증용 모델). 없으면 empty → 404. */
    Optional<UserGroup> selectGroup(@Param("groupId") Long groupId);

    /** 그룹 코드 중복 검사(전체 유일). excludeId 는 수정 시 자기 제외. */
    int countByCode(@Param("groupCode") String groupCode, @Param("excludeId") Long excludeId);

    /** 상위 그룹 ID (순환 참조 검사용). 없으면 null. */
    Long selectParentGroupId(@Param("groupId") Long groupId);

    /** 그룹 등록 (PK 자동 발급). */
    int insertGroup(UserGroup group);

    /** 그룹 수정 (낙관적 잠금). 0 = 대상 없음/버전 불일치. */
    int updateGroup(@Param("g") UserGroup group, @Param("version") LocalDateTime version);

    /** 그룹 사용여부 변경 (낙관적 잠금). 0 = 대상 없음/버전 불일치. */
    int updateGroupStatus(@Param("groupId") Long groupId, @Param("useYn") String useYn,
            @Param("updatedBy") String updatedBy, @Param("version") LocalDateTime version);

    // ---------------------------------------------------------------- 구성원
    /** 구성원 후보(사용자) 목록 (조직·직급·직책·키워드 + 그룹 포함 여부). */
    List<CamelHashMap> selectMemberCandidatePage(MemberCandidateSearchRequest condition);

    /** 구성원 후보 전체 건수. */
    long countMemberCandidatePage(MemberCandidateSearchRequest condition);

    /** 그룹 구성원 목록 (사용자 정보 JOIN, 상태 필터). */
    List<CamelHashMap> selectMemberPage(GroupMemberSearchRequest condition);

    /** 그룹 구성원 전체 건수. */
    long countMemberPage(GroupMemberSearchRequest condition);

    /** 활성 멤버십 중복 검사(그룹 + 사용자, 기준일 유효). 1 이상이면 이미 구성원. */
    int countActiveMembership(@Param("groupId") Long groupId, @Param("userId") Long userId,
            @Param("baseDate") LocalDate baseDate);

    /** 사용 가능한 사용자인지(존재 + 사용 + ACTIVE). */
    int countUsableUser(@Param("userId") Long userId);

    /** 구성원 추가 (PK 자동 발급). */
    int insertMember(UserGroupMember member);

    /** 구성원 일괄 종료(valid_to 설정). 대상은 해당 그룹의 멤버십으로 한정. 반환 = 종료 건수. */
    int endMembers(@Param("ids") List<Long> ids, @Param("groupId") Long groupId,
            @Param("endDate") LocalDate endDate, @Param("changeReason") String changeReason,
            @Param("updatedBy") String updatedBy);

    // ---------------------------------------------------------------- 권한연계
    /** 권한그룹 후보 목록 (권한그룹 + 활성 연계 여부). */
    List<CamelHashMap> selectAuthCandidatePage(AuthGroupSearchRequest condition);

    /** 권한그룹 후보 전체 건수. */
    long countAuthCandidatePage(AuthGroupSearchRequest condition);

    /** 그룹에 연계된 권한그룹 목록 (활성 연계, 권한그룹 정보 JOIN). */
    List<CamelHashMap> selectAuthLinkPage(AuthGroupSearchRequest condition);

    /** 연계 권한그룹 전체 건수. */
    long countAuthLinkPage(AuthGroupSearchRequest condition);

    /** 활성 연계 중복 검사(그룹 + 권한그룹, 기준일 유효). 1 이상이면 이미 연계. */
    int countActiveAuthLink(@Param("groupId") Long groupId, @Param("authGroupId") Long authGroupId,
            @Param("baseDate") LocalDate baseDate);

    /** 사용 가능한 권한그룹인지(존재 + 사용). */
    int countUsableAuthGroup(@Param("authGroupId") Long authGroupId);

    /** 권한그룹 연계 추가 (PK 자동 발급). */
    int insertAuthLink(UserGroupAuth auth);

    /** 권한그룹 연계 일괄 종료(valid_to 설정). 대상은 해당 그룹의 연계로 한정. 반환 = 종료 건수. */
    int endAuthLinks(@Param("ids") List<Long> ids, @Param("groupId") Long groupId,
            @Param("endDate") LocalDate endDate, @Param("updatedBy") String updatedBy);
}
