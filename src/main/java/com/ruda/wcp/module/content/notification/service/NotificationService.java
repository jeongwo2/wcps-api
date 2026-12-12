package com.ruda.wcp.module.content.notification.service;

import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.module.content.notification.NotificationErrorCode;
import com.ruda.wcp.module.content.notification.dto.request.NotificationHistorySearchRequest;
import com.ruda.wcp.module.content.notification.dto.request.NotificationTemplateSaveRequest;
import com.ruda.wcp.module.content.notification.dto.request.NotificationTemplateSearchRequest;
import com.ruda.wcp.module.content.notification.dto.response.NotificationHistoryResponse;
import com.ruda.wcp.module.content.notification.dto.response.NotificationTemplateResponse;
import com.ruda.wcp.module.content.notification.mapper.NotificationMapper;
import com.ruda.wcp.module.content.notification.model.NotificationTemplate;
import com.ruda.wcp.shared.auth.AdministratorChecker;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notification.service.NotificationService
 * 프로그램 목적: 알림 템플릿 관리와 발송 이력 조회·재발송 요청
 *  - 업무 설명: 최고관리자만 접근한다. 템플릿은 HTML 태그와 허용 목록 밖의 치환 변수를 서버에서도 막는다.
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
public class NotificationService {

    private static final Pattern HTML_TAG = Pattern.compile("<[^>]*>");
    private static final Pattern VARIABLE = Pattern.compile("\\{\\{([^}]*)\\}\\}");
    /** 본문에서 쓸 수 있는 치환 변수 (그 외 변수는 값이 채워지지 않아 알림이 깨진다) */
    private static final Set<String> ALLOWED_VARIABLES = Set.of("name", "title", "date", "link");

    private final NotificationMapper notificationMapper;
    private final AdministratorChecker administratorChecker;

    /**
     * 메소드명 : getTemplates
     * 하는 일  : 알림 템플릿 목록을 검색·페이징 조회한다.
     * @param condition 검색 조건·페이지 정보
     * @return 목록과 전체 건수
     * @throws BusinessException COM_403
     * <pre>
     *  [사용처] NotificationController.getTemplates
     * </pre>
     */
    public PageResponse<NotificationTemplateResponse> getTemplates(NotificationTemplateSearchRequest condition) {
        administratorChecker.requireAdministrator();
        long totalCount = notificationMapper.countTemplateList(condition);
        if (totalCount == 0) {
            return PageResponse.of(List.of(), 0, condition);
        }
        List<NotificationTemplateResponse> content = notificationMapper.selectTemplateList(condition).stream()
                .map(NotificationTemplateResponse::from).toList();
        return PageResponse.of(content, totalCount, condition);
    }

    /**
     * 메소드명 : createTemplate
     * 하는 일  : 알림 템플릿을 등록한다. 코드 필수·중복·내용(채널별 규칙)을 확인한다.
     * @param request 템플릿 등록 요청
     * @return 등록된 템플릿
     * @throws BusinessException COM_400, TEMPLATE_DUPLICATED, COM_403
     * <pre>
     *  [사용처] NotificationController.createTemplate
     * </pre>
     */
    @Transactional
    public NotificationTemplateResponse createTemplate(NotificationTemplateSaveRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        if (request.getTmplCode() == null || request.getTmplCode().isBlank()) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        if (notificationMapper.countTemplateByCode(request.getTmplCode()) > 0) {
            throw new BusinessException(NotificationErrorCode.TEMPLATE_DUPLICATED);
        }
        validateContent(request);
        NotificationTemplate template = request.toModel(null);
        template.markCreatedBy(loginId);
        notificationMapper.insertTemplate(template);
        log.info("[알림] 템플릿 등록 완료: ntcnTmplId={}", template.getNtcnTmplId());
        return NotificationTemplateResponse.from(findTemplate(template.getNtcnTmplId()));
    }

    /**
     * 메소드명 : updateTemplate
     * 하는 일  : 알림 템플릿을 수정한다. 템플릿 코드는 업무 키라 기존 값을 유지한다.
     * @param ntcnTmplId 템플릿 PK
     * @param request 템플릿 수정 요청
     * @return 수정된 템플릿
     * @throws BusinessException TEMPLATE_NOT_FOUND, COM_403
     * <pre>
     *  [사용처] NotificationController.updateTemplate
     * </pre>
     */
    @Transactional
    public NotificationTemplateResponse updateTemplate(Long ntcnTmplId, NotificationTemplateSaveRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        NotificationTemplate current = findTemplate(ntcnTmplId);
        validateContent(request);
        NotificationTemplate template = request.toModel(ntcnTmplId);
        template.setTmplCode(current.getTmplCode()); // 템플릿 코드는 업무 키라 변경하지 않는다
        template.markUpdatedBy(loginId);
        notificationMapper.updateTemplate(template);
        log.info("[알림] 템플릿 수정 완료: ntcnTmplId={}", ntcnTmplId);
        return NotificationTemplateResponse.from(findTemplate(ntcnTmplId));
    }

    /**
     * 메소드명 : deleteTemplate
     * 하는 일  : 알림 템플릿을 삭제한다. 발송 이력이 있으면 삭제할 수 없다.
     * @param ntcnTmplId 템플릿 PK
     * @throws BusinessException TEMPLATE_NOT_FOUND, TEMPLATE_IN_USE, COM_403
     * <pre>
     *  [사용처] NotificationController.deleteTemplate
     * </pre>
     */
    @Transactional
    public void deleteTemplate(Long ntcnTmplId) {
        administratorChecker.requireAdministrator();
        findTemplate(ntcnTmplId);
        if (notificationMapper.countHistoryByTemplate(ntcnTmplId) > 0) {
            throw new BusinessException(NotificationErrorCode.TEMPLATE_IN_USE);
        }
        notificationMapper.deleteTemplate(ntcnTmplId);
        log.info("[알림] 템플릿 삭제 완료: ntcnTmplId={}", ntcnTmplId);
    }

    /**
     * 메소드명 : getHistories
     * 하는 일  : 알림 발송 이력 목록을 검색·페이징 조회한다.
     * @param condition 검색 조건·페이지 정보
     * @return 목록과 전체 건수
     * @throws BusinessException COM_403
     * <pre>
     *  [사용처] NotificationController.getHistories
     * </pre>
     */
    public PageResponse<NotificationHistoryResponse> getHistories(NotificationHistorySearchRequest condition) {
        administratorChecker.requireAdministrator();
        long totalCount = notificationMapper.countHistoryList(condition);
        if (totalCount == 0) {
            return PageResponse.of(List.of(), 0, condition);
        }
        List<NotificationHistoryResponse> content = notificationMapper.selectHistoryList(condition).stream()
                .map(NotificationHistoryResponse::from).toList();
        return PageResponse.of(content, totalCount, condition);
    }

    /**
     * 메소드명 : requestRetry
     * 하는 일  : 실패한 발송 건을 재발송 대기(PENDING)로 바꾼다. 실제 발송은 발송 배치가 대기 건을 처리한다
     * @throws BusinessException 실패(FAIL) 건이 아니거나 없으면 409(NTF_005)
     */
    @Transactional
    public void requestRetry(Long ntcnHisId) {
        String loginId = administratorChecker.requireAdministrator();
        // [주의] 성공 건까지 재발송하면 사용자에게 중복 알림이 가므로 FAIL 상태만 갱신한다(SQL 조건)
        if (notificationMapper.requestRetry(ntcnHisId, loginId) == 0) {
            throw new BusinessException(NotificationErrorCode.HISTORY_NOT_RETRYABLE);
        }
    }

    /** 제목·본문에 HTML 태그가 있거나 허용되지 않은 치환 변수가 있으면 거부한다 (XSS 예방) */
    private void validateContent(NotificationTemplateSaveRequest request) {
        String text = request.getSubjectTmpl() + request.getTmplCntnt();
        boolean invalid = HTML_TAG.matcher(text).find();
        Matcher matcher = VARIABLE.matcher(request.getTmplCntnt());
        while (!invalid && matcher.find()) {
            invalid = !ALLOWED_VARIABLES.contains(matcher.group(1));
        }
        if (invalid) {
            throw new BusinessException(NotificationErrorCode.TEMPLATE_INVALID_CONTENT);
        }
    }

    /**
     * 메소드명 : findTemplate
     * 하는 일  : 알림 템플릿 1건을 조회하고 없으면 예외를 던진다.
     * @param ntcnTmplId 템플릿 PK
     * @return 템플릿
     * @throws BusinessException TEMPLATE_NOT_FOUND
     * <pre>
     *  [사용처] create·update·delete
     * </pre>
     */
    private NotificationTemplate findTemplate(Long ntcnTmplId) {
        return notificationMapper.selectTemplate(ntcnTmplId)
                .orElseThrow(() -> new BusinessException(NotificationErrorCode.TEMPLATE_NOT_FOUND));
    }
}

/* ============================================================================
 * [코드 리뷰] 알림 템플릿·발송 이력 서비스. 데이터 흐름: 관리자 확인 → 템플릿 내용 검증(HTML 태그·허용 변수) → 저장 / 재발송은 FAIL 건만 PENDING 으로 변경.
 * - 실제 발송은 발송 배치가 처리한다. 이력이 있는 템플릿은 삭제할 수 없다.
 * - 보안 관련: 템플릿 HTML 태그 차단(XSS 예방) → SonarQube·ZAP 점검 대상.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 치환 변수 허용 목록: {{name}} 같은 변수는 허용된 이름만 쓰게 해 알림이 깨지거나 임의 값이 들어가는 것을 막는다.
 * 2) 상태 조건부 UPDATE: 재발송을 FAIL 상태에만 허용하는 조건을 SQL 에 두어 동시 요청에서도 중복 발송을 막는다.
 * ============================================================================
 */
