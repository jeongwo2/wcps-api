package com.ruda.wcp.module.portal.inbox.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.time.LocalDateTime;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.portal.PortalUserResolver;
import com.ruda.wcp.module.portal.dto.PortalDtos;
import com.ruda.wcp.module.portal.inbox.mapper.InboxMapper;
import com.ruda.wcp.module.portal.inbox.controller.CommonNotificationSearch;

import lombok.RequiredArgsConstructor;
import com.ruda.wcp.global.validation.YesNo;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.portal.inbox.service.InboxService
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

    /** 헤더의 미확인 건수는 알림함과 같은 본인·채널·수신 설정 조건으로 센다. */
    public long unreadCount() {
        return mapper.countInbox(userResolver.requireUserId(), true);
    }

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

    /** 설계의 공통 경로에 쓰는 본인 알림 목록. */
    public CommonList listCommon(CommonNotificationSearch condition) {
        if (condition.getFrom() != null && condition.getTo() != null
                && condition.getFrom().isAfter(condition.getTo())) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        List<String> categories = switch (condition.getGroup()) {
            case "ALL" -> null;
            case "APPR_LEAVE" -> List.of("APPROVAL", "APPR", "LEAVE");
            case "ATT_CAL" -> List.of("ATT", "TASK", "CAL");
            case "COMM" -> List.of("NOTICE", "BOARD", "BRD");
            case "SVC" -> List.of("SERVICE", "SVC");
            case "SEC_SYS" -> List.of("SEC", "AUTH");
            default -> throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        };
        CamelHashMap filter = new CamelHashMap()
                .set("categories", categories)
                .set("fromAt", condition.getFrom() == null ? null : condition.getFrom().atStartOfDay())
                .set("toExclusive", condition.getTo() == null ? null : condition.getTo().plusDays(1).atStartOfDay())
                .set("readYn", condition.getReadYn())
                .set("keyword", condition.getKeyword() == null || condition.getKeyword().isBlank()
                        ? null : condition.getKeyword().trim())
                .set("sort", condition.getSort())
                .set("size", condition.getSize())
                .set("offset", condition.getOffset());
        Long userId = userResolver.requireUserId();
        long total = mapper.countCommonInbox(userId, false, filter);
        List<CommonItem> items = total == 0 ? List.of() : mapper.selectCommonInbox(userId, false, filter)
                .stream().map(this::toCommonItem).toList();
        return new CommonList(items, total, LocalDateTime.now());
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CommonItem(Long notificationId, String type, String group, String title,
            LocalDateTime receivedAt, LocalDateTime readAt) { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CommonList(List<CommonItem> list, long total, LocalDateTime asOf) { }

    private CommonItem toCommonItem(CamelHashMap row) {
        String category = row.getString("categoryCode");
        String group = switch (category) {
            case "APPROVAL", "APPR", "LEAVE" -> "APPR_LEAVE";
            case "ATT", "TASK", "CAL" -> "ATT_CAL";
            case "NOTICE", "BOARD", "BRD" -> "COMM";
            case "SERVICE", "SVC" -> "SVC";
            case "SEC", "AUTH" -> "SEC_SYS";
            default -> "OTHER";
        };
        String type = switch (category) {
            case "APPROVAL" -> "APPR";
            case "BOARD" -> "BRD";
            case "SERVICE" -> "SVC";
            default -> category;
        };
        return new CommonItem(row.getLong("ntcnHisId"), type, group, row.getString("subjectSnapshot"),
                row.getLocalDateTime("createdAt"), row.getLocalDateTime("readAt"));
    }

    /** 알림함과 같은 본인·채널·수신 설정 조건으로 상세를 조회한다. */
    public PortalDtos.Notification get(Long id) {
        CamelHashMap row = mapper.selectInboxItem(userResolver.requireUserId(), id, false);
        if (row == null) throw new BusinessException(CommonErrorCode.NOT_FOUND);
        return PortalDtos.Notification.from(row);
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
     * <pre>[사용처] ServiceRequestService.decide</pre>
     */
    @Transactional
    public void notify(Long receiverId, String category, String subject, String content, String linkPath) {
        notify(receiverId, category, subject, content, linkPath, userResolver.loginId());
    }

    /**
     * 메소드명 : notify
     * 하는 일  : 발신 주체를 지정해 알림을 적재한다. 로그인 사용자가 없는 배치에서 쓴다.
     * @param actor 감사 컬럼에 남길 발신 주체
     * <pre>[사용처] ProxyNotiService</pre>
     */
    @Transactional
    public void notify(Long receiverId, String category, String subject, String content, String linkPath, String actor) {
        if (mapper.countDisabled(receiverId, category) > 0) {
            return;
        }
        mapper.insertInbox(receiverId, RECEIVER_PREFIX + receiverId, category, subject, content, linkPath, actor);
    }
}

/* ============================================================================
 * [코드 리뷰] 알림함 서비스. 데이터 흐름: 로그인 사용자 → 본인 receiver_id 조건 조회·읽음 → 설정은 분류별 변경 후 없으면 등록.
 * - 현재 알림 적재 호출처는 서비스 신청 처리다. 다른 업무의 알림 연결은 구현되어 있지 않다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) IDOR 방지: 읽음 처리 SQL 에 receiver_id = 로그인 사용자 조건을 넣어, 남의 알림 ID 를 보내도 바뀌지 않게 한다.
 * 2) 기본값이 "수신": 설정 행이 없으면 수신으로 해석해, 신규 사용자도 별도 초기화 없이 동작한다.
 * ============================================================================
 */
