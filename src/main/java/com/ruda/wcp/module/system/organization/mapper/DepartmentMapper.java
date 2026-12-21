package com.ruda.wcp.module.system.organization.mapper;

import com.ruda.wcp.module.system.organization.dto.request.DepartmentMemberSearch;
import com.ruda.wcp.module.system.organization.dto.request.DirectorySearchRequest;
import java.time.LocalDate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.system.organization.model.Department;

/** 조직·부서 SQL (resources/mapper/system/organization/DepartmentMapper.xml). 조회는 CamelHashMap, 등록·수정은 Department 모델. */
@Mapper
public interface DepartmentMapper {
    /** 조직 개편 쓰기는 같은 순서로 잠가 동시에 생기는 순환을 막는다. */
    List<Long> lockOrganization();
    List<CamelHashMap> members(@Param("deptId") long deptId, @Param("search") DepartmentMemberSearch search, @Param("today") LocalDate today);
    long memberCount(@Param("deptId") long deptId, @Param("search") DepartmentMemberSearch search, @Param("today") LocalDate today);
    List<CamelHashMap> selectDirectoryDepartments();
    long countDirectoryEmployees(@Param("search") DirectorySearchRequest search, @Param("today") LocalDate today,
            @Param("visibleDeptIds") List<Long> visibleDeptIds);
    List<CamelHashMap> selectDirectoryEmployees(@Param("search") DirectorySearchRequest search,
            @Param("today") LocalDate today, @Param("visibleDeptIds") List<Long> visibleDeptIds);
    int eligibleHead(@Param("deptId") long deptId, @Param("userId") long userId, @Param("today") LocalDate today);
    int closeHeads(@Param("deptId") long deptId, @Param("actor") String actor);
    int futureHeads(@Param("deptId") long deptId, @Param("today") LocalDate today);
    int assignHead(@Param("deptId") long deptId, @Param("userId") long userId, @Param("today") LocalDate today, @Param("actor") String actor);
    int activeAssignments(@Param("deptId") long deptId, @Param("today") LocalDate today);
    int updateOrder(@Param("deptId") long deptId, @Param("sortOrdr") int sortOrdr, @Param("version") LocalDateTime version, @Param("actor") String actor);

    /** 부서 평면 목록 (includeInactive = false 면 사용 중만). 트리·선택 목록·순환 검사·경로 계산 공통. */
    List<CamelHashMap> selectDepartmentList(@Param("includeInactive") boolean includeInactive);
    List<Long> selectManagerDepartmentIds(@Param("keyword") String keyword);

    /**
     * 메소드명 : selectDepartment
     * 하는 일  : Department 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param deptId SQL #{deptId} 에 바인딩되는 값
     * @return 조회 결과(없으면 빈 Optional)
     * <pre>
     *  [사용처] DepartmentService, UserService 에서 호출
     * </pre>
     */
    Optional<CamelHashMap> selectDepartment(@Param("deptId") Long deptId);

    /**
     * 메소드명 : countDeptCode
     * 하는 일  : Dept Code 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param deptCode SQL #{deptCode} 에 바인딩되는 값
     * @param excludeDeptId SQL #{excludeDeptId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] DepartmentService 에서 호출
     * </pre>
     */
    int countDeptCode(@Param("deptCode") String deptCode, @Param("excludeDeptId") Long excludeDeptId);

    /** 지정 가능한(사용 중) 부서 건수 (사용자 관리 부서 지정 검증에서도 사용). */
    int countActiveDepartment(@Param("deptId") Long deptId);

    /** 하위 부서 건수 (activeOnly = true 면 사용 중인 하위만). */
    int countChildDepartments(@Param("deptId") Long deptId, @Param("activeOnly") boolean activeOnly);

    /**
     * 메소드명 : countDepartmentUsers
     * 하는 일  : Department Users 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param deptId SQL #{deptId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] DepartmentService 에서 호출
     * </pre>
     */
    int countDepartmentUsers(@Param("deptId") Long deptId);

    /**
     * 메소드명 : insertDepartment
     * 하는 일  : Department 등록 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param department SQL 바인딩 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] DepartmentService 에서 호출
     * </pre>
     */
    int insertDepartment(Department department);

    /** version(updated_at)이 일치할 때만 수정. 0 이면 대상 없음 또는 다른 사용자가 먼저 수정. */
    int updateDepartment(@Param("dept") Department department, @Param("version") LocalDateTime version);

    /** 서버가 계산한 계층 경로·깊이 저장 (감사 컬럼은 바꾸지 않음 - 버전값 유지). */
    int updateDepartmentPath(@Param("deptId") Long deptId, @Param("deptPath") String deptPath,
            @Param("deptLevel") int deptLevel);

    int updateUseYn(@Param("deptId") Long deptId, @Param("useYn") String useYn, @Param("updatedBy") String updatedBy);

    int deleteDepartment(@Param("deptId") Long deptId);
}
