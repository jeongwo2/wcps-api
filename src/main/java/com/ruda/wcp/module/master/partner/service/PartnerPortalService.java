package com.ruda.wcp.module.master.partner.service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.api.PageCondition;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.JsonUtils;
import com.ruda.wcp.global.util.MaskingUtils;
import com.ruda.wcp.module.master.partner.PartnerErrorCode;
import com.ruda.wcp.module.master.partner.dto.PartnerPortalModels.Action;
import com.ruda.wcp.module.master.partner.dto.PartnerPortalModels.ConfiguredLine;
import com.ruda.wcp.module.master.partner.dto.PartnerPortalModels.ConfiguredMember;
import com.ruda.wcp.module.master.partner.dto.PartnerPortalModels.Contact;
import com.ruda.wcp.module.master.partner.dto.PartnerPortalModels.Detail;
import com.ruda.wcp.module.master.partner.dto.PartnerPortalModels.Duplicate;
import com.ruda.wcp.module.master.partner.dto.PartnerPortalModels.RequestDetail;
import com.ruda.wcp.module.master.partner.dto.PartnerPortalModels.RequestInput;
import com.ruda.wcp.module.master.partner.dto.PartnerPortalModels.RequestRow;
import com.ruda.wcp.module.master.partner.dto.PartnerPortalModels.Row;
import com.ruda.wcp.module.master.partner.dto.PartnerRequests;
import com.ruda.wcp.module.master.partner.mapper.PartnerMapper;
import com.ruda.wcp.module.platform.approval.ApprovalErrorCode;
import com.ruda.wcp.module.platform.approval.dto.request.ApprovalSubmitRequest;
import com.ruda.wcp.module.platform.approval.dto.response.ApprovalSubmitResponse;
import com.ruda.wcp.module.platform.approval.service.ApprovalService;
import com.ruda.wcp.global.security.LoginUserResolver;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: PartnerPortalService.java
 * 프로그램 목적: 직원 포털의 거래처 조회와 등록·변경 '요청'을 처리한다.
 *  - 업무 설명: [거래처] 우리 회사와 거래하는 회사. 직원은 찾고 요청만 하며, 마스터는 결재 승인 뒤에 바뀐다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 사용 중 거래처 조회, 결재 상신으로 요청 등록, 본인 요청 조회·회수
 * 코딩 순서 : 1) 권한 확인  2) 조회  3) 요청 상신  4) 회수  5) 변환 도우미 메서드
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS  최초작성, 초보자가 읽기 쉽게 단계별 메서드로 분리
 * ============================================================================
 */
@Service // 업무 로직 Bean 등록
@Transactional(readOnly = true) // 기본은 조회 전용, 쓰기 메서드만 따로 @Transactional
@RequiredArgsConstructor
public class PartnerPortalService {
    private static final String FORM = "BP_REQ"; // 결재 양식 코드이자 원천 업무 종류
    private static final Set<String> FORM_TYPES = Set.of("WORK", "AUTH", "ETC");
    private static final Set<String> MEMBER_TYPES = Set.of("APPR", "AGREE", "CC");
    private static final int MAX_KEYWORD_LENGTH = 50;
    private static final int MIN_NAME_LENGTH = 2;
    private static final int MIN_NUMBER_LENGTH = 3;
    private static final int MAX_LINE_MEMBERS = 10;

    private final PartnerMapper mapper;
    private final PartnerApplyService apply;
    private final ApprovalService approval;
    private final LoginUserResolver users;

    // ------------------------------------------------------------------------
    // 조회
    // ------------------------------------------------------------------------

    /**
     * 메소드명 : search
     * 하는 일  : [1 단계] 사용 중 거래처를 페이지 단위로 조회한다.
     * @param query 검색어·거래처 구분·페이지
     * @return 목록과 전체 건수
     * <pre>[사용처] 거래처 찾기 탭, 검색 팝업</pre>
     */
    public PageResponse<Row> search(PartnerRequests.Search query) {
        apply.requirePortalAccess();
        validateKeyword(query.getKeyword());
        query.setUseYn("Y"); // [주의] 화면이 무엇을 보내도 사용중지 거래처는 보여 주지 않는다.
        return PageResponse.ofLoaded(
                mapper.selectCount(query),
                query,
                () -> mapper.selectList(query).stream().map(PartnerPortalService::toRow).toList());
    }

    /**
     * 메소드명 : detail
     * 하는 일  : [2 단계] 거래처 1건과 대표 담당자를 조회한다.
     * @param id 거래처 PK
     * @return 상세 정보(담당자 전화번호는 가린 값)
     * @throws BusinessException 없거나 사용중지면 404
     */
    public Detail detail(Long id) {
        apply.requirePortalAccess();
        CamelHashMap row = mapper.selectById(id);
        if (row == null || !"Y".equals(row.getString("useYn"))) {
            throw new BusinessException(PartnerErrorCode.NOT_FOUND);
        }
        return new Detail(id, row.getString("bpCode"), row.getString("bpNm"), row.getString("bpTypeCode"),
                row.getString("bizRegNo"), row.getString("ceoNm"), row.getString("nationCode"),
                row.getString("bizTypeNm"), row.getString("bizItemNm"), row.getString("zipCode"),
                row.getString("addr"), row.getString("addrDtl"), row.getString("telNo"),
                findMainContact(id), row.getLocalDateTime("updatedAt"));
    }

    /**
     * 메소드명 : duplicate
     * 하는 일  : [2 단계] 사업자등록번호가 이미 등록됐거나 결재 중인지 확인한다.
     * @param input 화면이 보낸 사업자등록번호(하이픈 허용)
     * @return 중복·결재 중 여부. 사용중지 거래처는 ID·이름을 알려 주지 않는다.
     */
    public Duplicate duplicate(String input) {
        apply.requirePortalAccess();
        String number = PartnerWriter.normalizeNumber(input, true);
        CamelHashMap existing = mapper.selectByBizRegNo(number, null);
        boolean duplicated = existing != null;
        boolean pending = mapper.countPending(number, null) > 0;
        if (duplicated && "Y".equals(existing.getString("useYn"))) {
            return new Duplicate(true, pending, existing.getLong("bpId"), existing.getString("bpNm"));
        }
        return new Duplicate(duplicated, pending, null, null);
    }

    /** [1 단계] 내가 올린 요청 목록. */
    public PageResponse<RequestRow> requests(String status, PageCondition page) {
        long userId = requireUser();
        return PageResponse.ofLoaded(
                mapper.countMine(userId, status),
                page,
                () -> mapper.selectMine(userId, status, page.getSize(), page.getOffset()).stream()
                        .map(PartnerPortalService::toRequestRow)
                        .toList());
    }

    /** [2 단계] 내 요청 1건. 반려된 건만 반려 사유를 함께 조회한다. */
    public RequestDetail requestDetail(Long id) {
        CamelHashMap row = findRequest(requireUser(), id);
        String rejectReason = null;
        if ("REJECTED".equals(row.getString("statusCode"))) {
            rejectReason = mapper.selectRejection(row.getLong("aprvDocId"));
        }
        return new RequestDetail(toRequestRow(row), row.getString("reqReason"), row.getString("cancelable"), rejectReason);
    }

    // ------------------------------------------------------------------------
    // 요청 등록·회수
    // ------------------------------------------------------------------------

    /**
     * 메소드명 : create
     * 하는 일  : [3 단계] 등록·변경 요청을 결재로 상신한다.
     *            1) 결재 양식 읽기  2) 상신(이때 결재 이벤트가 tb_bp_req 를 저장)  3) 저장된 요청 번호 조회
     * @param input 요청 본문
     * @return 요청 ID·번호·상태
     * @throws BusinessException 결재 양식이 없거나, 중복·결재 중이면
     */
    @Transactional // 결재 문서와 요청이 함께 저장되거나 함께 취소된다
    public Action create(RequestInput input) {
        long userId = requireUser();
        CamelHashMap form = mapper.selectRequestForm();
        ApprovalSubmitResponse submitted = approval.submit(toApprovalRequest(input, form));
        CamelHashMap saved = mapper.selectMyRequestByDocument(userId, submitted.id());
        if (saved == null) {
            throw new BusinessException(CommonErrorCode.INTERNAL_ERROR);
        }
        return toAction(saved);
    }

    /**
     * 메소드명 : cancel
     * 하는 일  : [3 단계] 아직 결재되지 않은 내 요청을 회수한다.
     * @param id 요청 PK
     * @return 회수 후 상태
     * @throws BusinessException 이미 처리됐으면 409
     */
    @Transactional
    public Action cancel(Long id) {
        long userId = requireUser();
        CamelHashMap row = findRequest(userId, id);
        if (!"Y".equals(row.getString("cancelable"))) {
            throw new BusinessException(PartnerErrorCode.REQUEST_STATE);
        }
        withdrawDocument(row.getLong("aprvDocId"), row.getLong("version"));
        return toAction(findRequest(userId, id)); // 회수 이벤트가 바꾼 상태를 다시 읽는다
    }

    /** [주의] 위에서 확인한 직후 결재자가 처리할 수 있으므로, 결재 모듈의 거절을 '이미 처리됨'으로 바꿔 알린다. */
    private void withdrawDocument(Long documentId, Long version) {
        try {
            approval.withdraw(documentId, version);
        } catch (BusinessException error) {
            boolean alreadyProcessed = error.getErrorCode() == ApprovalErrorCode.WITHDRAW_NOT_ALLOWED
                    || error.getErrorCode() == ApprovalErrorCode.CONCURRENT_MODIFICATION;
            if (alreadyProcessed) {
                throw new BusinessException(PartnerErrorCode.REQUEST_STATE);
            }
            throw error;
        }
    }

    /** 결재 모듈에 넘길 상신 내용을 만든다. 결재선은 화면이 아니라 서버의 양식 설정에서 가져온다. */
    private ApprovalSubmitRequest toApprovalRequest(RequestInput input, CamelHashMap form) {
        List<ApprovalSubmitRequest.Item> lines = configuredLines(form);
        String kind = "NEW".equals(input.reqTypeCode()) ? "등록" : "변경";

        // 결재 이벤트(PartnerApprovalListener)가 아래 이름 그대로 읽는다.
        Map<String, Object> formData = new LinkedHashMap<>();
        formData.put("req_type_code", input.reqTypeCode());
        formData.put("bp_id", input.bpId());
        formData.put("req_reason", input.reqReason());
        formData.put("partner", input.partner());

        ApprovalSubmitRequest request = new ApprovalSubmitRequest();
        request.setType(form.getString("aprvTypeCode"));
        request.setFormCode(FORM);
        request.setResourceType(FORM);
        request.setTitle("거래처 " + kind + " 요청");
        request.setContent(input.partner().bpNm() + "\n" + input.reqReason());
        request.setLines(lines);
        request.setFormData(formData);
        return request;
    }

    // ------------------------------------------------------------------------
    // 결재 양식의 결재선 읽기 (PartnerApplyService 도 사용)
    // ------------------------------------------------------------------------

    /**
     * 메소드명 : configuredLines
     * 하는 일  : 양식의 기본 결재선(JSON)을 읽어 결재선 목록으로 바꾼다.
     * @param form 결재 양식(aprvTypeCode, defaultLineJson)
     * @return 결재선
     * @throws BusinessException 양식이 없거나 설정이 잘못되면 REQUEST_FORM
     */
    static List<ApprovalSubmitRequest.Item> configuredLines(CamelHashMap form) {
        if (form == null
                || !FORM_TYPES.contains(form.getString("aprvTypeCode", ""))
                || form.getString("defaultLineJson", "").isBlank()) {
            throw new BusinessException(PartnerErrorCode.REQUEST_FORM);
        }
        List<ConfiguredMember> members = readDefaultMembers(form.getString("defaultLineJson"));
        boolean valid = members != null
                && members.size() <= MAX_LINE_MEMBERS
                && members.stream().allMatch(PartnerPortalService::isValidMember)
                && members.stream().anyMatch(member -> "APPR".equals(member.type())); // 결재자가 1명 이상
        if (!valid) {
            throw new BusinessException(PartnerErrorCode.REQUEST_FORM);
        }
        return members.stream()
                .map(member -> new ApprovalSubmitRequest.Item(member.userId(), member.type(), false))
                .toList();
    }

    /** '기본(defaultLine=true)' 결재선이 정확히 1개일 때 그 구성원을 돌려주고, 아니면 null. */
    private static List<ConfiguredMember> readDefaultMembers(String json) {
        try {
            List<ConfiguredLine> configured = JsonUtils.toList(json, ConfiguredLine.class);
            if (configured == null) {
                return null;
            }
            List<ConfiguredLine> defaults = configured.stream()
                    .filter(line -> line != null && line.defaultLine())
                    .toList();
            return defaults.size() == 1 ? defaults.get(0).members() : null;
        } catch (IllegalArgumentException error) { // JSON 모양이 잘못된 경우
            throw new BusinessException(PartnerErrorCode.REQUEST_FORM);
        }
    }

    private static boolean isValidMember(ConfiguredMember member) {
        return member != null
                && member.userId() != null
                && member.type() != null
                && MEMBER_TYPES.contains(member.type());
    }

    // ------------------------------------------------------------------------
    // 도우미
    // ------------------------------------------------------------------------

    /** 검색어는 비우거나 이름 2자 이상, 숫자(사업자번호)만 입력했다면 3자리 이상. */
    private static void validateKeyword(String input) {
        String keyword = input == null ? "" : input.trim();
        boolean numberOnly = keyword.matches("[0-9-]+");
        boolean tooLong = keyword.length() > MAX_KEYWORD_LENGTH;
        boolean tooShortName = keyword.length() > 0 && keyword.length() < MIN_NAME_LENGTH;
        boolean tooShortNumber = numberOnly && keyword.replace("-", "").length() < MIN_NUMBER_LENGTH;
        if (tooLong || tooShortName || tooShortNumber) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT, "검색어를 2자 이상, 사업자번호는 3자리 이상 입력해 주세요.");
        }
    }

    /** 대표 담당자가 없으면 null. */
    private Contact findMainContact(Long partnerId) {
        for (CamelHashMap contact : mapper.selectContacts(partnerId)) {
            if ("Y".equals(contact.getString("mainYn"))) {
                String maskedTel = MaskingUtils.maskPhone(contact.getString("telNo")); // [주의] 원문 번호는 내려보내지 않는다
                return new Contact(contact.getString("contactNm"), contact.getString("deptNm"), maskedTel, contact.getString("email"));
            }
        }
        return null;
    }

    /** 권한을 확인하고 로그인 사용자의 PK 를 돌려준다. */
    private long requireUser() {
        apply.requirePortalAccess();
        return users.requireUserId();
    }

    /** 남의 요청은 '없음(404)'으로 답해 존재 여부를 숨긴다. */
    private CamelHashMap findRequest(long userId, Long id) {
        CamelHashMap row = mapper.selectMyRequest(userId, id);
        if (row == null) {
            throw new BusinessException(PartnerErrorCode.NOT_FOUND, "요청을 찾을 수 없습니다.");
        }
        return row;
    }

    private static Row toRow(CamelHashMap row) {
        return new Row(row.getLong("bpId"), row.getString("bpCode"), row.getString("bpNm"), row.getString("bpTypeCode"),
                row.getString("bizRegNo"), row.getString("ceoNm"));
    }

    /** 거래처명은 요청 당시 입력값(req_json)에서 읽는다. 결재 중인 요청은 처리일시가 없다. */
    private static RequestRow toRequestRow(CamelHashMap row) {
        PartnerRequests.Save snapshot = JsonUtils.fromJson(row.getString("reqJson"), PartnerRequests.Save.class);
        boolean waiting = "REQUESTED".equals(row.getString("statusCode"));
        LocalDateTime processedAt = waiting ? null : row.getLocalDateTime("updatedAt");
        return new RequestRow(row.getLong("reqId"), row.getString("reqNo"), row.getString("reqTypeCode"), snapshot.bpNm(),
                row.getString("statusCode"), row.getLocalDateTime("createdAt"), processedAt, row.getLong("aprvDocId"));
    }

    private static Action toAction(CamelHashMap row) {
        return new Action(row.getLong("reqId"), row.getString("reqNo"), row.getString("statusCode"));
    }
}

/*
 * [코드 리뷰]
 * - 기능: 조회는 서버가 '사용 중'·'본인 것'으로 제한하고, 변경은 결재에 맡긴다.
 * - 데이터 흐름: create -> ApprovalService.submit -> 결재 이벤트 -> PartnerApplyService.stage -> tb_bp_req
 * - 개선점: TODO:[개선안] 상태값('REQUESTED' 등)을 enum 으로 모으면 오타를 컴파일 때 잡을 수 있다.
 * [초보자 핵심 개념]
 * 1) @Transactional : 중간에 예외가 나면 그 안의 DB 변경이 모두 취소된다.
 * 2) stream().map(...).toList() : 목록의 각 항목을 다른 모양으로 바꿔 새 목록을 만든다.
 */
