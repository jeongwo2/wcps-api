package com.ruda.wcp.module.system.appointment.mapper;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.system.appointment.dto.request.AppointmentSearchRequest;
import com.ruda.wcp.module.system.appointment.dto.request.ConcurrentSearchRequest;
import com.ruda.wcp.module.system.appointment.model.Appointment;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.appointment.mapper.AppointmentMapper
 * 프로그램 목적: 인사발령 관리 SQL 인터페이스 (tb_user_transfer 발령 + 사용자·직원·겸직 반영). XML: mapper/system/appointment/AppointmentMapper.xml
 *  - 책임      : 데이터 접근만 한다. 분기·검증·권한은 Service 가 판단한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.12.13  WCPS    최초작성
 * ============================================================================
 */
@Mapper // MyBatis Mapper 인터페이스 등록 (XML namespace 와 연결)
public interface AppointmentMapper {

    // ---- 조회 ----
    CamelHashMap selectSummary(@Param("c") AppointmentSearchRequest condition);

    long countList(@Param("c") AppointmentSearchRequest condition);

    List<CamelHashMap> selectList(@Param("c") AppointmentSearchRequest condition);

    List<CamelHashMap> selectExportList(@Param("c") AppointmentSearchRequest condition, @Param("maxRows") int maxRows);

    Optional<CamelHashMap> selectDetail(@Param("apptId") Long apptId);

    Optional<CamelHashMap> selectUserSnapshot(@Param("userId") Long userId);

    List<CamelHashMap> selectCodeNames(@Param("grpCode") String grpCode);

    long countConcList(@Param("c") ConcurrentSearchRequest condition, @Param("baseDate") LocalDate baseDate);

    List<CamelHashMap> selectConcList(@Param("c") ConcurrentSearchRequest condition, @Param("baseDate") LocalDate baseDate);

    List<CamelHashMap> selectUserConcurrents(@Param("userId") Long userId, @Param("baseDate") LocalDate baseDate);

    // ---- 검증용 조회 ----
    int countActiveDept(@Param("deptId") Long deptId, @Param("baseDate") LocalDate baseDate);

    int countCode(@Param("grpCode") String grpCode, @Param("codeVal") String codeVal);

    int countReservedSameDay(@Param("userId") Long userId, @Param("applyDate") LocalDate applyDate,
            @Param("excludeApptId") Long excludeApptId);

    int countConcOverlap(@Param("userId") Long userId, @Param("deptId") Long deptId, @Param("validFrom") LocalDate validFrom,
            @Param("validTo") LocalDate validTo);

    Optional<CamelHashMap> selectActiveConc(@Param("userId") Long userId, @Param("deptId") Long deptId,
            @Param("baseDate") LocalDate baseDate);

    int countHeadManager(@Param("userId") Long userId, @Param("deptId") Long deptId, @Param("baseDate") LocalDate baseDate);

    // ---- 발령 저장 ----
    Optional<String> selectLatestApptNo(@Param("prefix") String prefix);

    int insertAppt(@Param("a") Appointment appointment);

    int updateAppt(@Param("apptId") Long apptId, @Param("version") Integer version, @Param("a") Appointment appointment,
            @Param("actor") String actor);

    Optional<CamelHashMap> selectApptForUpdate(@Param("apptId") Long apptId);

    Optional<Long> lockUser(@Param("userId") Long userId);

    Optional<String> selectDeptNm(@Param("deptId") Long deptId);

    int updateCancel(@Param("apptId") Long apptId, @Param("reason") String reason, @Param("actor") String actor);

    int updateEffectiveDate(@Param("apptId") Long apptId, @Param("applyDate") LocalDate applyDate, @Param("actor") String actor);

    int updateApplied(@Param("apptId") Long apptId, @Param("fromDeptId") Long fromDeptId,
            @Param("fromPositionCode") String fromPositionCode, @Param("fromDutyCode") String fromDutyCode,
            @Param("fromPosNm") String fromPosNm, @Param("toPosNm") String toPosNm, @Param("concId") Long concId,
            @Param("actor") String actor);

    int updateFailed(@Param("apptId") Long apptId, @Param("version") Integer version, @Param("failReason") String failReason, @Param("actor") String actor);

    List<Long> selectDueIds(@Param("baseDate") LocalDate baseDate);

    // ---- 반영: 사용자·직원·겸직·권한 ----
    int updateEmployeeAssignment(@Param("employeeId") Long employeeId, @Param("deptId") Long deptId,
            @Param("positionCode") String positionCode, @Param("dutyCode") String dutyCode, @Param("actor") String actor);

    int updateUserAssignment(@Param("userId") Long userId, @Param("deptId") Long deptId,
            @Param("positionCode") String positionCode, @Param("dutyCode") String dutyCode, @Param("actor") String actor);

    int updateEmployeeStatus(@Param("employeeId") Long employeeId, @Param("statusCode") String statusCode,
            @Param("actor") String actor);

    int disableUser(@Param("userId") Long userId, @Param("actor") String actor);

    int insertConc(@Param("conc") CamelHashMap conc);

    int closeConc(@Param("concId") Long concId, @Param("endDate") LocalDate endDate, @Param("actor") String actor);

    List<CamelHashMap> selectUserAuthorities(@Param("userId") Long userId);

    int deleteUserAuthorities(@Param("userId") Long userId);

    int insertAuthorRevokeHistory(@Param("his") CamelHashMap history);
}
