package com.ruda.wcp.module.devportal.work.mapper;

import java.time.LocalDate;

import com.ruda.wcp.module.devportal.work.dto.DevWorkSearch;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.devportal.work.mapper.DevWorkMapper
 * 프로그램 목적: 개발자 할 일·개발 일정·빌드 이력·개발 홈 집계 SQL 연결 (SQL: resources/mapper/devportal/work/DevWorkMapper.xml)
 *  - 규칙      : 할 일은 항상 assigneeId 조건으로 본인 것만 다룬다. INSERT 값은 CamelHashMap 1개로 넘긴다.
 *  - 사용처    : DevWorkService, StandardService(표준 보완 할 일 등록·완료)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Mapper // MyBatis Mapper 인터페이스 등록
public interface DevWorkMapper {


    /** 할 일 등록. 키: assigneeId, taskTypeCode, title, dueDate, refNote, loginId. 생성된 PK 는 taskId 키에 채워진다. */
    int insertTask(CamelHashMap values);

    /** 내 할 일 목록. 미완료 먼저, 기한 빠른 순. status·type 은 없으면 null. */
    List<CamelHashMap> selectMyTasks(@Param("assigneeId") Long assigneeId, @Param("status") String status, @Param("type") String type);

    List<CamelHashMap> selectTaskPage(@Param("assigneeId") Long assigneeId, @Param("f") DevWorkSearch.TaskFilter filter);

    int countTaskPage(@Param("assigneeId") Long assigneeId, @Param("f") DevWorkSearch.TaskFilter filter);

    List<CamelHashMap> selectBuildPage(@Param("c") DevWorkSearch.Builds condition);

    long countBuilds(@Param("c") DevWorkSearch.Builds condition);

    CamelHashMap selectHomeTaskCounts(@Param("assigneeId") Long assigneeId, @Param("today") LocalDate today,
            @Param("weekEnd") LocalDate weekEnd);

    CamelHashMap selectHomeStandardCounts(@Param("assigneeId") Long assigneeId);

    CamelHashMap selectLatestSupplement(@Param("assigneeId") Long assigneeId);

    /** 내 할 일 1건. 없으면 null. */
    CamelHashMap findMyTask(@Param("assigneeId") Long assigneeId, @Param("taskId") Long taskId);

    /** 내 할 일 상태 변경. 본인 것이 아니면 0. */
    int updateTaskStatus(@Param("assigneeId") Long assigneeId, @Param("taskId") Long taskId,
            @Param("status") String status, @Param("loginId") String loginId);

    /** 표준 신청 보완 할 일(refNote 예: STD-910202)을 완료 처리한다. */
    int completeSupplementTask(@Param("assigneeId") Long assigneeId, @Param("refNote") String refNote, @Param("loginId") String loginId);

    /** 기간 내(마감일 기준) 내 할 일. */
    List<CamelHashMap> selectTasksInRange(@Param("assigneeId") Long assigneeId, @Param("from") LocalDate from, @Param("to") LocalDate to);

    /** 기간 내 개발 일정(마일스톤). */
    List<CamelHashMap> selectMilestones(@Param("from") LocalDate from, @Param("to") LocalDate to);

    /** 개발 일정 등록. 키: projectName, msTypeCode, title, msDate, loginId. */
    int insertMilestone(CamelHashMap values);

    /** 빌드 결과 등록. 키: projectName, buildNo, statusCode, finishedAt, detail, loginId. */
    int insertBuild(CamelHashMap values);

    /** 최근 빌드(최신순). */
    List<CamelHashMap> selectRecentBuilds(@Param("limit") int limit);

    /** 특정 날짜가 기한인 미완료 건수. */
    int countDueOn(@Param("assigneeId") Long assigneeId, @Param("date") LocalDate date);

    /** 기한이 지난 미완료 건수. */
    int countOverdue(@Param("assigneeId") Long assigneeId, @Param("today") LocalDate today);

    /** 유형별 미완료 건수(예: PR_REVIEW). */
    int countOpenByType(@Param("assigneeId") Long assigneeId, @Param("type") String type);
}
