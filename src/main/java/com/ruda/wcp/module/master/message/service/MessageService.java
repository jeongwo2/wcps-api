package com.ruda.wcp.module.master.message.service;

import java.util.List;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.module.master.message.MessageErrorCode;
import com.ruda.wcp.module.master.message.dto.request.MessageSaveRequest;
import com.ruda.wcp.module.master.message.dto.request.MessageSearchRequest;
import com.ruda.wcp.module.master.message.dto.response.MessageResponse;
import com.ruda.wcp.module.master.message.mapper.MessageMapper;
import com.ruda.wcp.module.master.message.model.Message;
import com.ruda.wcp.shared.auth.AdministratorChecker;
import com.ruda.wcp.shared.auth.CurrentUserProvider;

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
 * ============================================================================
 */
@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MessageService {

    private static final String LANG_KO = "ko";
    private static final String LANG_EN = "en";

    private final MessageMapper messageMapper;
    private final CurrentUserProvider currentUserProvider;
    private final AdministratorChecker administratorChecker;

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

    /**
     * 메소드명 : createMessage
     * 하는 일  : 메시지를 등록한다. 한국어는 필수, 영어는 값이 있을 때만 언어별 행으로 저장한다.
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
        insertLanguage(request.getMsgCode(), LANG_KO, request.getMsgKo(), request, loginId);
        if (StringUtils.isNotBlank(request.getMsgEn())) {
            insertLanguage(request.getMsgCode(), LANG_EN, request.getMsgEn(), request, loginId);
        }
        return findSummary(request.getMsgCode());
    }

    /**
     * 메소드명 : updateMessage
     * 하는 일  : 메시지 수정. 언어별 행을 만들거나 고치고, 영어 문구가 비면 영어 행을 지운다. 유형·사용여부는 남은 모든 행에 맞춘다
     * @param msgCode 메시지 코드(URL 경로, 변경 불가)
     * @throws BusinessException 대상 없음(MSG_001)
     */
    @Transactional
    public MessageResponse updateMessage(String msgCode, MessageSaveRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        List<Message> rows = messageMapper.selectMessageRows(msgCode);
        if (rows.isEmpty()) {
            throw new BusinessException(MessageErrorCode.MESSAGE_NOT_FOUND);
        }
        saveLanguage(msgCode, LANG_KO, request.getMsgKo(), request, rows, loginId);
        if (StringUtils.isBlank(request.getMsgEn())) {
            messageMapper.deleteMessage(msgCode, LANG_EN);
        } else {
            saveLanguage(msgCode, LANG_EN, request.getMsgEn(), request, rows, loginId);
        }
        return findSummary(msgCode);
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
        if (messageMapper.deleteMessage(msgCode, null) == 0) {
            throw new BusinessException(MessageErrorCode.MESSAGE_NOT_FOUND);
        }
        log.info("[메시지] 삭제 완료: msgCode={}", msgCode);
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
