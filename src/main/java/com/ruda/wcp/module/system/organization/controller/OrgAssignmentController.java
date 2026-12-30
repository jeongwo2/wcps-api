package com.ruda.wcp.module.system.organization.controller;

import lombok.extern.slf4j.Slf4j;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.module.system.organization.dto.admin.OrgDtos;
import com.ruda.wcp.module.system.organization.service.OrgAssignmentService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.organization.controller.OrgAssignmentController
 * 프로그램 목적: 겸직 관리·부서 책임자 지정 REST API(/api/admin/concurrent-posts, /api/admin/dept-managers) 요청을 Service 로 전달한다.
 *  - 책임      : 요청 검증과 응답 변환만 한다. 최고관리자 인가와 기간·중복 규칙은 Service 가 판단한다.
 *  - 사용처    : 겸직 관리 화면, 조직·부서 관리의 책임자 지정
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "관리자 - 겸직·부서 책임자")
@Slf4j
@RestController // JSON 응답 Controller
@RequestMapping("/api/admin")
@Validated // @RequestParam·@PathVariable 제약 검증 활성화
@RequiredArgsConstructor // final 필드 생성자 주입
public class OrgAssignmentController {

    private final OrgAssignmentService service;

    /**
     * 메소드명 : getConcurrentPosts
     * 하는 일  : GET /api/admin/concurrent-posts 요청을 받아결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param userId 쿼리 파라미터
     * @param deptId 쿼리 파라미터
     * @param activeOnly 쿼리 파라미터
     * @return 공통 응답(CommonResponse) - List<OrgDtos.Concurrent>
     * <pre>
     *  [사용처] 인사발령 관리의 겸직 탭에서 GET /api/admin/concurrent-posts 호출
     * </pre>
     */
    @Operation(summary = "겸직 목록(사용자·부서 필터, 현재 적용만 선택)")
    @GetMapping("/concurrent-posts")
    public CommonResponse<List<OrgDtos.Concurrent>> getConcurrentPosts(@RequestParam(required = false) @Positive Long userId,
            @RequestParam(required = false) @Positive Long deptId, @RequestParam(defaultValue = "false") boolean activeOnly) {
        log.info("[Controller] OrgAssignmentController.getConcurrentPosts request");
        return CommonResponse.ok(service.getConcurrentPosts(userId, deptId, activeOnly));
    }

    /**
     * 메소드명 : createConcurrentPost
     * 하는 일  : POST /api/admin/concurrent-posts 요청을 받아결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - OrgDtos.Concurrent
     * <pre>
     *  [사용처] 인사발령 관리의 겸직 탭에서 POST /api/admin/concurrent-posts 호출
     * </pre>
     */
    @Operation(summary = "겸직 등록(기간이 겹치는 같은 사용자·부서 중복 거부)")
    @PostMapping("/concurrent-posts")
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<OrgDtos.Concurrent> createConcurrentPost(@Valid @RequestBody OrgDtos.ConcurrentCreate request) {
        log.info("[Controller] OrgAssignmentController.createConcurrentPost request");
        return CommonResponse.ok(service.createConcurrentPost(request));
    }

    /**
     * 메소드명 : updateConcurrentPost
     * 하는 일  : PUT /api/admin/concurrent-posts/{concId} 요청을 받아결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param concId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - OrgDtos.Concurrent
     * <pre>
     *  [사용처] 인사발령 관리의 겸직 탭에서 PUT /api/admin/concurrent-posts/{concId} 호출
     * </pre>
     */
    @Operation(summary = "겸직 수정(직책·기간·비고)")
    @PutMapping("/concurrent-posts/{concId}")
    public CommonResponse<OrgDtos.Concurrent> updateConcurrentPost(@PathVariable @Positive Long concId,
            @Valid @RequestBody OrgDtos.ConcurrentUpdate request) {
        log.info("[Controller] OrgAssignmentController.updateConcurrentPost request");
        return CommonResponse.ok(service.updateConcurrentPost(concId, request));
    }

    /**
     * 메소드명 : deleteConcurrentPost
     * 하는 일  : DELETE /api/admin/concurrent-posts/{concId} 요청을 받아결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param concId 경로 변수
     * @return 공통 응답(CommonResponse) - Void
     * <pre>
     *  [사용처] 인사발령 관리의 겸직 탭에서 DELETE /api/admin/concurrent-posts/{concId} 호출
     * </pre>
     */
    @Operation(summary = "겸직 삭제(사용 안 함 처리)")
    @DeleteMapping("/concurrent-posts/{concId}")
    public CommonResponse<Void> deleteConcurrentPost(@PathVariable @Positive Long concId) {
        log.info("[Controller] OrgAssignmentController.deleteConcurrentPost request");
        service.deleteConcurrentPost(concId);
        return CommonResponse.ok();
    }

    /**
     * 메소드명 : getDeptManagers
     * 하는 일  : GET /api/admin/dept-managers 요청을 받아결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param deptId 쿼리 파라미터
     * @param activeOnly 쿼리 파라미터
     * @return 공통 응답(CommonResponse) - List<OrgDtos.Manager>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/admin/dept-managers 호출
     * </pre>
     */
    @Operation(summary = "부서 책임자 목록(부서 필터, 현재 적용만 선택)")
    @GetMapping("/dept-managers")
    public CommonResponse<List<OrgDtos.Manager>> getDeptManagers(@RequestParam(required = false) @Positive Long deptId,
            @RequestParam(defaultValue = "false") boolean activeOnly) {
        log.info("[Controller] OrgAssignmentController.getDeptManagers request");
        return CommonResponse.ok(service.getDeptManagers(deptId, activeOnly));
    }

    /**
     * 메소드명 : createDeptManager
     * 하는 일  : POST /api/admin/dept-managers 요청을 받아결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - OrgDtos.Manager
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/admin/dept-managers 호출
     * </pre>
     */
    @Operation(summary = "부서 책임자 지정(부서장은 기간당 1명)")
    @PostMapping("/dept-managers")
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<OrgDtos.Manager> createDeptManager(@Valid @RequestBody OrgDtos.ManagerCreate request) {
        log.info("[Controller] OrgAssignmentController.createDeptManager request");
        return CommonResponse.ok(service.createDeptManager(request));
    }

    /**
     * 메소드명 : releaseDeptManager
     * 하는 일  : DELETE /api/admin/dept-managers/{managerId} 요청을 받아결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param managerId 경로 변수
     * @return 공통 응답(CommonResponse) - Void
     * <pre>
     *  [사용처] 화면(프런트)에서 DELETE /api/admin/dept-managers/{managerId} 호출
     * </pre>
     */
    @Operation(summary = "부서 책임자 해제")
    @DeleteMapping("/dept-managers/{managerId}")
    public CommonResponse<Void> releaseDeptManager(@PathVariable @Positive Long managerId) {
        log.info("[Controller] OrgAssignmentController.releaseDeptManager request");
        service.releaseDeptManager(managerId);
        return CommonResponse.ok();
    }
}

/* ============================================================================
 * [코드 리뷰] 겸직·책임자 컨트롤러. 데이터 흐름: 요청 → 검증 → OrgAssignmentService → CommonResponse.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 같은 경로 계열(/api/admin)에 기능별 주소(concurrent-posts, dept-managers)를 나눠 REST 자원 단위로 표현한다.
 * 2) DELETE 는 삭제 요청이지만 서버는 사용 여부만 바꾼다. 클라이언트는 "없어진 것처럼" 보이면 된다.
 * ============================================================================
 */
