package com.ruda.wcp.module.support.inquiry.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.module.support.inquiry.InquiryErrorCode;
import com.ruda.wcp.module.support.inquiry.dto.request.InquiryBaseRequest;
import com.ruda.wcp.module.support.inquiry.dto.request.InquiryCancelRequest;
import com.ruda.wcp.module.support.inquiry.dto.request.InquirySearchRequest;
import com.ruda.wcp.module.support.inquiry.dto.request.InquiryUpdateRequest;
import com.ruda.wcp.module.support.inquiry.mapper.InquiryMapper;
import com.ruda.wcp.module.support.inquiry.mapper.InquiryMapper.Action;
import com.ruda.wcp.module.support.inquiry.model.Inquiry;
import com.ruda.wcp.shared.auth.CurrentUserProvider;

/** 서비스의 소유권·상태·권한과 검증 이후 경합 실패를 검증한다. */
@ExtendWith(MockitoExtension.class)
class InquiryServiceTest {
    private static final LocalDateTime VERSION = LocalDateTime.of(2026, 11, 19, 12, 0);
    @Mock private InquiryMapper mapper;
    @Mock private CurrentUserProvider currentUserProvider;
    @InjectMocks private InquiryService service;

    @BeforeEach
    void actor() {
        given(currentUserProvider.getLoginId()).willReturn("requester");
    }

    @Test
    void anonymousPrincipalStopsBeforeDatabaseAccess() {
        given(currentUserProvider.getLoginId()).willThrow(new BusinessException(CommonErrorCode.UNAUTHORIZED));
        assertError(() -> service.getInquiry(1L), CommonErrorCode.UNAUTHORIZED);
        verifyNoInteractions(mapper);
    }

    @Test
    void missingPermissionStopsBeforeInquiryLookup() {
        given(mapper.selectAuthorizedRequester("requester", Action.READ)).willReturn(null);
        assertError(() -> service.getInquiry(1L), CommonErrorCode.FORBIDDEN);
        verify(mapper, never()).selectInquiry(any(), any());
    }

    @Test
    void createDerivesOwnerStatusAndAuditFromAuthentication() {
        given(mapper.selectAuthorizedRequester("requester", Action.CREATE)).willReturn(7L);
        given(mapper.insertInquiry(any())).willAnswer(call -> {
            ((Inquiry) call.getArgument(0)).setInquiryId(1L);
            return 1;
        });
        given(mapper.selectInquiry(7L, 1L)).willReturn(owned());
        var saved = service.createInquiry(request());
        assertThat(saved.id()).isEqualTo(1L);
        assertThat(saved.version()).isEqualTo(VERSION);
        ArgumentCaptor<Inquiry> captor = ArgumentCaptor.forClass(Inquiry.class);
        verify(mapper).insertInquiry(captor.capture());
        Inquiry inserted = captor.getValue();
        assertThat(inserted.getRequesterId()).isEqualTo(7L);
        assertThat(inserted.getStatusCode()).isEqualTo("RECEIVED");
        assertThat(inserted.getCreatedBy()).isEqualTo("requester");
        assertThat(inserted.getUpdatedBy()).isEqualTo("requester");
    }

    @Test
    void unknownRelatedScreenDoesNotInsert() {
        given(mapper.selectAuthorizedRequester("requester", Action.CREATE)).willReturn(7L);
        InquiryBaseRequest request = request();
        request.setRelatedScreenCode("NOT_A_MENU");
        assertError(() -> service.createInquiry(request), CommonErrorCode.INVALID_INPUT);
        verify(mapper, never()).insertInquiry(any());
    }

    @Test
    void missingOwnedRowReturns404BeforeAnyStateCheck() {
        given(mapper.selectAuthorizedRequester("requester", Action.UPDATE)).willReturn(7L);
        assertError(() -> service.updateInquiry(1L, update()), CommonErrorCode.NOT_FOUND);
        assertError(() -> service.cancelInquiry(1L, new InquiryCancelRequest(VERSION)), CommonErrorCode.NOT_FOUND);
        verify(mapper, never()).updateInquiry(any(), any());
        verify(mapper, never()).cancelInquiry(any(), any(), any(), any());
    }

    @Test
    void stateAndStaleVersionAreDistinctConflicts() {
        given(mapper.selectAuthorizedRequester("requester", Action.UPDATE)).willReturn(7L);
        Inquiry row = owned();
        given(mapper.selectInquiry(7L, 1L)).willReturn(row);
        row.setStatusCode("IN_PROGRESS");
        assertError(() -> service.updateInquiry(1L, update()), InquiryErrorCode.INVALID_STATE);
        row.setStatusCode("RECEIVED");
        row.setUpdatedAt(VERSION.plusNanos(1_000_000));
        assertError(() -> service.cancelInquiry(1L, new InquiryCancelRequest(VERSION)), InquiryErrorCode.VERSION_CONFLICT);
        verify(mapper, never()).updateInquiry(any(), any());
        verify(mapper, never()).cancelInquiry(any(), any(), any(), any());
    }

    @Test
    void processingOrVersionRaceAfterReadDoesNotReportSuccess() {
        given(mapper.selectAuthorizedRequester("requester", Action.UPDATE)).willReturn(7L);
        given(mapper.selectInquiry(7L, 1L)).willReturn(owned());
        assertError(() -> service.updateInquiry(1L, update()), InquiryErrorCode.VERSION_CONFLICT);
        assertError(() -> service.cancelInquiry(1L, new InquiryCancelRequest(VERSION)), InquiryErrorCode.VERSION_CONFLICT);
        verify(mapper).updateInquiry(any(Inquiry.class), eq(VERSION));
        verify(mapper).cancelInquiry(7L, 1L, VERSION, "requester");
    }

    @Test
    void listAndCountAlwaysReceiveTheAuthenticatedOwner() {
        given(mapper.selectAuthorizedRequester("requester", Action.READ)).willReturn(7L);
        InquirySearchRequest condition = new InquirySearchRequest();
        service.getInquiries(condition);
        verify(mapper).selectInquiries(7L, condition);
        verify(mapper).countInquiries(7L, condition);
    }

    private InquiryBaseRequest request() {
        InquiryBaseRequest value = new InquiryBaseRequest();
        value.setTypeCode("QUESTION");
        value.setTitle("제목");
        value.setBody("내용");
        return value;
    }

    private InquiryUpdateRequest update() {
        InquiryUpdateRequest value = new InquiryUpdateRequest();
        value.setTypeCode("ERROR");
        value.setTitle("수정");
        value.setBody("내용");
        value.setVersion(VERSION);
        return value;
    }

    private Inquiry owned() {
        Inquiry value = new Inquiry();
        value.setInquiryId(1L);
        value.setRequesterId(7L);
        value.setStatusCode("RECEIVED");
        value.setUpdatedAt(VERSION);
        return value;
    }

    private void assertError(Runnable action, Object expected) {
        assertThatThrownBy(action::run).isInstanceOf(BusinessException.class)
                .extracting(error -> ((BusinessException) error).getErrorCode()).isEqualTo(expected);
    }
}
