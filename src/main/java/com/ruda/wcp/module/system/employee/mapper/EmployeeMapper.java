package com.ruda.wcp.module.system.employee.mapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.system.employee.dto.request.EmployeeExportRequest;
import com.ruda.wcp.module.system.employee.dto.request.EmployeeSearchRequest;
import com.ruda.wcp.module.system.employee.model.Employee;

/** 사원 데이터 접근 SQL. 조인 결과는 CamelHashMap, 단일 테이블 저장은 Employee 모델을 사용한다. */
@Mapper
public interface EmployeeMapper {

    /**
     * 메소드명 : countEmployees
     * 하는 일  : Employees 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] EmployeeService 에서 호출
     * </pre>
     */
    long countEmployees(EmployeeSearchRequest condition);

    /**
     * 메소드명 : selectEmployees
     * 하는 일  : Employees 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 조회 목록
     * <pre>
     *  [사용처] EmployeeService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectEmployees(EmployeeSearchRequest condition);

    /**
     * 메소드명 : selectEmployeeExportList
     * 하는 일  : Employee Export 목록 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 조회 목록
     * <pre>
     *  [사용처] EmployeeService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectEmployeeExportList(EmployeeExportRequest condition);

    /**
     * 메소드명 : selectEmployee
     * 하는 일  : Employee 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param employeeId SQL #{employeeId} 에 바인딩되는 값
     * @return 조회 결과(없으면 빈 Optional)
     * <pre>
     *  [사용처] EmployeeService 에서 호출
     * </pre>
     */
    Optional<CamelHashMap> selectEmployee(@Param("employeeId") Long employeeId);

    /**
     * 메소드명 : countEmployeeNo
     * 하는 일  : Employee No 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param employeeNo SQL #{employeeNo} 에 바인딩되는 값
     * @param excludeEmployeeId SQL #{excludeEmployeeId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] EmployeeService 에서 호출
     * </pre>
     */
    int countEmployeeNo(@Param("employeeNo") String employeeNo, @Param("excludeEmployeeId") Long excludeEmployeeId);

    /**
     * 메소드명 : countEmployeeCardNo
     * 하는 일  : Employee Card No 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param employeeCardNo SQL #{employeeCardNo} 에 바인딩되는 값
     * @param excludeEmployeeId SQL #{excludeEmployeeId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] EmployeeService 에서 호출
     * </pre>
     */
    int countEmployeeCardNo(
            @Param("employeeCardNo") String employeeCardNo,
            @Param("excludeEmployeeId") Long excludeEmployeeId);

    List<CamelHashMap> selectPositionDutyOptions();

    int insertEmployee(Employee employee);

    int updateEmployee(@Param("employee") Employee employee, @Param("version") LocalDateTime version);

    int softDeleteEmployee(
            @Param("employeeId") Long employeeId,
            @Param("version") LocalDateTime version,
            @Param("updatedBy") String updatedBy);

    LocalDateTime selectEmployeeVersion(@Param("employeeId") Long employeeId);
}
