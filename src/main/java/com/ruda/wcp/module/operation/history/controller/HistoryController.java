package com.ruda.wcp.module.operation.history.controller;

import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.module.operation.log.dto.request.LogSearchRequest;
import com.ruda.wcp.module.operation.history.dto.request.AdminHistorySearchRequest;
import com.ruda.wcp.module.operation.history.dto.request.TransferSearchRequest;
import com.ruda.wcp.module.operation.history.dto.response.DeptHistoryResponse;
import com.ruda.wcp.module.operation.history.dto.response.MasterChangeResponse;
import com.ruda.wcp.module.operation.history.dto.response.TransferResponse;
import com.ruda.wcp.module.operation.history.dto.response.UserHistoryResponse;
import com.ruda.wcp.module.operation.history.service.HistoryService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.history.controller.HistoryController
 * 프로그램 목적: 변경 이력 조회·기준정보 복원 REST API (/api/operation/...)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "변경 이력")
@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class HistoryController {

    private final HistoryService historyService;

    /**
     * 메소드명 : getUserHistories
     * 하는 일  : GET /api/operation/user-histories 요청을 받아 historyService.getUserHistories 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<UserHistoryResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/operation/user-histories 호출
     * </pre>
     */
    @Operation(summary = "사용자 변경·접속 이력 조회 (keyword: 로그인 ID, code: REGISTER/MODIFY/LOCK/UNLOCK/LOGIN)")
    @GetMapping("/operation/user-histories")
    public CommonResponse<PageResponse<UserHistoryResponse>> getUserHistories(@Valid @ModelAttribute AdminHistorySearchRequest condition) {
        log.info("[Controller] HistoryController.getUserHistories request");
        return CommonResponse.ok(historyService.getUserHistories(condition));
    }

    /**
     * 메소드명 : getDeptHistories
     * 하는 일  : GET /api/operation/dept-histories 요청을 받아 historyService.getDeptHistories 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<DeptHistoryResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/operation/dept-histories 호출
     * </pre>
     */
    @Operation(summary = "조직 개편 이력 조회 (keyword: 부서명, code: CREATE/RENAME/MOVE/CLOSE)")
    @GetMapping("/operation/dept-histories")
    public CommonResponse<PageResponse<DeptHistoryResponse>> getDeptHistories(@Valid @ModelAttribute AdminHistorySearchRequest condition) {
        log.info("[Controller] HistoryController.getDeptHistories request");
        return CommonResponse.ok(historyService.getDeptHistories(condition));
    }

    /**
     * 메소드명 : getTransfers
     * 하는 일  : GET /api/operation/user-transfers 요청을 받아 historyService.getTransfers 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<TransferResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/operation/user-transfers 호출
     * </pre>
     */
    @Operation(summary = "부서 발령·이동 이력 조회")
    @GetMapping("/operation/user-transfers")
    public CommonResponse<PageResponse<TransferResponse>> getTransfers(@Valid @ModelAttribute TransferSearchRequest condition) {
        log.info("[Controller] HistoryController.getTransfers request");
        return CommonResponse.ok(historyService.getTransfers(condition));
    }

    @GetMapping("/admin/users/histories")
    public CommonResponse<PageResponse<UserHistoryResponse>> searchUserHistories(
            @Valid @ModelAttribute AdminHistorySearchRequest condition) {
        return CommonResponse.ok(historyService.searchUserHistories(condition));
    }

    @GetMapping("/admin/departments/histories")
    public CommonResponse<PageResponse<DeptHistoryResponse>> searchDeptHistories(
            @Valid @ModelAttribute AdminHistorySearchRequest condition) {
        return CommonResponse.ok(historyService.searchDeptHistories(condition));
    }

    @GetMapping("/admin/users/{userId}/histories")
    public CommonResponse<PageResponse<UserHistoryResponse>> getHistoriesByUser(
            @PathVariable @Positive Long userId, @Valid @ModelAttribute AdminHistorySearchRequest condition) {
        condition.setUserId(userId);
        return CommonResponse.ok(historyService.searchUserHistories(condition));
    }

    @GetMapping("/admin/departments/{deptId}/histories")
    public CommonResponse<PageResponse<DeptHistoryResponse>> getHistoriesByDepartment(
            @PathVariable @Positive Long deptId, @Valid @ModelAttribute AdminHistorySearchRequest condition) {
        condition.setDeptId(deptId);
        return CommonResponse.ok(historyService.searchDeptHistories(condition));
    }

    @GetMapping("/admin/personnel-histories")
    public CommonResponse<PageResponse<TransferResponse>> getPersonnelHistories(
            @Valid @ModelAttribute AdminHistorySearchRequest condition) {
        return CommonResponse.ok(historyService.getPersonnelHistories(condition));
    }

    /**
     * 메소드명 : getMasterChanges
     * 하는 일  : GET /api/operation/master-change-histories 요청을 받아 historyService.getMasterChanges 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<MasterChangeResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/operation/master-change-histories 호출
     * </pre>
     */
    @Operation(summary = "기준정보 변경 이력 조회 (keyword: 기준 키, code: CODE/POSITION/ORG)")
    @GetMapping("/operation/master-change-histories")
    public CommonResponse<PageResponse<MasterChangeResponse>> getMasterChanges(@Valid @ModelAttribute LogSearchRequest condition) {
        log.info("[Controller] HistoryController.getMasterChanges request");
        return CommonResponse.ok(historyService.getMasterChanges(condition));
    }

    /**
     * 메소드명 : restoreMasterChange
     * 하는 일  : POST /api/operation/master-change-histories/{changeHisId}/restore 요청을 받아 historyService.restoreMasterChange 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param changeHisId 경로 변수
     * @return 공통 응답(CommonResponse) - Void
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/operation/master-change-histories/{changeHisId}/restore 호출
     * </pre>
     */
    @Operation(summary = "기준정보 변경 복원 (공통코드 수정 이력을 이전 값으로)")
    @PostMapping("/operation/master-change-histories/{changeHisId}/restore")
    public CommonResponse<Void> restoreMasterChange(@PathVariable @Positive Long changeHisId) {
        log.info("[Controller] HistoryController.restoreMasterChange request");
        historyService.restoreMasterChange(changeHisId);
        return CommonResponse.ok();
    }
}

/* ============================================================================
 * [코드 리뷰] 이력 컨트롤러(/api/operation). 사용자·조직·발령·기준정보 변경 이력 조회와 기준정보 복원.
 * - 사용처: 변경 이력 조회 화면. 인가(관리자·작성자·소유자)는 Service 가 서버에서 판단한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 컨트롤러는 얇게: 요청 검증(@Valid·@Positive)과 응답 변환만 하고 업무 판단은 Service 에 둔다.
 * 2) @Valid 와 서버 검증: 화면 검증이 있어도 서버에서 Bean Validation 으로 다시 검사한다(우회 방지).
 * ============================================================================
 */
