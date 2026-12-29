package com.ruda.wcp.module.master.partner.service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

import org.apache.commons.lang3.StringUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.util.JsonUtils;
import com.ruda.wcp.global.util.KoreanValidationUtils;
import com.ruda.wcp.global.util.MaskingUtils;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.master.partner.PartnerDuplicateException;
import com.ruda.wcp.module.master.partner.PartnerErrorCode;
import com.ruda.wcp.module.master.partner.dto.PartnerRequests;
import com.ruda.wcp.module.master.partner.mapper.PartnerMapper;
import com.ruda.wcp.global.audit.HistoryRecorder;
import com.ruda.wcp.global.code.CodeProvider;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: PartnerWriter.java
 * 프로그램 목적: 관리자 저장과 승인 요청 반영의 검증·저장·감사 규칙을 한 곳에 둔다.
 * 변경이력: 2026.12.29 포털 변경 요청의 담당자 병합(preparePortalRequest) 추가
 *           2026.12.28 거래처 코드 발급, 수정 잠금, 담당자 차이 반영, 감사 기록 추가
 * ============================================================================
 */
@Service // 호출 서비스가 권한과 트랜잭션 경계를 관리한다.
@RequiredArgsConstructor
class PartnerWriter {
    static final String TARGET = "BP";
    private static final List<String> AUDIT_FIELDS = List.of("bpNm", "bpTypeCode", "nationCode", "ceoNm",
            "bizTypeNm", "bizItemNm", "zipCode", "addr", "addrDtl", "telNo", "useYn");
    private final PartnerMapper mapper;
    private final HistoryRecorder historyRecorder;
    private final CodeProvider codeProvider;

    /** [3 단계] 새 PK를 발급한 같은 트랜잭션에서 영구 코드, 담당자 및 이력을 저장한다. */
    CamelHashMap create(PartnerRequests.Save request, String actor) {
        requireActiveType(request.bpTypeCode());
        String number = normalizeNumber(request.bizRegNo(), "KR".equals(request.nationCode()));
        validateContacts(request.contactRows(), List.of());
        if (number != null && mapper.selectByBizRegNo(number, null) != null) {
            throw new PartnerDuplicateException(number);
        }
        CamelHashMap values = values(request, actor).set("bizRegNo", number)
                .set("bpCode", UUID.randomUUID().toString().replace("-", "").substring(0, 20));
        try {
            mapper.insert(values);
        } catch (DuplicateKeyException ex) {
            throw new PartnerDuplicateException(number);
        }
        Long id = values.getLong("bpId");
        mapper.updateCode(id, String.format(Locale.ROOT, "BP%08d", id));
        saveContacts(id, request.contactRows(), actor);
        CamelHashMap saved = find(id);
        history(null, saved, "CREATE", null, !request.contactRows().isEmpty());
        return saved;
    }

    /** [3 단계] 현재 버전을 선점한 요청만 담당자 변경과 감사 기록까지 처리한다. */
    CamelHashMap update(Long id, PartnerRequests.Save request, String actor) {
        requireActiveType(request.bpTypeCode());
        CamelHashMap current = find(id);
        String storedNumber = current.getString("bizRegNo");
        if (request.bizRegNo() != null && !Objects.equals(storedNumber, normalizeNumber(request.bizRegNo(), false))) {
            throw new BusinessException(PartnerErrorCode.BIZ_NO);
        }
        normalizeNumber(storedNumber, "KR".equals(request.nationCode()));
        var currentContacts = mapper.selectContacts(id);
        validateContacts(request.contactRows(), currentContacts);
        boolean contactsChanged = !currentContacts.stream().map(this::contactInput).toList().equals(request.contactRows());
        LocalDateTime expected = request.updatedAt();
        if (expected == null || !expected.equals(current.getLocalDateTime("updatedAt"))) {
            throw new BusinessException(PartnerErrorCode.CONFLICT);
        }
        if (mapper.update(values(request, actor).set("bpId", id).set("updatedAt", nextVersion(expected)), expected) != 1) {
            throw new BusinessException(PartnerErrorCode.CONFLICT);
        }
        saveContacts(id, request.contactRows(), actor);
        CamelHashMap saved = find(id);
        history(current, saved, "UPDATE", null, contactsChanged);
        return saved;
    }

    CamelHashMap changeUse(Long id, PartnerRequests.Use request, String actor) {
        String reason = requireReason(request.reason());
        CamelHashMap current = find(id);
        LocalDateTime expected = request.updatedAt();
        if (!expected.equals(current.getLocalDateTime("updatedAt"))) {
            throw new BusinessException(PartnerErrorCode.CONFLICT);
        }
        if (request.useYn().equals(current.getString("useYn"))) {
            return current;
        }
        String stopped = YesNo.N.equals(request.useYn()) ? reason : null;
        CamelHashMap values = new CamelHashMap().set("bpId", id).set("useYn", request.useYn()).set("stopReason", stopped)
                .set("actor", actor).set("updatedAt", nextVersion(expected));
        if (mapper.updateUse(values, expected) != 1) {
            throw new BusinessException(PartnerErrorCode.CONFLICT);
        }
        CamelHashMap saved = find(id);
        history(current, saved, "USE_CHANGE", reason, false);
        return saved;
    }

    CamelHashMap find(Long id) {
        CamelHashMap row = mapper.selectById(id);
        if (row == null) {
            throw new BusinessException(PartnerErrorCode.NOT_FOUND);
        }
        return row;
    }

    private void requireActiveType(String type) {
        if (!codeProvider.isValid("BP_TYPE", type)) {
            throw new BusinessException(PartnerErrorCode.TYPE);
        }
    }

    static String normalizeNumber(String input, boolean required) {
        String number = StringUtils.trimToNull(input);
        if (number == null && !required) {
            return null;
        }
        if (number == null || !number.matches("[0-9]{10}|[0-9]{3}-[0-9]{2}-[0-9]{5}")
                || required && !KoreanValidationUtils.isValidBizNo(number)) {
            throw new BusinessException(PartnerErrorCode.BIZ_NO);
        }
        return number.replace("-", "");
    }

    static String requireReason(String input) {
        String value = StringUtils.trimToEmpty(input);
        if (value.length() < 2 || value.length() > 200) {
            throw new BusinessException(PartnerErrorCode.REASON);
        }
        return value;
    }

    private void validateContacts(List<PartnerRequests.Contact> contacts, List<CamelHashMap> current) {
        var eligible = new HashSet<Long>();
        current.forEach(row -> eligible.add(row.getLong("contactId")));
        if (contacts.size() > 10 || !contacts.isEmpty() && contacts.stream().filter(row -> YesNo.Y.equals(row.mainYn())).count() != 1) {
            throw new BusinessException(PartnerErrorCode.CONTACT);
        }
        for (var contact : contacts) {
            if (contact.contactId() != null && !eligible.remove(contact.contactId())) {
                throw new BusinessException(PartnerErrorCode.CONTACT);
            }
        }
    }

    private void saveContacts(Long id, List<PartnerRequests.Contact> contacts, String actor) {
        List<Long> keep = contacts.stream().map(PartnerRequests.Contact::contactId).filter(Objects::nonNull).toList();
        mapper.disableContacts(id, keep, actor);
        for (var contact : contacts) {
            var values = new CamelHashMap().set("bpId", id).set("contactId", contact.contactId())
                    .set("contactNm", contact.contactNm().trim()).set("deptNm", StringUtils.trimToNull(contact.deptNm()))
                    .set("telNo", StringUtils.trimToNull(contact.telNo())).set("email", StringUtils.trimToNull(contact.email()))
                    .set("mainYn", contact.mainYn()).set("actor", actor);
            if (contact.contactId() == null) {
                mapper.insertContact(values);
            } else if (mapper.updateContact(values) != 1) {
                throw new BusinessException(PartnerErrorCode.CONFLICT);
            }
        }
    }

    private CamelHashMap values(PartnerRequests.Save request, String actor) {
        return new CamelHashMap().set("bpNm", request.bpNm().trim()).set("bpTypeCode", request.bpTypeCode())
                .set("nationCode", request.nationCode()).set("ceoNm", request.ceoNm().trim())
                .set("bizTypeNm", StringUtils.trimToNull(request.bizTypeNm())).set("bizItemNm", StringUtils.trimToNull(request.bizItemNm()))
                .set("zipCode", StringUtils.trimToNull(request.zipCode())).set("addr", StringUtils.trimToNull(request.addr()))
                .set("addrDtl", StringUtils.trimToNull(request.addrDtl())).set("telNo", StringUtils.trimToNull(request.telNo())).set("actor", actor);
    }

    /** 같은 밀리초에 연속 저장돼도 버전이 반드시 바뀌도록 한다. */
    private LocalDateTime nextVersion(LocalDateTime previous) {
        LocalDateTime now = DateTimeUtils.now().truncatedTo(ChronoUnit.MILLIS);
        return now.isAfter(previous) ? now : previous.plus(1, ChronoUnit.MILLIS);
    }

    /**
     * 메소드명 : preparePortalRequest
     * 하는 일  : [3 단계] 포털이 보낸 입력값을 '승인되면 그대로 저장할 값'으로 만든다.
     *            변경 요청 순서: 1) 대상·버전·번호 확인  2) 담당자 합치기  3) 바뀐 것이 있는지 확인
     * @param id 변경 대상 PK(신규는 null)
     * @param draft 화면 입력값
     * @return 저장용 입력값
     * @throws BusinessException 사용중지·버전 다름·번호 변경·바뀐 값 없음
     * <pre>[사용처] PartnerApplyService.stage</pre>
     */
    PartnerRequests.Save preparePortalRequest(Long id, PartnerRequests.Save draft) {
        requireActiveType(draft.bpTypeCode());
        if (id == null) { // 신규는 합칠 기존 값이 없다
            validateContacts(draft.contactRows(), List.of());
            return draft;
        }
        CamelHashMap existing = find(id);
        if (!YesNo.Y.equals(existing.getString("useYn"))) {
            throw new BusinessException(PartnerErrorCode.NOT_FOUND);
        }
        // 화면이 상세를 본 뒤에 다른 사람이 고쳤다면 다시 조회하게 한다.
        LocalDateTime version = existing.getLocalDateTime("updatedAt");
        if (!version.equals(draft.updatedAt())) {
            throw new BusinessException(PartnerErrorCode.CONFLICT);
        }
        String number = existing.getString("bizRegNo");
        if (!Objects.equals(number, normalizeNumber(draft.bizRegNo(), "KR".equals(draft.nationCode())))) {
            throw new BusinessException(PartnerErrorCode.BIZ_NO); // 사업자번호는 변경 요청으로 바꿀 수 없다
        }

        List<CamelHashMap> oldRows = mapper.selectContacts(id);
        List<PartnerRequests.Contact> oldContacts = oldRows.stream().map(this::contactInput).toList();
        List<PartnerRequests.Contact> contacts = mergeContacts(oldContacts, draft.contacts());
        validateContacts(contacts, oldRows);

        if (!hasFieldChange(draft, existing) && contacts.equals(oldContacts)) {
            throw new BusinessException(PartnerErrorCode.NO_CHANGE);
        }
        return new PartnerRequests.Save(draft.bpNm(), draft.bpTypeCode(), draft.nationCode(), number,
                draft.ceoNm(), draft.bizTypeNm(), draft.bizItemNm(), draft.zipCode(), draft.addr(), draft.addrDtl(),
                draft.telNo(), contacts, version);
    }

    /** 거래처 기본 항목 중 하나라도 저장값과 다르면 true. */
    private boolean hasFieldChange(PartnerRequests.Save draft, CamelHashMap existing) {
        CamelHashMap values = values(draft, ""); // 저장할 때와 같은 방식으로 공백을 정리해 비교
        return values.keySet().stream()
                .filter(key -> !"actor".equals(key))
                .anyMatch(key -> !Objects.equals(values.getString(key), existing.getString(key)));
    }

    /**
     * 화면은 대표 담당자 1명만 보낸다. 나머지 담당자는 그대로 두고 대표만 바꾼다.
     * [주의] 이 처리가 없으면 승인할 때 다른 담당자가 모두 사용중지된다.
     */
    private static List<PartnerRequests.Contact> mergeContacts(
            List<PartnerRequests.Contact> oldContacts, List<PartnerRequests.Contact> drafts) {
        List<PartnerRequests.Contact> merged = new ArrayList<>(oldContacts);
        if (drafts == null) {
            return merged;
        }
        if (drafts.size() != 1) {
            throw new BusinessException(PartnerErrorCode.CONTACT);
        }
        replaceMainContact(merged, drafts.get(0));
        return merged;
    }

    private static void replaceMainContact(List<PartnerRequests.Contact> contacts, PartnerRequests.Contact draft) {
        PartnerRequests.Contact current = contacts.stream()
                .filter(row -> YesNo.Y.equals(row.mainYn()))
                .findFirst()
                .orElse(null); // Optional: 대표 담당자가 없을 수도 있다

        // 화면은 가린 번호만 받아 전화번호를 비워 보낸다. 같은 사람일 때만 기존 번호를 유지한다.
        String telNo = StringUtils.trimToNull(draft.telNo());
        boolean samePerson = current != null && current.contactNm().equals(draft.contactNm().trim());
        if (telNo == null && samePerson) {
            telNo = current.telNo();
        }

        PartnerRequests.Contact replacement = new PartnerRequests.Contact(
                current == null ? null : current.contactId(),
                draft.contactNm(),
                StringUtils.trimToNull(draft.deptNm()),
                telNo,
                StringUtils.trimToNull(draft.email()),
                YesNo.Y);
        if (current == null) {
            contacts.add(replacement);
        } else {
            contacts.set(contacts.indexOf(current), replacement);
        }
    }

    private PartnerRequests.Contact contactInput(CamelHashMap row) {
        return new PartnerRequests.Contact(row.getLong("contactId"), row.getString("contactNm"), row.getString("deptNm"),
                row.getString("telNo"), row.getString("email"), row.getString("mainYn"));
    }

    private void history(CamelHashMap before, CamelHashMap after, String action, String reason, boolean contactsChanged) {
        List<String> changedFields = before == null ? List.of() : AUDIT_FIELDS.stream()
                .filter(field -> !Objects.equals(before.getString(field), after.getString(field))).toList();
        historyRecorder.recordMasterChange(TARGET, after.getString("bpCode"), after.getString("bpNm"),
                after.getLong("bpId"), action, snapshot(before, List.of(), false),
                snapshot(after, changedFields, contactsChanged), reason);
    }

    /** 공통 이력의 500자 스냅샷에는 연락처 원문을 복제하지 않는다. */
    private String snapshot(CamelHashMap row, List<String> changedFields, boolean contactsChanged) {
        if (row == null) return null;
        return JsonUtils.toJson(new CamelHashMap().set("bpTypeCode", row.getString("bpTypeCode"))
                .set("nationCode", row.getString("nationCode")).set("useYn", row.getString("useYn"))
                .set("changedFields", changedFields).set("contactsChanged", contactsChanged)
                .set("ceoNm", MaskingUtils.maskName(row.getString("ceoNm")))
                .set("version", row.getLocalDateTime("updatedAt").format(java.time.format.DateTimeFormatter.ISO_LOCAL_DATE_TIME)));
    }
}

/*
 * [코드 리뷰] 마스터 변경과 연락처 차이 반영은 같은 트랜잭션에 있다.
 * [핵심 개념] 1) UNIQUE가 동시 신규 등록을 막는다. 2) 이전 버전은 UPDATE 조건으로 다시 검사한다.
 */
