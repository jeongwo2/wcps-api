package com.ruda.wcp.module.mywork.workitem.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.module.mywork.workitem.WorkItemErrorCode;
import com.ruda.wcp.module.mywork.workitem.dto.request.WorkItemApproveRequest;
import com.ruda.wcp.module.mywork.workitem.dto.request.WorkItemBatchRequest;
import com.ruda.wcp.module.mywork.workitem.dto.request.WorkItemRejectRequest;
import com.ruda.wcp.module.mywork.workitem.dto.request.WorkItemSearchRequest;
import com.ruda.wcp.module.mywork.workitem.dto.response.WorkItemResponses.ActionResult;
import com.ruda.wcp.module.mywork.workitem.dto.response.WorkItemResponses.BatchItem;
import com.ruda.wcp.module.mywork.workitem.dto.response.WorkItemResponses.BatchResult;
import com.ruda.wcp.module.mywork.workitem.dto.response.WorkItemResponses.Detail;
import com.ruda.wcp.module.mywork.workitem.dto.response.WorkItemResponses.ListItem;
import com.ruda.wcp.module.mywork.workitem.dto.response.WorkItemResponses.Summary;
import com.ruda.wcp.module.mywork.workitem.mapper.WorkItemMapper;
import com.ruda.wcp.module.platform.approval.dto.response.ApprovalResponse;
import com.ruda.wcp.module.platform.approval.service.ApprovalService;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.security.CurrentUserProvider;
import com.ruda.wcp.global.security.UserIdResolver;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.mywork.workitem.service.WorkItemService
 * 프로그램 목적: 내 결재·처리함(PM_DSH_0102) - 결재 엔진(platform.approval) 위의 통합 작업함 조회·처리 파사드
 *  - 결재대기(APPROVAL) = 내 순서가 된 진행 중 문서, 내 요청현황(REQUEST) = 내가 상신한 문서
 *  - 업무처리(TASK)는 설계서에 후속 실행 대상·담당자 컬럼이 정의되지 않아 빈 목록(0건)을 돌려준다 [확인 필요]
 *  - 승인·반려는 ApprovalService.decide 에 위임하고, 이 클래스는 셀프 승인 차단과 일괄 처리 오케스트레이션만 한다.
 * 변경이력: 2026.12.14  WCPS    최초작성
 * ============================================================================
 */
@Slf4j
@Service // 업무 서비스
@Transactional(readOnly = true) // 조회 기본, 처리는 WorkItemTxExecutor 가 자체 트랜잭션을 연다
@RequiredArgsConstructor // final 필드 생성자 주입
public class WorkItemService {

    private static final String ROLE_APPROVAL = "APPROVAL";
    private static final String ROLE_TASK = "TASK";
    private static final String DECISION_APPROVE = "APPROVE";
    private static final String DECISION_REJECT = "REJECT";
    private static final String RESULT_SUCCESS = "SUCCESS";
    private static final String RESULT_FAILED = "FAILED";
    private static final int BATCH_MAX = 50;
    private static final String GENERIC_FAIL_MESSAGE = "처리 중 오류가 발생했습니다.";

    private final WorkItemMapper workItemMapper;
    private final ApprovalService approvalService;
    private final WorkItemTxExecutor txExecutor;
    private final CurrentUserProvider currentUserProvider;
    private final UserIdResolver userIdResolver;

    /**
     * 메소드명 : getWorkItemSummary
     * 하는 일  : 탭별 미처리 건수(배지). task 는 후속 실행 API 미정의로 0.
     * @throws BusinessException WIT_002 요청기간 역전
     * <pre>[사용처] WorkItemController.getSummary</pre>
     */
    public Summary getWorkItemSummary(WorkItemSearchRequest condition) {
        validatePeriod(condition);
        CamelHashMap row = workItemMapper.selectSummary(currentUserId(), condition);
        return new Summary(row.getLong("approvalCnt", 0L), 0L, row.getLong("requestCnt", 0L));
    }

    /**
     * 메소드명 : getWorkItems
     * 하는 일  : 역할 탭별 목록을 페이징 조회한다. 결재대기 탭은 처리상태 조건과 상관없이 내 순서 문서만 반환한다.
     * <pre>[사용처] WorkItemController.getWorkItems</pre>
     */
    public PageResponse<ListItem> getWorkItems(WorkItemSearchRequest condition) {
        validatePeriod(condition);
        if (ROLE_TASK.equals(condition.getRoleType())) {
            return PageResponse.of(List.of(), 0L, condition);
        }
        Long userId = currentUserId();
        boolean waiting = ROLE_APPROVAL.equals(condition.getRoleType());
        long total = waiting ? workItemMapper.countWaiting(userId, condition) : workItemMapper.countMine(userId, condition);
        return PageResponse.ofLoaded(total, condition, () -> (waiting
                ? workItemMapper.selectWaiting(userId, condition) : workItemMapper.selectMine(userId, condition))
                .stream().map(ListItem::from).toList());
    }

    /**
     * 메소드명 : getWorkItemDetail
     * 하는 일  : 문서 상세(결재선·의견 포함). 기안자와 결재선 구성원만 볼 수 있다(아니면 404). actionable 은 지금 내가 처리할 차례인지.
     * <pre>[사용처] WorkItemController.getDetail</pre>
     */
    public Detail getWorkItemDetail(Long workItemId) {
        ApprovalResponse doc = approvalService.getDetail(workItemId);
        Long me = currentUserId();
        boolean actionable = "PROGRESS".equals(doc.status()) && !me.equals(doc.drafter()) && isMyTurn(doc, me);
        return new Detail(doc, actionable);
    }

    /** 단건 승인 - 사용처: WorkItemController.approve */
    public ActionResult approveWorkItem(Long workItemId, WorkItemApproveRequest request) {
        return txExecutor.decide(workItemId, DECISION_APPROVE, request.comment(), request.version());
    }

    /** 단건 반려 - 사유 필수(검증은 DTO @NotBlank + 결재 엔진 APR_005) */
    public ActionResult rejectWorkItem(Long workItemId, WorkItemRejectRequest request) {
        return txExecutor.decide(workItemId, DECISION_REJECT, request.reason().trim(), request.version());
    }

    /**
     * 메소드명 : batchApproveWorkItems
     * 하는 일  : 1~50건을 문서번호 오름차순으로 건마다 독립 트랜잭션(REQUIRES_NEW)에서 승인한다. 한 건 실패가 다른 건을 롤백하지 않는다.
     * @throws BusinessException WIT_003 건수 범위 위반
     * <pre>[사용처] WorkItemController.batchApprove</pre>
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED) // 건별 트랜잭션은 executor 가 연다
    public BatchResult batchApproveWorkItems(WorkItemBatchRequest request) {
        List<Long> ids = request.workItemIds().stream().distinct().sorted().toList(); // 고정 순서로 처리해 교착 가능성을 줄인다
        if (ids.isEmpty() || ids.size() > BATCH_MAX) {
            throw new BusinessException(WorkItemErrorCode.BATCH_SIZE_INVALID);
        }
        List<BatchItem> results = new ArrayList<>();
        for (Long id : ids) {
            results.add(approveOneIsolated(id, request.batchComment()));
        }
        int success = (int) results.stream().filter(r -> RESULT_SUCCESS.equals(r.result())).count();
        log.info("[작업함] 일괄승인 완료: total={}, success={}", ids.size(), success);
        return new BatchResult(ids.size(), success, ids.size() - success, results);
    }

    private BatchItem approveOneIsolated(Long id, String comment) {
        try {
            txExecutor.decideIsolated(id, DECISION_APPROVE, comment, null);
            return new BatchItem(id, RESULT_SUCCESS, null, null);
        } catch (BusinessException e) {
            return new BatchItem(id, RESULT_FAILED, e.getErrorCode().getCode(), e.getErrorCode().getMessage());
        } catch (RuntimeException e) {
            log.warn("[작업함] 일괄승인 건 처리 실패: workItemId={}", id, e); // 원인은 로그에만, 응답에는 일반 문구
            return new BatchItem(id, RESULT_FAILED, null, GENERIC_FAIL_MESSAGE);
        }
    }

    /** 결재선에서 내가 미처리 결재자이고 앞 순서가 모두 끝났는지 */
    private boolean isMyTurn(ApprovalResponse doc, Long me) {
        for (ApprovalResponse.Line line : doc.line()) {
            if ("CC".equals(line.type()) || line.decision() != null || "SKIP".equals(line.status())) {
                continue; // 참조·처리 완료·전결 생략은 순서에서 제외
            }
            return me.equals(line.id()); // 처음 만나는 미처리 결재자가 현재 차례
        }
        return false;
    }

    private void validatePeriod(WorkItemSearchRequest condition) {
        if (condition.getEffectiveFrom().isAfter(condition.getEffectiveTo())) {
            throw new BusinessException(WorkItemErrorCode.INVALID_PERIOD);
        }
    }

    private Long currentUserId() {
        return userIdResolver.requireUserId(currentUserProvider.getLoginId());
    }
}
