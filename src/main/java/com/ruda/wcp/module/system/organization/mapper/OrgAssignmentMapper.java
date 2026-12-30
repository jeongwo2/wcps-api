package com.ruda.wcp.module.system.organization.mapper;

import java.time.LocalDate;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.organization.mapper.OrgAssignmentMapper
 * 프로그램 목적: 사용자 겸직·부서 책임자 SQL 연결 (SQL: resources/mapper/system/organization/OrgAssignmentMapper.xml)
 *  - 규칙      : 삭제·해제는 use_yn = 'N' 으로 바꾸는 논리 삭제. INSERT·UPDATE 값은 CamelHashMap 1개로 넘긴다.
 *  - 사용처    : OrgAssignmentService 만 호출한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Mapper // MyBatis Mapper 인터페이스 등록
public interface OrgAssignmentMapper {

    /** 사용 중인 사용자 존재 여부(0 이면 없음). */
    int countActiveUser(@Param("userId") Long userId);

    /** 사용 중인 부서 존재 여부(0 이면 없음). */
    int countActiveDept(@Param("deptId") Long deptId);

    // ---- 겸직 ----
    /** 겸직 목록. userId·deptId 는 없으면 null, activeOnly 가 true 면 today 에 적용 중인 건만. */
    List<CamelHashMap> selectConcurrentPosts(@Param("userId") Long userId, @Param("deptId") Long deptId,
            @Param("activeOnly") boolean activeOnly, @Param("today") LocalDate today);

    /** 겸직 1건. 없으면 null. */
    CamelHashMap selectConcurrentPost(@Param("concId") Long concId);

    /** 같은 사용자·부서에서 기간이 겹치는 겸직 건수. excludeId 는 등록 시 0. */
    int countConcurrentOverlap(@Param("userId") Long userId, @Param("deptId") Long deptId, @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate, @Param("excludeId") long excludeId);

    /** 겸직 등록. 키: userId, deptId, dutyCode, startDate, endDate, remark, loginId. 생성 PK 는 concId 키에 채워진다. */
    int insertConcurrentPost(CamelHashMap values);

    /** 겸직 수정(사용자·부서 제외). 키: concId, dutyCode, startDate, endDate, remark, loginId. */
    int updateConcurrentPost(CamelHashMap values);

    /** 겸직 논리 삭제. 없으면 0. */
    int disableConcurrentPost(@Param("concId") Long concId, @Param("loginId") String loginId);

    // ---- 부서 책임자 ----
    /** 부서 책임자 목록. deptId 는 없으면 null, activeOnly 가 true 면 today 에 적용 중인 건만. */
    List<CamelHashMap> selectDeptManagers(@Param("deptId") Long deptId, @Param("activeOnly") boolean activeOnly,
            @Param("today") LocalDate today);

    /** 부서 책임자 1건. 없으면 null. */
    CamelHashMap selectDeptManager(@Param("managerId") Long managerId);

    /** 같은 부서·구분에서 기간이 겹치는 지정 건수. 부서장(HEAD)은 사용자와 무관하게 부서당 1명, 그 외는 같은 사용자 중복만 센다. */
    int countManagerOverlap(@Param("deptId") Long deptId, @Param("userId") Long userId, @Param("type") String type,
            @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    /** 부서 책임자 지정. 키: deptId, userId, type, startDate, endDate, loginId. 생성 PK 는 managerId 키에 채워진다. */
    int insertDeptManager(CamelHashMap values);

    /** 부서 책임자 해제(논리 삭제). 없으면 0. */
    int disableDeptManager(@Param("managerId") Long managerId, @Param("loginId") String loginId);
}
