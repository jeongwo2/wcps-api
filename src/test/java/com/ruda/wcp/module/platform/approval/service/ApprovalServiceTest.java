package com.ruda.wcp.module.platform.approval.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.module.platform.approval.ApprovalErrorCode;
import com.ruda.wcp.module.platform.approval.dto.request.ApprovalDecisionRequest;
import com.ruda.wcp.module.platform.approval.dto.request.ApprovalSubmitRequest;
import com.ruda.wcp.module.platform.approval.mapper.ApprovalMapper;
import com.ruda.wcp.module.platform.approval.model.ApprovalDocument;
import com.ruda.wcp.module.platform.approval.model.ApprovalLine;
import com.ruda.wcp.shared.auth.CurrentUserProvider;
import com.ruda.wcp.shared.auth.UserIdResolver;

@ExtendWith(MockitoExtension.class)
class ApprovalServiceTest {
    @Mock
    private ApprovalMapper approvalMapper;
    @Mock
    private CurrentUserProvider currentUserProvider;
    @Mock
    private UserIdResolver userIdResolver;
    @Mock
    private org.springframework.context.ApplicationEventPublisher eventPublisher;
    @InjectMocks
    private ApprovalService approvalService;

    @Test
    void submitCreatesOrderedLinesAndAuditUser() {
        given(currentUserProvider.getLoginId()).willReturn("drafter");
        given(userIdResolver.requireUserId("drafter")).willReturn(10L);
        given(approvalMapper.countActiveUsers(List.of(20L, 30L))).willReturn(2);
        willAnswer(call -> {
            call.<ApprovalDocument>getArgument(0).setAprvDocId(100L);
            return 1;
        }).given(approvalMapper).insertDocument(any());
        ApprovalSubmitRequest request = request(false, List.of(20L, 30L));

        var response = approvalService.submit(request);

        ArgumentCaptor<ApprovalDocument> document = ArgumentCaptor.forClass(ApprovalDocument.class);
        ArgumentCaptor<ApprovalLine> lines = ArgumentCaptor.forClass(ApprovalLine.class);
        verify(approvalMapper).insertDocument(document.capture());
        verify(approvalMapper, org.mockito.Mockito.times(2)).insertLine(lines.capture());
        assertThat(document.getValue().getStatusCode()).isEqualTo("PROGRESS");
        assertThat(document.getValue().getCreatedBy()).isEqualTo("drafter");
        assertThat(lines.getAllValues()).extracting(ApprovalLine::getStepNo).containsExactly(1, 2);
        assertThat(response.id()).isEqualTo(100L);
    }

    @Test
    void submitRequiresLineWhenNotDraft() {
        given(currentUserProvider.getLoginId()).willReturn("drafter");
        given(userIdResolver.requireUserId("drafter")).willReturn(10L);

        assertThatThrownBy(() -> approvalService.submit(request(false, List.of())))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(CommonErrorCode.INVALID_INPUT);
        verify(approvalMapper, never()).insertDocument(any());
    }

    @Test
    void decideRejectsUserWhoIsNotCurrentApprover() {
        given(currentUserProvider.getLoginId()).willReturn("other");
        given(userIdResolver.requireUserId("other")).willReturn(30L);
        given(approvalMapper.selectDocument(100L)).willReturn(Optional.of(document(100L, 0L)));
        ApprovalLine current = new ApprovalLine();
        current.setApproverId(20L);
        given(approvalMapper.selectCurrentLine(100L)).willReturn(Optional.of(current));

        assertThatThrownBy(() -> approvalService.decide(100L,
                new ApprovalDecisionRequest("APPROVE", "", 0L)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ApprovalErrorCode.NOT_CURRENT_APPROVER);
        verify(approvalMapper, never()).updateLineDecision(any(), any(), any(), any());
    }

    @Test
    void decideCompletesDocumentWhenLastApproverApproves() {
        given(currentUserProvider.getLoginId()).willReturn("approver");
        given(userIdResolver.requireUserId("approver")).willReturn(20L);
        given(approvalMapper.selectDocument(100L)).willReturn(Optional.of(document(100L, 2L)));
        ApprovalLine current = new ApprovalLine();
        current.setAprvLineId(200L);
        current.setApproverId(20L);
        given(approvalMapper.selectCurrentLine(100L)).willReturn(Optional.of(current), Optional.empty());
        given(approvalMapper.updateLineDecision(200L, 20L, "APPROVE", "동의")).willReturn(1);
        given(approvalMapper.updateDocumentStatus(100L, "APPROVED", 2L, "approver")).willReturn(1);

        var response = approvalService.decide(100L,
                new ApprovalDecisionRequest("APPROVE", " 동의 ", 2L));

        assertThat(response.status()).isEqualTo("APPROVED");
    }

    private static ApprovalSubmitRequest request(boolean draft, List<Long> line) {
        ApprovalSubmitRequest request = new ApprovalSubmitRequest();
        request.setType("WORK");
        request.setTitle("업무 요청");
        request.setContent("검토해 주세요.");
        request.setDraft(draft);
        request.setLine(line);
        return request;
    }

    private static ApprovalDocument document(Long id, Long version) {
        ApprovalDocument document = new ApprovalDocument();
        document.setAprvDocId(id);
        document.setStatusCode("PROGRESS");
        document.setVersion(version);
        return document;
    }
}
