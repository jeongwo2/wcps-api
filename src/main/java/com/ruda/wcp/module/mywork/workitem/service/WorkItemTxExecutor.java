package com.ruda.wcp.module.mywork.workitem.service;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.module.mywork.workitem.WorkItemErrorCode;
import com.ruda.wcp.module.mywork.workitem.dto.response.WorkItemResponses.ActionResult;
import com.ruda.wcp.module.platform.approval.dto.request.ApprovalDecisionRequest;
import com.ruda.wcp.module.platform.approval.dto.response.ApprovalResponse;
import com.ruda.wcp.module.platform.approval.dto.response.ApprovalSubmitResponse;
import com.ruda.wcp.module.platform.approval.service.ApprovalService;
import com.ruda.wcp.global.security.CurrentUserProvider;
import com.ruda.wcp.global.security.UserIdResolver;

import lombok.RequiredArgsConstructor;

/**
 * 결재 1건을 처리하는 실행기. 일괄승인이 건마다 독립 트랜잭션(REQUIRES_NEW)을 쓸 수 있도록 별도 빈으로 둔다(자기 호출 방지).
 * 셀프 승인(직무분리)은 여기서 한 번 더 서버 검증한다. 실제 상태 전이·낙관적 잠금·원천 업무 이벤트는 ApprovalService.decide 가 담당한다.
 */
@Component
@RequiredArgsConstructor
public class WorkItemTxExecutor {

    private final ApprovalService approvalService;
    private final CurrentUserProvider currentUserProvider;
    private final UserIdResolver userIdResolver;

    /** 호출자 트랜잭션에 참여하는 단건 처리 */
    @Transactional
    public ActionResult decide(Long workItemId, String decision, String comment, Long version) {
        return process(workItemId, decision, comment, version);
    }

    /** 건별 독립 트랜잭션(일괄승인용): 한 건 실패가 다른 건을 롤백하지 않는다. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public ActionResult decideIsolated(Long workItemId, String decision, String comment, Long version) {
        return process(workItemId, decision, comment, version);
    }

    private ActionResult process(Long workItemId, String decision, String comment, Long version) {
        Long me = userIdResolver.requireUserId(currentUserProvider.getLoginId());
        ApprovalResponse doc = approvalService.getDetail(workItemId); // 기안자·결재선 구성원만 조회 가능(아니면 404)
        if (me.equals(doc.drafter())) {
            throw new BusinessException(WorkItemErrorCode.SELF_APPROVAL_NOT_ALLOWED);
        }
        Long useVersion = version != null ? version : doc.version();
        ApprovalSubmitResponse result = approvalService.decide(workItemId, new ApprovalDecisionRequest(decision, comment, useVersion));
        String status = "PROGRESS".equals(result.status()) ? "IN_PROGRESS" : result.status(); // 설계서 상태명
        return new ActionResult(workItemId, status, result.version());
    }
}
