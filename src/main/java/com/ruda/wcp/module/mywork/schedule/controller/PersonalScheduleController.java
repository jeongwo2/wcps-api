package com.ruda.wcp.module.mywork.schedule.controller;

import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.module.mywork.schedule.dto.request.PersonalScheduleDateRequest;
import com.ruda.wcp.module.mywork.schedule.dto.request.PersonalScheduleRequest;
import com.ruda.wcp.module.mywork.schedule.dto.response.PersonalScheduleResponse;
import com.ruda.wcp.module.mywork.schedule.service.PersonalScheduleService;
import jakarta.validation.Valid;
import com.ruda.wcp.global.validation.ValidationPatterns;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

/* 파일명: PersonalScheduleController.java
 * 목적: 개인 일정 HTTP 요청을 서비스에 전달한다.
 * 주요 기능: 조회·등록·완료 전환·삭제. 순서: 검증 → 서비스 → 공통 응답.
 * 변경이력: 2026.11.18 신규 작성.
 */
@Slf4j
@RestController // JSON API
@RequestMapping("/api/portal/schedules")
@Validated
@RequiredArgsConstructor
public class PersonalScheduleController {
    private final PersonalScheduleService service;

    /**
     * 메소드명 : list
     * 하는 일  : GET /api/portal/schedules 요청을 받아결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param month 쿼리 파라미터
     * @return 공통 응답(CommonResponse) - List<PersonalScheduleResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/portal/schedules 호출
     * </pre>
     */
    @GetMapping
    public CommonResponse<List<PersonalScheduleResponse>> list(@RequestParam @Pattern(regexp = ValidationPatterns.YEAR_MONTH) String month) {
        log.info("[Controller] PersonalScheduleController.list request");
        return CommonResponse.ok(service.list(month));
    }

    /** 로그인 사용자 소유 일정 상세 조회. */
    @GetMapping("/{id}")
    public CommonResponse<PersonalScheduleResponse> get(@PathVariable @Positive Long id) {
        return CommonResponse.ok(service.get(id));
    }

    /** 기존 개인 일정 테이블의 본인 할 일 목록. */
    @GetMapping("/todos")
    public CommonResponse<PageResponse<PersonalScheduleResponse>> todos(
            @RequestParam(defaultValue = "ALL") @Pattern(regexp = "OPEN|DONE|ALL") String status,
            @RequestParam(name = "due_from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueFrom,
            @RequestParam(name = "due_to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueTo,
            @RequestParam(name = "priority_code", required = false) String priorityCode,
            @RequestParam(required = false) @Size(max = 100) String keyword,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "due_date,asc") @Pattern(regexp = "due_date,asc|due_date,desc") String sort) {
        return CommonResponse.ok(service.todos(status, dueFrom, dueTo, priorityCode, keyword, page, size, sort));
    }
    /**
     * 메소드명 : add
     * 하는 일  : POST /api/portal/schedules 요청을 받아결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - PersonalScheduleResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/portal/schedules 호출
     * </pre>
     */
    @PostMapping
    public CommonResponse<PersonalScheduleResponse> add(@Valid @RequestBody PersonalScheduleRequest request) {
        log.info("[Controller] PersonalScheduleController.add request");
        return CommonResponse.ok(service.add(request));
    }
    /**
     * 메소드명 : toggle
     * 하는 일  : PATCH /api/portal/schedules/{id}/completion 요청을 받아결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param id 경로 변수
     * @return 공통 응답(CommonResponse) - PersonalScheduleResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 PATCH /api/portal/schedules/{id}/completion 호출
     * </pre>
     */
    @PatchMapping("/{id}/completion")
    public CommonResponse<PersonalScheduleResponse> toggle(@PathVariable @Positive Long id) {
        log.info("[Controller] PersonalScheduleController.toggle request");
        return CommonResponse.ok(service.toggle(id));
    }
    /** 달력에서 이동한 본인 일정의 날짜·시간을 저장한다. */
    @PatchMapping("/{id}/date") // 날짜·시간 부분 변경
    public CommonResponse<PersonalScheduleResponse> move(@PathVariable @Positive Long id,
            @Valid @RequestBody PersonalScheduleDateRequest request) {
        log.info("[Controller] PersonalScheduleController.move request");
        return CommonResponse.ok(service.move(id, request));
    }
    /**
     * 메소드명 : delete
     * 하는 일  : DELETE /api/portal/schedules/{id} 요청을 받아결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param id 경로 변수
     * @return 공통 응답(CommonResponse) - Void
     * <pre>
     *  [사용처] 화면(프런트)에서 DELETE /api/portal/schedules/{id} 호출
     * </pre>
     */
    @DeleteMapping("/{id}")
    public CommonResponse<Void> delete(@PathVariable @Positive Long id) {
        log.info("[Controller] PersonalScheduleController.delete request");
        service.delete(id);
        return CommonResponse.ok();
    }
}

/* [코드 리뷰] 인증과 CSRF는 공통 보안 설정에서 처리한다.
 * [초보자 핵심 개념] DTO는 요청 필드를 제한한다. CommonResponse는 공통 응답 형식이다.
 */
