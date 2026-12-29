package com.ruda.wcp.module.master.message.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Comparator;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import com.ruda.wcp.global.api.AvailabilityResponse;
import com.ruda.wcp.global.excel.ExcelUtils;
import com.ruda.wcp.global.excel.ExcelUtils.ExcelColumn;
import com.ruda.wcp.global.api.ExportFile;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.module.master.message.MessageErrorCode;
import com.ruda.wcp.module.master.message.dto.request.MessageSaveRequest;
import com.ruda.wcp.module.master.message.dto.request.MessageSearchRequest;
import com.ruda.wcp.module.master.message.dto.response.MessageResponse;
import com.ruda.wcp.module.master.message.mapper.MessageMapper;
import com.ruda.wcp.module.master.message.model.Message;
import com.ruda.wcp.global.security.AdministratorChecker;
import com.ruda.wcp.global.api.PageCondition;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.master.message.dto.request.MessageUseRequest;
import com.ruda.wcp.module.master.message.dto.request.MessageBatchRequest;
import com.ruda.wcp.global.audit.HistoryMapper;
import com.ruda.wcp.global.audit.HistoryRecorder;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.message.service.MessageService
 * 프로그램 목적: 공통메시지 조회·등록·수정·삭제. 메시지 코드 1건을 언어(ko/en)별 행으로 나눠 저장한다
 *  - 업무 설명: 모든 요청에 최고관리자 확인을 요구한다. 한국어(ko)는 필수, 영어(en)는 비어 있으면 행을 두지 않는다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * 2026.12.29  WCPS    saveBatch 를 단계별 메서드로 분리 — 동작·API 변경 없음
 * ============================================================================
 */
@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MessageService {

    private static final String LANG_KO = "ko";
    private static final String LANG_EN = "en";
    private static final String LANG_JA = "ja";
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{[0-9]+}");

    private final MessageMapper messageMapper;
    private static final String HISTORY_TARGET = "MESSAGE";
    private final AdministratorChecker administratorChecker;
    private final HistoryMapper historyMapper;
    private final HistoryRecorder historyRecorder;

    public PageResponse<CamelHashMap> getHistories(String code, PageCondition page) {
        administratorChecker.requireAdministrator();
        return PageResponse.ofLoaded(historyMapper.countResourceHistory(HISTORY_TARGET, null, code), page,
                () -> historyMapper.selectResourceHistory(HISTORY_TARGET, null, code, page));
    }

    public List<Translation> getTranslations(String code) {
        administratorChecker.requireAdministrator();
        var rows = messageMapper.selectMessageRows(code);
        if (rows.isEmpty()) {
            throw new BusinessException(MessageErrorCode.MESSAGE_NOT_FOUND);
        }
        return rows.stream().map(row -> new Translation(row.getCmmnMsgId(), row.getLangCode(), row.getMsgCntnt(),
                row.getUseYn(), row.getUpdatedAt())).toList();
    }

    @Transactional
    public int updateUse(MessageUseRequest request) {
        String actor = administratorChecker.requireAdministrator();
        String reason = request.changeReason().strip();
        if (reason.length() < 5 || request.items().stream().map(MessageUseRequest.Item::id).distinct().count() != request.items().size()) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        var ordered = request.items().stream().sorted(Comparator.comparing(MessageUseRequest.Item::id)).toList();
        int updated = 0;
        for (var item : ordered) {
            Message row = messageMapper.lockMessageById(item.id());
            if (row == null) {
                throw new BusinessException(MessageErrorCode.MESSAGE_NOT_FOUND);
            }
            if (!item.version().equals(row.getUpdatedAt())) {
                throw new BusinessException(CommonErrorCode.CONFLICT);
            }
            if (request.useYn().equals(row.getUseYn())) {
                continue;
            }
            String previous = row.getUseYn();
            row.setUseYn(request.useYn());
            row.markUpdatedBy(actor);
            updated += messageMapper.updateMessage(row);
            historyRecorder.recordMasterChange(HISTORY_TARGET, row.getMsgCode(), null, row.getCmmnMsgId(),
                    "USE", row.getLangCode() + ": " + previous, row.getLangCode() + ": " + row.getUseYn(), reason);
        }
        return updated;
    }

    /** 제출된 언어 행만 저장한다. 비교와 쓰기 사이에 다른 편집이 들어오지 않도록 코드를 잠근다. */
    @Transactional
    public List<Translation> saveBatch(MessageBatchRequest request) {
        String actor = administratorChecker.requireAdministrator();
        String reason = request.changeReason().strip();
        requireValidBatch(request, reason);

        // 1) 같은 코드의 행을 잠근다. 모두 신규(ID 없음)인데 코드가 이미 있으면 중복 등록이다
        String code = request.messageCode();
        List<Message> rows = messageMapper.lockMessageRows(code);
        if (!rows.isEmpty() && request.items().stream().allMatch(item -> item.messageId() == null)) {
            throw new BusinessException(MessageErrorCode.MESSAGE_DUPLICATED);
        }

        // 2) 저장 후 모습(기존 + 요청)을 기준으로 언어 간 자리 번호를 검증한다
        requireConsistentTexts(rows, request.items());

        // 3) 언어별 저장 → 이력
        Map<String, Message> byLocale = rows.stream().collect(Collectors.toMap(Message::getLangCode, row -> row));
        for (var item : request.items()) {
            saveItem(code, request.messageType(), item, byLocale.get(item.locale()), rows, actor);
        }
        historyRecorder.recordMasterChange(HISTORY_TARGET, code, null, null,
                rows.isEmpty() ? HistoryRecorder.MASTER_CREATE : HistoryRecorder.MASTER_UPDATE, null,
                "언어 " + request.items().stream().map(MessageBatchRequest.Item::locale).toList(), reason);
        return getTranslations(code);
    }

    /** 공통 시스템의 메시지만 저장할 수 있고, 사유는 5자 이상, 언어는 중복될 수 없다. */
    private void requireValidBatch(MessageBatchRequest request, String reason) {
        boolean otherSystem = !request.sysId().equals(messageMapper.selectPlatformSystemId());
        if (otherSystem || reason.length() < 5
                || request.items().stream().map(MessageBatchRequest.Item::locale).distinct().count() != request.items().size()) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
    }

    /** 한국어는 반드시 있어야 하고, 다른 언어의 자리 번호({0} 등)는 한국어와 같아야 한다. */
    private void requireConsistentTexts(List<Message> rows, List<MessageBatchRequest.Item> items) {
        Map<String, String> texts = new LinkedHashMap<>();
        rows.forEach(row -> texts.put(row.getLangCode(), row.getMsgCntnt()));
        items.forEach(item -> texts.put(item.locale(), item.messageText()));
        String korean = texts.remove(LANG_KO);
        if (StringUtils.isBlank(korean)) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        validateTranslations(korean, texts.values().toArray(String[]::new));
    }

    /**
     * 언어 1건 저장. 없던 언어는 ID·version 없이 보내야 하고, 있던 언어는 화면이 읽은 ID·version 이 같아야 한다.
     * 다르면 그 사이 다른 사용자가 바꾼 것이므로 충돌(CONFLICT)로 알린다.
     */
    private void saveItem(String code, String messageType, MessageBatchRequest.Item item, Message existing,
            List<Message> rows, String actor) {
        var input = new MessageSaveRequest();
        input.setMsgTypeCode(messageType);
        if (existing == null) {
            if (item.messageId() != null || item.version() != null) {
                throw new BusinessException(CommonErrorCode.CONFLICT);
            }
            input.setUseYn("Y");
            insertLanguage(code, item.locale(), item.messageText(), input, actor);
            return;
        }
        if (!existing.getCmmnMsgId().equals(item.messageId()) || !Objects.equals(existing.getUpdatedAt(), item.version())) {
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        input.setUseYn(existing.getUseYn());
        saveLanguage(code, item.locale(), item.messageText(), input, rows, actor);
    }

    public record Translation(Long id, String locale, String messageText, String useYn, LocalDateTime version) {}


    /**
     * 메소드명 : getMessages
     * 하는 일  : 메시지 목록을 검색·페이징 조회한다.
     * @param condition 검색 조건·페이지 정보
     * @return 목록과 전체 건수
     * @throws BusinessException COM_403
     * <pre>
     *  [사용처] MessageController.getMessages
     * </pre>
     */
    public PageResponse<MessageResponse> getMessages(MessageSearchRequest condition) {
        administratorChecker.requireAdministrator();
        long totalCount = messageMapper.countMessageList(condition);
        if (totalCount == 0) {
            return PageResponse.of(List.of(), 0, condition);
        }
        List<MessageResponse> content = messageMapper.selectMessageList(condition).stream()
                .map(MessageResponse::from).toList();
        return PageResponse.of(content, totalCount, condition);
    }

    public ExportFile exportMessages(MessageSearchRequest condition) {
        administratorChecker.requireAdministrator();
        var rows = messageMapper.selectMessageExport(condition);
        if (rows.size() > 10_000) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        return ExcelUtils.toExportFile("messages.xlsx", "공통 메시지", List.of(
                new ExcelColumn<>("메시지 코드", MessageResponse::msgCode),
                new ExcelColumn<>("유형", MessageResponse::msgTypeCode),
                new ExcelColumn<>("한국어", MessageResponse::msgKo),
                new ExcelColumn<>("영어", MessageResponse::msgEn),
                new ExcelColumn<>("일본어", MessageResponse::msgJa),
                new ExcelColumn<>("사용 여부", MessageResponse::useYn)), rows.stream().map(MessageResponse::from).toList());
    }

    public MessageResponse getMessage(String code) {
        administratorChecker.requireAdministrator();
        return findSummary(code);
    }

    public AvailabilityResponse checkCode(String code) {
        administratorChecker.requireAdministrator();
        return new AvailabilityResponse(code, messageMapper.selectMessageRows(code).isEmpty());
    }

    /**
     * 메소드명 : createMessage
     * 하는 일  : 한국어는 필수로 저장하고 영어·일본어는 문구가 있을 때 언어별 행을 저장한다.
     * @param request 메시지 등록 요청
     * @return 등록된 메시지 요약
     * @throws BusinessException COM_400, MESSAGE_DUPLICATED, COM_403
     * <pre>
     *  [사용처] MessageController.createMessage
     * </pre>
     */
    @Transactional
    public MessageResponse createMessage(MessageSaveRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        if (StringUtils.isBlank(request.getMsgCode())) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        if (!messageMapper.selectMessageRows(request.getMsgCode()).isEmpty()) {
            throw new BusinessException(MessageErrorCode.MESSAGE_DUPLICATED);
        }
        validateTranslations(request.getMsgKo(), request.getMsgEn(), request.getMsgJa());
        insertLanguage(request.getMsgCode(), LANG_KO, request.getMsgKo(), request, loginId);
        if (StringUtils.isNotBlank(request.getMsgJa())) {
            insertLanguage(request.getMsgCode(), LANG_JA, request.getMsgJa(), request, loginId);
        }
        if (StringUtils.isNotBlank(request.getMsgEn())) {
            insertLanguage(request.getMsgCode(), LANG_EN, request.getMsgEn(), request, loginId);
        }
        MessageResponse saved = findSummary(request.getMsgCode());
        record(null, saved, HistoryRecorder.MASTER_CREATE);
        return saved;
    }

    /**
     * 메소드명 : updateMessage
     * 하는 일  : 제출한 언어의 문구와 공통 속성을 반영한다. 기존 클라이언트가 일본어를 보내지 않으면 문구를 유지한다.
     * @param msgCode 메시지 코드(URL 경로, 변경 불가)
     * @throws BusinessException 대상 없음(MSG_001)
     */
    @Transactional
    public MessageResponse updateMessage(String msgCode, MessageSaveRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        List<Message> rows = messageMapper.lockMessageRows(msgCode);
        if (rows.isEmpty()) {
            throw new BusinessException(MessageErrorCode.MESSAGE_NOT_FOUND);
        }
        LocalDateTime currentVersion = rows.stream().map(Message::getUpdatedAt).filter(Objects::nonNull)
                .max(LocalDateTime::compareTo).orElse(null);
        if (request.getVersion() != null && !request.getVersion().equals(currentVersion)) {
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        MessageResponse before = findSummary(msgCode);
        // 기존 클라이언트가 일본어 필드를 보내지 않으면 저장된 번역을 유지한다.
        String japanese = request.isJapaneseSubmitted() ? request.getMsgJa() : rows.stream()
                .filter(row -> LANG_JA.equals(row.getLangCode())).map(Message::getMsgCntnt).findFirst().orElse(null);
        validateTranslations(request.getMsgKo(), request.getMsgEn(), japanese);
        saveLanguage(msgCode, LANG_KO, request.getMsgKo(), request, rows, loginId);
        saveOptionalLanguage(msgCode, LANG_EN, request.getMsgEn(), request, rows, loginId);
        saveOptionalLanguage(msgCode, LANG_JA, japanese, request, rows, loginId);
        MessageResponse saved = findSummary(msgCode);
        record(before, saved, HistoryRecorder.MASTER_UPDATE);
        return saved;
    }

    /**
     * 메소드명 : deleteMessage
     * 하는 일  : 메시지 코드의 모든 언어 행을 삭제한다. 삭제된 행이 없으면 대상이 없는 것으로 본다.
     * @param msgCode 메시지 코드
     * @throws BusinessException MESSAGE_NOT_FOUND, COM_403
     * <pre>
     *  [사용처] MessageController.deleteMessage
     * </pre>
     */
    @Transactional
    public void deleteMessage(String msgCode) {
        administratorChecker.requireAdministrator();
        MessageResponse before = findSummary(msgCode);
        if (messageMapper.deleteMessage(msgCode, null) == 0) {
            throw new BusinessException(MessageErrorCode.MESSAGE_NOT_FOUND);
        }
        record(before, null, HistoryRecorder.MASTER_DELETE);
        log.info("[메시지] 삭제 완료: msgCode={}", msgCode);
    }

    private void record(MessageResponse before, MessageResponse after, String action) {
        var subject = after == null ? before : after;
        historyRecorder.recordMasterChange(HISTORY_TARGET, subject.msgCode(), null, action,
                describe(before), describe(after));
    }

    private static String describe(MessageResponse message) {
        if (message == null) {
            return null;
        }
        return StringUtils.truncate(message.msgTypeCode() + " | 사용=" + message.useYn()
                + " | ko=" + message.msgKo() + " | en=" + StringUtils.defaultString(message.msgEn())
                + " | ja=" + StringUtils.defaultString(message.msgJa()), 500);
    }

    private void saveOptionalLanguage(String code, String lang, String text, MessageSaveRequest request,
            List<Message> rows, String actor) {
        if (StringUtils.isBlank(text)) {
            messageMapper.deleteMessage(code, lang);
        } else {
            saveLanguage(code, lang, text, request, rows, actor);
        }
    }

    /** 자리 번호는 언어별 문장 순서가 달라도 같아야 호출자가 값을 모두 채울 수 있다. */
    private void validateTranslations(String korean, String... translations) {
        Set<String> expected = placeholders(korean);
        for (String translation : translations) {
            if (StringUtils.isNotBlank(translation) && !expected.equals(placeholders(translation))) {
                throw new BusinessException(MessageErrorCode.PLACEHOLDERS_MISMATCH);
            }
        }
    }

    private Set<String> placeholders(String text) {
        return PLACEHOLDER.matcher(text).results().map(result -> result.group()).collect(Collectors.toSet());
    }

    /** 해당 언어 행이 있으면 수정, 없으면 등록 */
    private void saveLanguage(String msgCode, String lang, String content, MessageSaveRequest request,
            List<Message> rows, String loginId) {
        Message exists = rows.stream().filter(row -> lang.equals(row.getLangCode())).findFirst().orElse(null);
        if (exists == null) {
            insertLanguage(msgCode, lang, content, request, loginId);
            return;
        }
        exists.setMsgCntnt(content);
        exists.setMsgTypeCode(request.getMsgTypeCode());
        exists.setUseYn(request.getUseYn());
        exists.markUpdatedBy(loginId);
        messageMapper.updateMessage(exists);
    }

    /**
     * 메소드명 : insertLanguage
     * 하는 일  : 메시지 1개 언어 행을 저장한다.
     * @param msgCode 메시지 코드
     * @param lang 언어 코드
     * @param content 해당 언어 메시지 내용
     * @param request 등록 요청(유형·사용여부 공통 사용)
     * @param loginId 수행자 로그인 ID
     * <pre>
     *  [사용처] createMessage, updateMessage
     * </pre>
     */
    private void insertLanguage(String msgCode, String lang, String content, MessageSaveRequest request, String loginId) {
        Message message = new Message();
        message.setMsgCode(msgCode);
        message.setLangCode(lang);
        message.setMsgCntnt(content);
        message.setMsgTypeCode(request.getMsgTypeCode());
        message.setUseYn(request.getUseYn());
        message.markCreatedBy(loginId);
        messageMapper.insertMessage(message);
    }

    /**
     * 메소드명 : findSummary
     * 하는 일  : 메시지 코드의 요약(언어별 내용 포함)을 조회해 응답으로 변환한다.
     * @param msgCode 메시지 코드
     * @return 메시지 요약
     * @throws BusinessException MESSAGE_NOT_FOUND
     * <pre>
     *  [사용처] create·update 후 응답 조립
     * </pre>
     */
    private MessageResponse findSummary(String msgCode) {
        var row = messageMapper.selectMessageSummary(msgCode);
        if (row == null) {
            throw new BusinessException(MessageErrorCode.MESSAGE_NOT_FOUND);
        }
        return MessageResponse.from(row);
    }
}

/* ============================================================================
 * [코드 리뷰] 공통메시지 서비스. 데이터 흐름: 관리자 확인 → 메시지 코드 1건을 언어별 행(ko 필수, en 선택)으로 저장.
 * - 영어가 비어 있으면 행을 두지 않거나 지운다. 조회는 코드 단위로 묶어 응답한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 다국어 행 분리: 한 메시지를 언어마다 한 행으로 저장하면 언어를 추가해도 구조를 바꾸지 않는다.
 * 2) 필수·선택 값 처리: 필수(ko)는 검증하고 선택(en)은 비어 있으면 저장하지 않는다.
 * ============================================================================
 */
