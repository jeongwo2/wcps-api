package com.ruda.wcp.module.system.user.mapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.system.user.dto.request.UserSearchRequest;
import com.ruda.wcp.module.system.user.model.User;

/** 사용자 관리 SQL (resources/mapper/system/user/UserMapper.xml). 조인 조회는 CamelHashMap, 등록·수정은 User 모델. */
@Mapper
public interface UserMapper {
    CamelHashMap summary(UserSearchRequest condition);
    int countExternalNo(@Param("number") String number, @Param("exclude") Long exclude);
    int availableStaffNumber(@Param("number") String number, @Param("exclude") Long exclude);
    int resetPassword(@Param("id") long id, @Param("hash") String hash, @Param("version") LocalDateTime version, @Param("actor") String actor);
    int disable(@Param("id") long id, @Param("version") LocalDateTime version, @Param("actor") String actor);
    int revokeAll(@Param("id") long id);
    int auditRevocations(@Param("id") long id, @Param("actor") String actor, @Param("reason") String reason);
    List<CamelHashMap> recentLogins(@Param("id") long id);
    List<CamelHashMap> recentChanges(@Param("id") long id);
    List<CamelHashMap> concurrentPosts(@Param("id") long id);

    /**
     * 메소드명 : countUserList
     * 하는 일  : User 목록 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] UserService 에서 호출
     * </pre>
     */
    long countUserList(UserSearchRequest condition);

    /**
     * 메소드명 : selectUserList
     * 하는 일  : User 목록 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 조회 목록
     * <pre>
     *  [사용처] UserService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectUserList(UserSearchRequest condition);

    /** 엑셀 다운로드 (페이징 없음, 이메일·휴대전화 포함 - 마스킹은 Service). */
    List<CamelHashMap> selectUserExportList(UserSearchRequest condition);

    /**
     * 메소드명 : selectUserDetail
     * 하는 일  : User Detail 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param userId SQL #{userId} 에 바인딩되는 값
     * @return 조회 결과(없으면 빈 Optional)
     * <pre>
     *  [사용처] UserService 에서 호출
     * </pre>
     */
    Optional<CamelHashMap> selectUserDetail(@Param("userId") Long userId);

    /** 본인 프로필 화면에 필요한 확인된 필드만 조회한다. */
    Optional<CamelHashMap> selectMyProfile(@Param("userId") Long userId);

    /**
     * 메소드명 : selectUserRoles
     * 하는 일  : User Roles 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param userId SQL #{userId} 에 바인딩되는 값
     * @return 조회 목록
     * <pre>
     *  [사용처] UserService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectUserRoles(@Param("userId") Long userId);

    /**
     * 메소드명 : selectUserAuthorGrpIds
     * 하는 일  : User Author Grp Ids 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param userId SQL #{userId} 에 바인딩되는 값
     * @return 조회 목록
     * <pre>
     *  [사용처] UserService 에서 호출
     * </pre>
     */
    List<Long> selectUserAuthorGrpIds(@Param("userId") Long userId);

    /**
     * 메소드명 : countLoginId
     * 하는 일  : Login Id 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param loginId SQL #{loginId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] UserService 에서 호출
     * </pre>
     */
    int countLoginId(@Param("loginId") String loginId);

    /** 사용 중인 직원 수(0 이면 연결 불가). */
    int countActiveEmployee(@Param("employeeId") Long employeeId);

    /** 해당 직원에 이미 연결된 다른 사용자 수(excludeUserId 제외). */
    int countUserByEmployee(@Param("employeeId") Long employeeId, @Param("excludeUserId") Long excludeUserId);

    /**
     * 메소드명 : countActiveRoles
     * 하는 일  : Active Roles 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param authorGrpIds SQL #{authorGrpIds} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] UserService 에서 호출
     * </pre>
     */
    int countActiveRoles(@Param("authorGrpIds") List<Long> authorGrpIds);

    /**
     * 메소드명 : insertUser
     * 하는 일  : User 등록 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param user SQL 바인딩 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] UserService 에서 호출
     * </pre>
     */
    int insertUser(User user);

    /** version(updated_at)이 일치할 때만 수정. 0 이면 대상 없음 또는 다른 사용자가 먼저 수정. */
    int updateUser(@Param("user") User user, @Param("version") LocalDateTime version);

    /**
     * 메소드명 : selectUserVersion
     * 하는 일  : User Version 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param userId SQL #{userId} 에 바인딩되는 값
     * @return LocalDateTime
     * <pre>
     *  [사용처] UserService 에서 호출
     * </pre>
     */
    LocalDateTime selectUserVersion(@Param("userId") Long userId);

    /** 권한 부여. sys_id 는 권한그룹의 소속 시스템을 그대로 쓴다. */
    int insertUserAuthors(
            @Param("userId") Long userId,
            @Param("authorGrpIds") List<Long> authorGrpIds,
            @Param("loginId") String loginId);

    int deleteUserAuthors(@Param("userId") Long userId, @Param("authorGrpIds") List<Long> authorGrpIds);

    List<CamelHashMap> selectUnlockTargets(@Param("userIds") List<Long> userIds);

    int unlockUser(
            @Param("userId") Long userId,
            @Param("lockedStatusCode") String lockedStatusCode,
            @Param("normalStatusCode") String normalStatusCode,
            @Param("updatedBy") String updatedBy);

}
