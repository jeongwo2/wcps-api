package com.ruda.wcp.module.devportal.work.controller;

import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.module.devportal.support.dto.DevPage;
import com.ruda.wcp.module.devportal.work.dto.DevWorkSearch;
import com.ruda.wcp.module.devportal.work.dto.DevWorkRequests;
import com.ruda.wcp.module.devportal.work.dto.DevWorkResponses;
import com.ruda.wcp.module.devportal.work.service.DevWorkService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import com.ruda.wcp.module.devportal.work.DevWorkPatterns;
import com.ruda.wcp.global.validation.ValidationPatterns;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.devportal.work.controller.DevWorkController
 * 프로그램 목적: 개발 홈(DVP_HOME)·내 할 일(DVP_MY_TASK)·개발 일정(DVP_DEV_SCHEDULE) REST API(/api/dev) 요청을 Service 로 전달한다.
 *  - 책임      : 요청 검증과 응답 변환만 한다. 개발자·관리자 인가와 본인 판단은 Service 가 한다.
 *  - 사용처    : 개발 홈, 내 할 일, 개발 일정 화면
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "개발자 포털 - 홈·할 일·일정")
@Slf4j
@RestController // JSON 응답 Controller
@RequestMapping("/api/dev")
@Validated // @RequestParam·@PathVariable 제약 검증 활성화
@RequiredArgsConstructor // final 필드 생성자 주입
public class DevWorkController {

    private final DevWorkService devWorkService;

    /**
     * 메소드명 : getHome
     * 하는 일  : GET /api/dev/home 요청을 받아 devWorkService.getHome 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @return 공통 응답(CommonResponse) - DevWorkResponses.Home
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/dev/home 호출
     * </pre>
     */
    @Operation(summary = "개발 홈 요약(오늘 마감·기한 초과·PR 검토 대기·다가오는 일정·최근 빌드)")
    @GetMapping("/home")
    public CommonResponse<DevWorkResponses.Home> getHome(
            @RequestParam(required = false) @Pattern(regexp = "[0-9]{4}-(0[1-9]|1[0-2])") String month,
            @RequestParam(required = false) Set<DevWorkResponses.WidgetCode> widgets) {
        return CommonResponse.ok(devWorkService.getHome(month, widgets));
    }

    @GetMapping("/builds")
    public CommonResponse<DevPage<DevWorkResponses.BuildRow>> getBuilds(@Valid DevWorkSearch.Builds condition) {
        return CommonResponse.ok(devWorkService.getBuilds(condition));
    }

    @GetMapping(value = "/tasks", params = "tab")
    public CommonResponse<DevPage<DevWorkResponses.TaskRow>> getTaskPage(@Valid DevWorkSearch.Tasks condition) {
        return CommonResponse.ok(devWorkService.getTaskPage(condition));
    }

    @GetMapping("/tasks/{taskId}")
    public CommonResponse<DevWorkResponses.TaskDetail> getTask(@PathVariable @Positive Long taskId) {
        return CommonResponse.ok(devWorkService.getTask(taskId));
    }

    /**
     * 메소드명 : getMyTasks
     * 하는 일  : GET /api/dev/tasks 요청을 받아 devWorkService.getMyTasks 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param status 쿼리 파라미터
     * @param type 쿼리 파라미터
     * @return 공통 응답(CommonResponse) - List<DevWorkResponses.Task>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/dev/tasks 호출
     * </pre>
     */
    @Operation(summary = "내 할 일 목록(상태·유형 필터)")
    @GetMapping("/tasks")
    public CommonResponse<List<DevWorkResponses.Task>> getMyTasks(
            @RequestParam(required = false) @Pattern(regexp = DevWorkPatterns.TASK_STATUS) String status,
            @RequestParam(required = false) @Pattern(regexp = "TASK|DEFECT|PR_REVIEW|STD_SUPPLEMENT") String type) {
        log.info("[Controller] DevWorkController.getMyTasks request");
        return CommonResponse.ok(devWorkService.getMyTasks(status, type));
    }

    /**
     * 메소드명 : createTask
     * 하는 일  : POST /api/dev/tasks 요청을 받아 devWorkService.createTask 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - DevWorkResponses.Task
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/dev/tasks 호출
     * </pre>
     */
    @Operation(summary = "내 할 일 등록(담당자는 로그인 사용자)")
    @PostMapping("/tasks")
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<DevWorkResponses.Task> createTask(@Valid @RequestBody DevWorkRequests.TaskCreate request) {
        log.info("[Controller] DevWorkController.createTask request");
        return CommonResponse.ok(devWorkService.createTask(request));
    }

    /**
     * 메소드명 : changeTaskStatus
     * 하는 일  : PATCH /api/dev/tasks/{taskId}/status 요청을 받아 devWorkService.changeTaskStatus 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param taskId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - DevWorkResponses.Task
     * <pre>
     *  [사용처] 화면(프런트)에서 PATCH /api/dev/tasks/{taskId}/status 호출
     * </pre>
     */
    @Operation(summary = "내 할 일 상태 변경")
    @PatchMapping("/tasks/{taskId}/status")
    public CommonResponse<DevWorkResponses.Task> changeTaskStatus(@PathVariable @Positive Long taskId,
            @Valid @RequestBody DevWorkRequests.TaskStatus request) {
        log.info("[Controller] DevWorkController.changeTaskStatus request");
        return CommonResponse.ok(devWorkService.changeTaskStatus(taskId, request));
    }

    /**
     * 메소드명 : getSchedule
     * 하는 일  : GET /api/dev/schedule 요청을 받아 devWorkService.getSchedule 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param month 쿼리 파라미터
     * @return 공통 응답(CommonResponse) - DevWorkResponses.Schedule
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/dev/schedule 호출
     * </pre>
     */
    @Operation(summary = "월별 개발 일정(내 마감일 + 프로젝트 마일스톤, month=yyyy-MM)")
    @GetMapping("/schedule")
    public CommonResponse<DevWorkResponses.Schedule> getSchedule(
            @RequestParam @Pattern(regexp = ValidationPatterns.YEAR_MONTH) String month) {
        log.info("[Controller] DevWorkController.getSchedule request");
        return CommonResponse.ok(devWorkService.getSchedule(month));
    }

    /**
     * 메소드명 : createMilestone
     * 하는 일  : POST /api/dev/milestones 요청을 받아 devWorkService.createMilestone 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - DevWorkResponses.Milestone
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/dev/milestones 호출
     * </pre>
     */
    @Operation(summary = "개발 일정(마일스톤) 등록(최고관리자)")
    @PostMapping("/milestones")
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<DevWorkResponses.Milestone> createMilestone(@Valid @RequestBody DevWorkRequests.MilestoneCreate request) {
        log.info("[Controller] DevWorkController.createMilestone request");
        return CommonResponse.ok(devWorkService.createMilestone(request));
    }

    /**
     * 메소드명 : createBuild
     * 하는 일  : POST /api/dev/builds 요청을 받아 devWorkService.createBuild 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - DevWorkResponses.Build
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/dev/builds 호출
     * </pre>
     */
    @Operation(summary = "빌드 결과 등록(최고관리자, 외부 CI 연동 없음)")
    @PostMapping("/builds")
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<DevWorkResponses.Build> createBuild(@Valid @RequestBody DevWorkRequests.BuildCreate request) {
        log.info("[Controller] DevWorkController.createBuild request");
        return CommonResponse.ok(devWorkService.createBuild(request));
    }
}

/* ============================================================================
 * [코드 리뷰] 개발 홈·할 일·일정 컨트롤러. 데이터 흐름: 요청 → 검증 → DevWorkService → CommonResponse.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 정규식 검증(@Pattern): 상태·유형 같은 값은 허용 목록으로 제한해 이상한 값이 Service 까지 가지 못하게 한다.
 * 2) 201 Created: 새 자원을 만들었을 때 200 대신 201 로 응답해 REST 규칙을 따른다.
 * ============================================================================
 */
