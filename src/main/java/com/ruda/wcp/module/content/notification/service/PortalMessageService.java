package com.ruda.wcp.module.content.notification.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.module.content.notification.dto.response.PortalMessageResponse;
import com.ruda.wcp.module.content.notification.mapper.PortalMessageMapper;
import com.ruda.wcp.global.security.CurrentUserProvider;
import com.ruda.wcp.global.security.UserIdResolver;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명      : PortalMessageService.java
 * 프로그램 목적: 사용자 포털 알림함(받은 알림 조회·읽음·삭제)과 유형별 수신 설정을 본인 기준으로 처리한다.
 * 주요 기능   : list / markRead / delete / getSettings / saveSettings
 * 코딩 순서   : 사용자 확인 → 입력 검증(허용 유형·채널) → 본인 조건 SQL → 응답
 * 변경이력    : 2026.12.23 알림함 운영 API 신규 작성(기존 '서비스 준비 중' 안내 대체)
 * ============================================================================
 */
@Service // 알림함 업무 서비스
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PortalMessageService {
    /** 화면에서 조회할 수 있는 알림 유형. 분류가 없는 알림은 SYSTEM 으로 본다. */
    private static final Set<String> TYPES = Set.of("APPROVAL", "LEAVE", "SERVICE", "NOTICE", "BOARD", "SYSTEM");
    /** 수신 설정을 저장할 수 있는 유형(tb_user_ntcn_setting CHECK 와 동일, SYSTEM 은 설정 대상 아님). */
    private static final List<String> SETTING_TYPES = List.of("APPROVAL", "LEAVE", "SERVICE", "NOTICE", "BOARD");
    private static final String WEB = "web";
    private static final String MAIL = "mail";

    private final PortalMessageMapper mapper;
    private final UserIdResolver userIdResolver; // 로그인 사용자 PK 조회(공통)
    private final CurrentUserProvider currentUserProvider;

    /** 본인 화면 알림 목록. type 이 비어 있으면 전체. */
    public List<PortalMessageResponse> list(String type, boolean unreadOnly) {
        if (type != null && !type.isBlank() && !TYPES.contains(type)) throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        return mapper.selectMessages(userId(), type, unreadOnly).stream().map(PortalMessageResponse::from).toList();
    }

    /** 선택한 본인 알림을 읽음 처리한다. 남의 알림 ID 는 조건에 걸려 무시된다. */
    @Transactional
    public void markRead(List<Long> ids) {
        mapper.markRead(userId(), ids, currentUserProvider.getLoginId());
    }

    /** 선택한 본인 알림을 삭제한다. 한 건도 삭제되지 않으면 대상 없음으로 응답한다. */
    @Transactional
    public void delete(List<Long> ids) {
        if (mapper.deleteMessages(userId(), ids) == 0) throw new BusinessException(CommonErrorCode.NOT_FOUND);
    }

    /** 유형별 수신 설정. 저장된 값이 없으면 DB 기본값(화면 알림·이메일 모두 수신)으로 응답한다. */
    public Map<String, Map<String, Boolean>> getSettings() {
        Map<String, Map<String, Boolean>> result = new LinkedHashMap<>();
        SETTING_TYPES.forEach(type -> result.put(type, Map.of(WEB, true, MAIL, true)));
        mapper.selectSettings(userId()).forEach(row -> {
            String type = row.getString("categoryCode");
            if (SETTING_TYPES.contains(type)) {
                result.put(type, Map.of(WEB, "Y".equals(row.getString("webYn")), MAIL, "Y".equals(row.getString("mailYn"))));
            }
        });
        return result;
    }

    /** 유형별 수신 설정을 저장한다. 허용되지 않은 유형은 입력 오류로 거부한다. */
    @Transactional
    public void saveSettings(Map<String, Map<String, Boolean>> settings) {
        if (settings.isEmpty() || !SETTING_TYPES.containsAll(settings.keySet())) throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        Long userId = userId();
        String loginId = currentUserProvider.getLoginId();
        settings.forEach((type, channels) -> {
            String web = yn(channels.get(WEB));
            String mail = yn(channels.get(MAIL));
            if (mapper.updateSetting(userId, type, web, mail, loginId) == 0) {
                mapper.insertSetting(userId, type, web, mail, loginId);
            }
        });
    }

    private static String yn(Boolean value) {
        return Boolean.TRUE.equals(value) ? "Y" : "N";
    }

    private Long userId() {
        return userIdResolver.requireUserId(currentUserProvider.getLoginId());
    }
}

/* [코드 리뷰]
 * - 기능: 모든 조회·변경은 로그인 사용자 본인 조건으로만 실행한다(IDOR 방지).
 * - 데이터 흐름: 컨트롤러 → 허용 유형 검증 → Mapper(본인 조건 SQL).
 * - 개선점: TODO:[개선안] 삭제는 현재 물리 삭제다. 발송 이력 보존이 필요하면 tb_ntcn_his 에 삭제 표시 컬럼 추가(DDL 승인 필요).
 * [초보자 핵심 개념]
 * 1) 소유자 조건을 SQL 에 넣으면 남의 데이터 ID 를 보내도 처리되지 않는다.
 * 2) 업데이트 0건이면 삽입하는 방식은 DB 종류와 무관하게 동작한다.
 */
