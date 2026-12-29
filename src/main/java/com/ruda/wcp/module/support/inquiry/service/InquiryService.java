package com.ruda.wcp.module.support.inquiry.service;

import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.api.SaveResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.support.inquiry.InquiryErrorCode;
import com.ruda.wcp.module.support.inquiry.dto.request.InquiryBaseRequest;
import com.ruda.wcp.module.support.inquiry.dto.request.InquiryCancelRequest;
import com.ruda.wcp.module.support.inquiry.dto.request.InquiryCloseRequest;
import com.ruda.wcp.module.support.inquiry.dto.request.InquirySearchRequest;
import com.ruda.wcp.module.support.inquiry.dto.request.InquiryUpdateRequest;
import com.ruda.wcp.module.support.inquiry.dto.response.InquiryDetailResponse;
import com.ruda.wcp.module.support.inquiry.dto.response.InquiryListResponse;
import com.ruda.wcp.module.support.inquiry.mapper.InquiryMapper;
import com.ruda.wcp.module.support.inquiry.mapper.InquiryMapper.Action;
import com.ruda.wcp.module.support.inquiry.model.Inquiry;
import com.ruda.wcp.global.security.CurrentUserProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.support.inquiry.service.InquiryService
 * 프로그램 목적: CMN_HELP 본인 문의 기능. 관리자의 타인 조회나 답변 기능은 제공하지 않는다.
 * 주요 기능: 권한·소유권·상태·버전 검증 / 코딩 순서: 기능 권한 → 본인 데이터 → 업무 조건 → 영속화
 * 변경이력: 2026.11.19 WCPS 최초작성
 * ============================================================================
 */
@Service // 문의 업무 Bean
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true) // 조회 기본 트랜잭션
public class InquiryService {
    private static final String RECEIVED = "RECEIVED";
    private static final String ANSWERED = "ANSWERED";
    private final InquiryMapper mapper;
    private final CurrentUserProvider currentUserProvider;

    @com.fasterxml.jackson.databind.annotation.JsonNaming(com.fasterxml.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Summary(long total, long received, long inProgress, long answered,
            long canceled, Long closed, Long newReply) { }

    public Summary getSummary() {
        CamelHashMap row = mapper.selectOwnedSummary(requireRequester(Action.READ));
        return new Summary(row.getLong("total"), row.getLong("received"),
                row.getLong("inProgress"), row.getLong("answered"), row.getLong("canceled"), row.getLong("closed"), null);
    }

    /**
     * 메소드명: getInquiries / 하는 일: [2 단계] 기능 권한 확인 후 본인 목록·건수만 조회한다.
     * @param condition 검색·페이징
     * @return 본인 문의 페이지
     * @throws BusinessException COM_401 미인증, COM_403 조회 권한 없음
     * [사용처] InquiryController
     */
    public PageResponse<InquiryListResponse> getInquiries(InquirySearchRequest condition) {
        Long requesterId = requireRequester(Action.READ);
        return PageResponse.of(mapper.selectInquiries(requesterId, condition).stream().map(InquiryListResponse::from).toList(),
                mapper.countInquiries(requesterId, condition), condition);
    }

    /**
     * 메소드명: getInquiry / 하는 일: [2 단계] 타인 ID와 없는 ID를 동일하게 숨긴다.
     * @param inquiryId 문의 ID
     * @return 상세와 공개 답변
     * @throws BusinessException COM_404 타인 또는 없는 문의, COM_403 조회 권한 없음
     * [사용처] InquiryController
     */
    public InquiryDetailResponse getInquiry(Long inquiryId) {
        return InquiryDetailResponse.from(findOwned(requireRequester(Action.READ), inquiryId));
    }

    /**
     * 메소드명: createInquiry / 하는 일: [2 단계] 소유자·초기 상태·감사를 서버에서 결정한다.
     * @param request 등록 허용 필드
     * @return ID와 다음 변경용 버전
     * @throws BusinessException COM_400 존재하지 않는 화면, COM_403 등록 권한 없음
     * [사용처] InquiryController
     */
    @Transactional // 등록과 결과 조회를 하나로 처리
    public SaveResponse createInquiry(InquiryBaseRequest request) {
        Long requesterId = requireRequester(Action.CREATE);
        validateScreen(request.getRelatedScreenCode());
        Inquiry value = request.toModel();
        value.setRequesterId(requesterId);
        value.setStatusCode(RECEIVED);
        value.markCreatedBy(currentUserProvider.getLoginId());
        mapper.insertInquiry(value);
        log.info("[문의] 등록 완료: inquiryId={}", value.getInquiryId());
        return saved(findOwned(requesterId, value.getInquiryId()));
    }

    /**
     * 메소드명: updateInquiry / 하는 일: [3 단계] 소유권·접수 상태·버전을 확인하고 원자적으로 수정한다.
     * @param inquiryId 문의 ID
     * @param request 수정 항목과 version
     * @return 새 버전
     * @throws BusinessException COM_404 소유 아님, INQ_001 상태 불가, INQ_002 동시 수정
     * [사용처] InquiryController
     */
    @Transactional // 경쟁 요청은 SQL의 상태·버전 조건으로 재검증
    public SaveResponse updateInquiry(Long inquiryId, InquiryUpdateRequest request) {
        Long requesterId = requireRequester(Action.UPDATE);
        // [1 단계] 소유 확인을 먼저 해 타인 문서의 상태나 버전을 노출하지 않는다.
        requireEditable(findOwned(requesterId, inquiryId), request.getVersion());
        validateScreen(request.getRelatedScreenCode());
        Inquiry value = request.toModel();
        value.setInquiryId(inquiryId);
        value.setRequesterId(requesterId);
        value.markUpdatedBy(currentUserProvider.getLoginId());
        // [2 단계] 검증 직후 처리 상태가 바뀌어도 SQL이 덮어쓰기를 막는다.
        if (mapper.updateInquiry(value, request.getVersion()) != 1) {
            throw new BusinessException(InquiryErrorCode.VERSION_CONFLICT);
        }
        log.info("[문의] 수정 완료: inquiryId={}", inquiryId);
        return saved(findOwned(requesterId, inquiryId));
    }

    /**
     * 메소드명: cancelInquiry / 하는 일: [3 단계] 접수 문의만 버전을 비교해 소프트 취소한다.
     * @param inquiryId 문의 ID
     * @param request 기존 버전
     * @return 새 버전
     * @throws BusinessException COM_404 소유 아님, INQ_001 상태 불가, INQ_002 동시 수정
     * [사용처] InquiryController
     */
    @Transactional // 물리 삭제하지 않음
    public SaveResponse cancelInquiry(Long inquiryId, InquiryCancelRequest request) {
        Long requesterId = requireRequester(Action.UPDATE);
        requireEditable(findOwned(requesterId, inquiryId), request.version());
        if (mapper.cancelInquiry(requesterId, inquiryId, request.version(), currentUserProvider.getLoginId()) != 1) {
            throw new BusinessException(InquiryErrorCode.VERSION_CONFLICT);
        }
        log.info("[문의] 취소 완료: inquiryId={}", inquiryId);
        return saved(findOwned(requesterId, inquiryId));
    }

    /**
     * 메소드명: closeInquiry / 하는 일: [3 단계] 답변 완료 문의만 버전을 비교해 종료(해결 처리)한다. 답변 내용은 보존한다.
     * @param inquiryId 문의 ID
     * @param request 기존 버전
     * @return 새 버전
     * @throws BusinessException COM_404 소유 아님, INQ_003 답변 완료 아님, INQ_002 동시 수정
     * [사용처] InquiryController
     */
    @Transactional // 물리 삭제하지 않음
    public SaveResponse closeInquiry(Long inquiryId, InquiryCloseRequest request) {
        Long requesterId = requireRequester(Action.UPDATE);
        Inquiry value = findOwned(requesterId, inquiryId);
        if (!ANSWERED.equals(value.getStatusCode())) throw new BusinessException(InquiryErrorCode.NOT_CLOSABLE);
        if (!value.getUpdatedAt().equals(request.version())
                || mapper.closeInquiry(requesterId, inquiryId, request.version(), currentUserProvider.getLoginId()) != 1) {
            throw new BusinessException(InquiryErrorCode.VERSION_CONFLICT);
        }
        log.info("[문의] 종료 완료: inquiryId={}", inquiryId);
        return saved(findOwned(requesterId, inquiryId));
    }

    /**
     * 메소드명 : requireRequester
     * 하는 일  : 로그인 사용자가 해당 행위(Action)를 할 수 있는 문의 작성자 정보를 찾는다. 권한이 없으면 거부한다.
     * @param action 수행하려는 문의 행위
     * @return 문의 작성자(요청자) PK
     * @throws BusinessException COM_403 권한 없음
     * <pre>
     *  [사용처] 문의 등록·수정·취소·조회 메서드
     * </pre>
     */
    private Long requireRequester(Action action) {
        Long requesterId = mapper.selectAuthorizedRequester(currentUserProvider.getLoginId(), action);
        if (requesterId == null) throw new BusinessException(CommonErrorCode.FORBIDDEN);
        return requesterId;
    }

    /**
     * 메소드명 : findOwned
     * 하는 일  : 요청자 본인의 문의 1건을 조회한다. 다른 사람의 문의이거나 없으면 404 로 처리해 존재 여부를 숨긴다(IDOR 방어).
     * @param requesterId 요청자 PK
     * @param inquiryId 문의 PK
     * @return 문의
     * @throws BusinessException COM_404
     * <pre>
     *  [사용처] 문의 수정·취소·상세 조회
     * </pre>
     */
    private Inquiry findOwned(Long requesterId, Long inquiryId) {
        Inquiry value = mapper.selectInquiry(requesterId, inquiryId);
        if (value == null) throw new BusinessException(CommonErrorCode.NOT_FOUND);
        return value;
    }

    /**
     * 메소드명 : validateScreen
     * 하는 일  : 관련 화면 코드가 있으면 실제 존재하는 메뉴인지 확인한다. 비어 있으면 검사하지 않는다.
     * @param screenCode 관련 화면(메뉴) 코드(선택)
     * @throws BusinessException COM_400 없는 화면 코드
     * <pre>
     *  [사용처] 문의 등록·수정
     * </pre>
     */
    private void validateScreen(String screenCode) {
        if (screenCode != null && !screenCode.isEmpty() && mapper.countRelatedScreen(screenCode) == 0) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
    }

    /**
     * 메소드명 : requireEditable
     * 하는 일  : 수정·취소할 수 있는 문의인지 확인한다. 접수 상태만 가능하고, 화면이 가진 버전이 최신이어야 한다(낙관적 잠금).
     * @param value 문의
     * @param version 화면이 가진 버전(updated_at)
     * @throws BusinessException INVALID_STATE 접수 상태 아님, VERSION_CONFLICT 버전 충돌
     * <pre>
     *  [사용처] 문의 수정·취소
     * </pre>
     */
    private void requireEditable(Inquiry value, LocalDateTime version) {
        if (!RECEIVED.equals(value.getStatusCode())) throw new BusinessException(InquiryErrorCode.INVALID_STATE);
        if (!value.getUpdatedAt().equals(version)) throw new BusinessException(InquiryErrorCode.VERSION_CONFLICT);
    }

    /**
     * 메소드명 : saved
     * 하는 일  : 저장 결과(PK 와 새 버전)를 공통 저장 응답으로 만든다.
     * @param value 저장된 문의
     * @return 문의 PK 와 버전
     * <pre>
     *  [사용처] 문의 등록·수정
     * </pre>
     */
    private SaveResponse saved(Inquiry value) {
        return new SaveResponse(value.getInquiryId(), value.getUpdatedAt());
    }
}

/* [코드 리뷰] CurrentUserProvider·PageResponse·SaveResponse·BusinessException을 재사용한다. 입력 본문을 로그에 남기지 않는다.
 * [초보자 핵심 개념] 트랜잭션은 실패 시 쓰기를 되돌린다. 낙관적 잠금은 같은 version의 두 번째 쓰기를 거부한다. */
