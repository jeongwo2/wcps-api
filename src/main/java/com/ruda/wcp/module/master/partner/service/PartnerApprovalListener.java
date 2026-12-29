package com.ruda.wcp.module.master.partner.service;

import java.util.Map;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.JsonUtils;
import com.ruda.wcp.module.master.partner.dto.PartnerRequests;
import com.ruda.wcp.module.platform.approval.event.ApprovalCompletedEvent;
import com.ruda.wcp.module.platform.approval.event.ApprovalSubmitEvent;
import com.ruda.wcp.module.platform.approval.event.ApprovalWithdrawnEvent;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: PartnerApprovalListener.java
 * 프로그램 목적: 실제 BP_REQ 양식의 상신 및 종료를 거래처 요청과 연결한다.
 * 변경이력: 2026.12.28 기존 전자결재 이벤트 연결
 * ============================================================================
 */
@Component // 결재 트랜잭션 안에서 동기 호출한다.
@RequiredArgsConstructor
public class PartnerApprovalListener {
    private static final String RESOURCE_TYPE = "BP_REQ";
    private final PartnerApplyService service;

    /**
     * [2 단계] 상신 양식의 입력과 실제 문서 권한을 검사하고 서버가 만든 요청 ID로 연결한다.
     * 외부 요청의 resource_id는 신규 연결의 열쇠로 사용하지 않는다.
     */
    @EventListener
    public void onSubmitted(ApprovalSubmitEvent event) {
        if (!RESOURCE_TYPE.equals(event.resourceType())) {
            return;
        }
        Map<String, Object> data = event.formData();
        PartnerApplyService.RequestType type;
        Long partnerId;
        PartnerRequests.Save payload;
        try {
            type = PartnerApplyService.RequestType.valueOf(String.valueOf(data.get("req_type_code")));
            partnerId = data.get("bp_id") == null ? null : Long.valueOf(String.valueOf(data.get("bp_id")));
            payload = JsonUtils.fromJson(JsonUtils.toJson(data.get("partner")), PartnerRequests.Save.class);
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        Object reason = data.get("req_reason");
        Long requestId = service.stage(event.aprvDocId(), type, partnerId, payload, reason instanceof String text ? text : null);
        event.linkResource(requestId.toString());
    }

    @EventListener
    public void onCompleted(ApprovalCompletedEvent event) {
        apply(event.resourceType(), event.resourceId(), event.aprvDocId());
    }

    @EventListener
    public void onWithdrawn(ApprovalWithdrawnEvent event) {
        apply(event.resourceType(), event.resourceId(), event.aprvDocId());
    }

    private void apply(String resourceType, String resourceId, Long documentId) {
        if (!RESOURCE_TYPE.equals(resourceType) || resourceId == null) {
            return;
        }
        long requestId;
        try {
            requestId = Long.parseLong(resourceId);
        } catch (NumberFormatException ex) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        service.apply(requestId, documentId);
    }
}

/*
 * [코드 리뷰] 상신과 마스터 반영은 기존 결재 이벤트를 사용하고 입력·연결 오류를 같은 트랜잭션에서 되돌린다.
 * [핵심 개념] 1) 동기 이벤트 실패는 상신도 롤백한다. 2) 실제 양식·기안자·결재 상태는 서비스가 DB에서 검증한다.
 */
