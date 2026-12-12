package com.ruda.wcp.module.portal.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.portal.PortalUserResolver;
import com.ruda.wcp.module.portal.dto.PortalDtos;
import com.ruda.wcp.module.portal.mapper.InboxMapper;

import lombok.RequiredArgsConstructor;
import com.ruda.wcp.global.validation.YesNo;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.portal.service.InboxService
 * 프로그램 목적: 마이페이지 알림함(전체·미확인, 선택·전체 읽음)과 알림 수신 설정을 처리하고, 업무 서비스가 알림을 적재할 때 쓰는 notify 를 제공한다.
 *  - 업무 설명: 알림은 tb_ntcn_his 의 PUSH 행이다. 수신을 끈 분류는 목록·미확인 건수에서 제외하고, 적재 시에도 건너뛴다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 알림함 목록  2) 읽음 처리  3) 알림 설정 조회·저장  4) 알림 적재(notify)
 * 코딩 순서 : ① 로그인 사용자 → ② 본인 조건으로 조회·변경
 *  - 책임      : 알림함 업무 규칙 (SQL 은 InboxMapper). 읽음 처리는 receiver_id 조건으로 본인 알림만 바꾼다(IDOR 방지).
 *  - 변경 영향 : /api/portal/notifications, /api/portal/notification-settings, tb_ntcn_his, tb_user_ntcn_setting
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Service // 알림함 업무 서비스
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본은 조회 전용, 변경 메서드만 @Transactional
public class InboxService {

    /** 알림 분류 전체(설정 화면에 항상 이 순서로 보여 준다). */
    private static final List<String> CATEGORIES = List.of("APPROVAL", "LEAVE", "SERVICE", "NOTICE", "BOARD");
    private static final String USE = YesNo.Y;
    private static final String NOT_USE = YesNo.N;
    private static final String RECEIVER_PREFIX = "user:";

    private final InboxMapper mapper;
    private final PortalUserResolver userResolver;

    /**
     * 메소드명 : list
     * 하는 일  : 내 알림함을 최신순으로 반환한다(unread=true 면 미확인만).
     * <pre>[사용처] InboxController.list</pre>
     */
    public PageResponse<PortalDtos.Notification> list(PortalDtos.NotificationSearch condition) {
        Long userId = userResolver.requireUserId();
        long total = mapper.countInbox(userId, condition.isUnread());
        if (total == 0) {
            return PageResponse.of(List.of(), 0, condition);
        }
        List<PortalDtos.Notification> rows = mapper.selectInbox(userId, condition.isUnread(), condition.getSize(), condition.getOffset())
                .stream().map(PortalDtos.Notification::from).toList();
        return PageResponse.of(rows, total, condition);
    }

    /** 선택한 알림을 읽음 처리한다. 남의 알림 ID 는 조건에 맞지 않아 무시된다. */
    @Transactional
    public int markRead(PortalDtos.NotificationReadRequest request) {
        return mapper.markRead(userResolver.requireUserId(), request.ids());
    }

    /** 내 미확인 알림 전체를 읽음 처리한다. */
    @Transactional
    public int markAllRead() {
        return mapper.markAllRead(userResolver.requireUserId());
    }

    /**
     * 메소드명 : getSettings
     * 하는 일  : 분류별 수신 여부를 반환한다. 저장된 설정이 없는 분류는 수신(true)이다.
     * <pre>[사용처] InboxController.getSettings</pre>
     */
    public List<PortalDtos.NotificationSetting> getSettings() {
        Map<String, Boolean> saved = new HashMap<>();
        for (CamelHashMap row : mapper.selectSettings(userResolver.requireUserId())) {
            saved.put(row.getString("categoryCode"), USE.equals(row.getString("useYn")));
        }
        return CATEGORIES.stream().map(code -> new PortalDtos.NotificationSetting(code, saved.getOrDefault(code, true))).toList();
    }

    /** 알림 설정을 저장한다(분류별 변경 후 없으면 등록). 저장 후 최신 설정을 반환한다. */
    @Transactional
    public List<PortalDtos.NotificationSetting> saveSettings(PortalDtos.NotificationSettingRequest request) {
        Long userId = userResolver.requireUserId();
        String loginId = userResolver.loginId();
        for (PortalDtos.NotificationSettingItem item : request.items()) {
            String useYn = item.enabled() ? USE : NOT_USE;
            if (mapper.updateSetting(userId, item.category(), useYn, loginId) == 0) {
                mapper.insertSetting(userId, item.category(), useYn, loginId);
            }
        }
        return getSettings();
    }

    /**
     * 메소드명 : notify
     * 하는 일  : 사용자에게 앱 내 알림 1건을 적재한다. 수신을 끈 분류면 적재하지 않는다.
     * @param linkPath 알림에서 이동할 앱 내부 경로(PortalConstants.PATH_*)
     * <pre>[사용처] ServiceRequestService.decide (이후 결재·휴가 처리 등 다른 업무 Service 에서도 호출)</pre>
     */
    @Transactional
    public void notify(Long receiverId, String category, String subject, String content, String linkPath) {
        if (mapper.countDisabled(receiverId, category) > 0) {
            return;
        }
        mapper.insertInbox(receiverId, RECEIVER_PREFIX + receiverId, category, subject, content, linkPath, userResolver.loginId());
    }
}

/* ============================================================================
 * [코드 리뷰] 알림함 서비스. 데이터 흐름: 로그인 사용자 → 본인 receiver_id 조건 조회·읽음 → 설정은 분류별 변경 후 없으면 등록.
 * - 개선점: 결재·휴가·공지 등 다른 업무의 알림 적재 호출(notify)은 아직 서비스 신청 처리에만 연결했다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) IDOR 방지: 읽음 처리 SQL 에 receiver_id = 로그인 사용자 조건을 넣어, 남의 알림 ID 를 보내도 바뀌지 않게 한다.
 * 2) 기본값이 "수신": 설정 행이 없으면 수신으로 해석해, 신규 사용자도 별도 초기화 없이 동작한다.
 * ============================================================================
 */
