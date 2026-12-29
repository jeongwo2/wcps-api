package com.ruda.wcp.module.master.partner.service;

import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.JsonUtils;
import com.ruda.wcp.module.master.partner.PartnerErrorCode;
import com.ruda.wcp.module.master.partner.dto.PartnerRequests;
import com.ruda.wcp.module.master.partner.mapper.PartnerMapper;
import com.ruda.wcp.module.auth.mapper.AuthMapper;
import com.ruda.wcp.module.platform.approval.dto.request.ApprovalSubmitRequest;
import com.ruda.wcp.global.security.CurrentUserProvider;

import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: PartnerApplyService.java
 * 프로그램 목적: 결재 흐름에 맞춰 거래처 요청을 저장하고, 승인된 것만 거래처에 반영한다.
 *  - 업무 설명: [요청] tb_bp_req 에 남는 등록·변경 신청. [반영] 승인 후 tb_bp 를 바꾸는 일.
 * -----------------------------------------------------------------------
 * 주요 기능 : 상신 시 요청 저장(stage), 승인·반려·회수 처리(apply), 조회 메뉴 권한 확인
 * 코딩 순서 : 1) 권한 확인  2) 상신 검사·저장  3) 결과 반영
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS  결재선·중복 검사 추가, 초보자가 읽기 쉽게 단계별 메서드로 분리
 * 2026.12.28  WCPS  결재 문서 교차 검증과 요청 행 잠금을 통한 중복 반영 방지
 * ============================================================================
 */
@Service // 결재 이벤트(PartnerApprovalListener)가 호출한다
@RequiredArgsConstructor
public class PartnerApplyService {
    private static final long MAX_REQUEST_ID = 9_999_999L; // 요청번호의 순번 자리수(7자리)
    private static final int MIN_REASON_LENGTH = 5;

    private final PartnerMapper mapper;
    private final PartnerWriter writer;
    private final CurrentUserProvider currentUser;
    private final Validator validator;
    private final AuthMapper auth;

    public enum RequestType { NEW, CHANGE } // enum: 정해진 값만 쓸 수 있는 타입

    /** 거래처 조회 메뉴(MYW_BP_INQ) 권한이 없으면 403. */
    void requirePortalAccess() {
        boolean allowed = auth.selectAccessibleMenus(currentUser.getLoginId()).stream()
                .anyMatch(menu -> "MYW_BP_INQ".equals(menu.getString("menuCode")));
        if (!allowed) {
            throw new BusinessException(PartnerErrorCode.FORBIDDEN, "거래처 조회 권한이 없습니다.");
        }
    }

    /**
     * 메소드명 : stage
     * 하는 일  : [3 단계] 결재 상신과 같은 트랜잭션에서 요청을 저장한다.
     *            1) 권한·문서 확인  2) 입력 확인  3) 잠금  4) 결재선 확인  5) 중복 확인  6) 저장·요청번호 발급
     * @param documentId 방금 상신한 결재 문서 PK
     * @param type 신규(NEW) / 변경(CHANGE)
     * @param partnerId 변경 대상 거래처 PK(신규는 null)
     * @param payload 거래처 입력값
     * @param reason 요청 사유(5~200자)
     * @return 요청 PK
     * @throws BusinessException 검사에 걸리면 예외를 던지고 상신까지 함께 취소된다
     */
    @Transactional
    public Long stage(Long documentId, RequestType type, Long partnerId, PartnerRequests.Save payload, String reason) {
        requirePortalAccess();
        String actor = currentUser.getLoginId();
        if (mapper.countRequestDocument(documentId, actor) == 0) { // 내가 올린 BP_REQ 문서인지
            throw new BusinessException(PartnerErrorCode.FORBIDDEN);
        }
        validatePayload(payload);
        validateRequestType(type, partnerId);

        // [주의] 같은 번호가 동시에 들어오면 둘 다 저장될 수 있어, 양식 행을 잠가 한 건씩 처리한다.
        if (mapper.lockRequestForm() == null) {
            throw new BusinessException(PartnerErrorCode.REQUEST_FORM);
        }
        verifyApprovalLine(documentId);

        String businessNumber = resolveBusinessNumber(type, partnerId, payload);
        rejectDuplicate(type, partnerId, businessNumber);

        PartnerRequests.Save prepared = writer.preparePortalRequest(partnerId, payload);
        CamelHashMap values = new CamelHashMap()
                .set("reqNo", temporaryRequestNumber())
                .set("reqTypeCode", type.name())
                .set("bpId", partnerId)
                .set("bizRegNo", businessNumber)
                .set("reqJson", JsonUtils.toJson(prepared))
                .set("reqReason", requireRequestReason(reason))
                .set("docId", documentId)
                .set("actor", actor);
        return saveRequest(values);
    }

    /**
     * 메소드명 : apply
     * 하는 일  : [3 단계] 결재 결과에 따라 거래처를 반영하고 요청 상태를 끝낸다.
     * @param requestId 요청 PK
     * @param documentId 결재 문서 PK
     * @throws BusinessException 반영 중 문제가 생기면 결재 처리까지 함께 취소된다
     */
    @Transactional
    public void apply(Long requestId, Long documentId) {
        CamelHashMap request = mapper.lockRequest(requestId, documentId); // 다른 처리가 끼어들지 못하게 잠근다
        if (request == null || !"REQUESTED".equals(request.getString("statusCode"))) {
            return; // 이미 끝난 요청은 다시 반영하지 않는다
        }
        String actor = currentUser.getLoginId();
        Long partnerId = request.getLong("bpId");
        String status = request.getString("decision"); // 결재 문서의 상태
        switch (status) {
            case "APPROVED" -> partnerId = saveApproved(request, actor);
            case "REJECTED" -> { } // 거래처는 바꾸지 않고 상태만 기록
            case "CANCEL" -> status = "CANCELED"; // 문서의 '회수' 값을 요청 상태 값으로 바꾼다
            default -> {
                return; // 아직 결재 중
            }
        }
        if (mapper.completeRequest(requestId, documentId, partnerId, status, actor) != 1) {
            throw new BusinessException(PartnerErrorCode.CONFLICT);
        }
    }

    /** 신규는 대상 ID 가 없어야 하고, 변경은 있어야 한다. */
    private static void validateRequestType(RequestType type, Long partnerId) {
        boolean newWithTarget = type == RequestType.NEW && partnerId != null;
        boolean changeWithoutTarget = type == RequestType.CHANGE && partnerId == null;
        if (type == null || newWithTarget || changeWithoutTarget) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
    }

    /** [주의] 공통 기안 API 로 아무나 결재자로 지정해 올리지 못하도록, 양식의 결재선과 똑같은지 확인한다. */
    private void verifyApprovalLine(Long documentId) {
        List<ApprovalSubmitRequest.Item> expected = PartnerPortalService.configuredLines(mapper.selectRequestForm()).stream()
                .sorted(Comparator.comparing(line -> "CC".equals(line.type()))) // 결재 모듈처럼 참조(CC)를 뒤로
                .toList();
        List<ApprovalSubmitRequest.Item> actual = mapper.selectRequestLine(documentId).stream()
                .map(row -> new ApprovalSubmitRequest.Item(
                        row.getLong("approverId"), row.getString("apprTypeCode"), "Y".equals(row.getString("delegateYn"))))
                .toList();
        if (!expected.equals(actual)) {
            throw new BusinessException(PartnerErrorCode.REQUEST_FORM);
        }
    }

    /** 신규는 입력한 번호를, 변경은 거래처에 저장된 번호를 쓴다. */
    private String resolveBusinessNumber(RequestType type, Long partnerId, PartnerRequests.Save payload) {
        if (type == RequestType.NEW) {
            boolean required = "KR".equals(payload.nationCode()); // 국내 거래처는 번호 필수
            return PartnerWriter.normalizeNumber(payload.bizRegNo(), required);
        }
        return writer.find(partnerId).getString("bizRegNo");
    }

    /** 이미 등록됐거나 결재 중인 요청이 있으면 거절한다. */
    private void rejectDuplicate(RequestType type, Long partnerId, String businessNumber) {
        boolean registered = type == RequestType.NEW
                && businessNumber != null
                && mapper.selectByBizRegNo(businessNumber, null) != null;
        if (registered) {
            throw new BusinessException(PartnerErrorCode.DUPLICATE);
        }
        if (mapper.countPending(businessNumber, partnerId) > 0) {
            throw new BusinessException(PartnerErrorCode.PENDING);
        }
    }

    private static String requireRequestReason(String reason) {
        String cleaned = PartnerWriter.requireReason(reason);
        if (cleaned.length() < MIN_REASON_LENGTH) {
            throw new BusinessException(PartnerErrorCode.REASON, "요청 사유는 5~200자로 입력해 주세요.");
        }
        return cleaned;
    }

    /** req_no 는 NOT NULL·UNIQUE 라서, PK 를 받기 전에는 임시 난수 값을 넣는다. */
    private static String temporaryRequestNumber() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 20);
    }

    /** 저장한 뒤 PK 로 요청번호(REQ-날짜-순번)를 만든다. PK 를 쓰므로 번호가 겹치지 않는다. */
    private Long saveRequest(CamelHashMap values) {
        try {
            mapper.insertRequest(values);
        } catch (DuplicateKeyException ex) {
            throw new BusinessException(PartnerErrorCode.CONFLICT);
        }
        Long id = values.getLong("reqId");
        if (id > MAX_REQUEST_ID) {
            throw new BusinessException(CommonErrorCode.INTERNAL_ERROR);
        }
        String date = DateTimeUtils.today().format(DateTimeFormatter.BASIC_ISO_DATE);
        mapper.updateRequestNumber(id, String.format(Locale.ROOT, "REQ-%s-%07d", date, id));
        return id;
    }

    /** 요청 당시 저장한 입력값(JSON)을 다시 검사한 뒤 신규 등록 또는 수정한다. */
    private Long saveApproved(CamelHashMap request, String actor) {
        PartnerRequests.Save payload = JsonUtils.fromJson(request.getString("reqJson"), PartnerRequests.Save.class);
        validatePayload(payload);
        CamelHashMap row = switch (request.getString("reqTypeCode")) {
            case "NEW" -> writer.create(payload, actor);
            case "CHANGE" -> writer.update(request.getLong("bpId"), payload, actor);
            default -> throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        };
        return row.getLong("bpId");
    }

    private void validatePayload(PartnerRequests.Save payload) {
        if (payload == null || !validator.validate(payload).isEmpty()) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
    }
}

/*
 * [코드 리뷰]
 * - 기능: 상신 때 요청을 저장하고, 승인된 요청만 거래처에 반영한다.
 * - 데이터 흐름: 결재 상신 -> stage -> tb_bp_req -> 결재 결과 -> apply -> tb_bp
 * - 개선점: TODO:[개선안] 잠금이 양식 행 1개라 거래처 요청이 한 줄로 처리된다. 건수가 많아지면 번호 단위 잠금을 검토한다.
 * [초보자 핵심 개념]
 * 1) SELECT ... FOR UPDATE : 내 트랜잭션이 끝날 때까지 다른 사람이 같은 행을 잠그지 못한다.
 * 2) 트랜잭션 전파 : 결재 서비스의 트랜잭션 안에서 호출되므로, 여기서 예외가 나면 결재도 취소된다.
 */
