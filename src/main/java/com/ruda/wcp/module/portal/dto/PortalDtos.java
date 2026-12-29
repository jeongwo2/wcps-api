package com.ruda.wcp.module.portal.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import com.ruda.wcp.global.api.PageCondition;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.portal.PortalConstants;
import com.ruda.wcp.global.code.CodeKeys;
import com.ruda.wcp.global.code.CommonCode;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import com.ruda.wcp.global.validation.YesNo;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.portal.dto.PortalDtos
 * 프로그램 목적: 일반사용자 포털(홈·대시보드·즐겨찾기·알림함·서비스 신청·내 신청 이력·통합검색)의 요청·응답 DTO 모음.
 *  - 책임      : 입출력 모양과 검증만 가진다. 응답은 Mapper 의 CamelHashMap 을 from() 으로 변환한다.
 *  - 설계      : 기능별로 파일을 늘리지 않고 한 곳에 모은다(ContentDtos·StandardResponses 와 같은 방식).
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
public final class PortalDtos {

    private PortalDtos() {
    }

    // ----- 즐겨찾기 -----
    public record Favorite(Long menuId, String menuCode, String menuName, String menuUrl) {
        /** 메뉴 테이블의 menu_nm을 화면 응답의 menuName으로 옮긴다. */
        public static Favorite from(CamelHashMap row) {
            return new Favorite(row.getLong("menuId"), row.getString("menuCode"), row.getString("menuNm"), row.getString("menuUrl"));
        }
    }

    /** 즐겨찾기 전체 교체 요청(순서 = 배열 순서). 개수 상한은 Bean Validation 과 Service 에서 모두 검사한다. */
    public record FavoriteSaveRequest(@NotNull @Size(max = 10) List<@NotNull @Positive Long> menuIds) {
    }

    // ----- 알림함 · 알림 설정 -----
    public record Notification(Long id, String category, String subject, String content, String linkPath, boolean read,
            LocalDateTime createdAt) {
        /** 읽은 시각이 있으면 읽음으로 표시하고, 발송 당시 저장된 제목·본문을 반환한다. */
        public static Notification from(CamelHashMap row) {
            return new Notification(row.getLong("ntcnHisId"), row.getString("categoryCode"), row.getString("subjectSnapshot"),
                    row.getString("contentSnapshot"), row.getString("linkPath"), row.getLocalDateTime("readAt") != null,
                    row.getLocalDateTime("createdAt"));
        }
    }

    /** 알림함 검색 조건. unread=true 면 미확인만. */
    @Getter
    @Setter
    public static class NotificationSearch extends PageCondition {
        private boolean unread;
    }

    public record NotificationReadRequest(@NotEmpty @Size(max = 100) List<@NotNull @Positive Long> ids) {
    }

    public record NotificationSetting(String category, boolean enabled) {
    }

    public record NotificationSettingItem(
            @NotNull @Pattern(regexp = "APPROVAL|LEAVE|SERVICE|NOTICE|BOARD") String category, boolean enabled) {
    }

    public record NotificationSettingRequest(@NotEmpty @Size(max = 5) List<@Valid NotificationSettingItem> items) {
    }

    // ----- 서비스 신청 -----
    public record ServiceRequest(Long id, String type, String title, String content, String status, String resultComment,
            String handledBy, LocalDateTime handledAt, LocalDateTime createdAt, String requesterName) {
        /** 신청 행과 신청자 이름을 서비스 신청 화면에 필요한 필드로 옮긴다. */
        public static ServiceRequest from(CamelHashMap row) {
            return new ServiceRequest(row.getLong("svcReqId"), row.getString("svcTypeCode"), row.getString("title"),
                    row.getString("content"), row.getString("statusCode"), row.getString("resultComment"),
                    row.getString("handledBy"), row.getLocalDateTime("handledAt"), row.getLocalDateTime("createdAt"),
                    row.getString("requesterName"));
        }
    }

    /** 저장 전에 trim 하므로 공백만 있는 제목·내용은 요청 단계에서 거절한다. */
    public record ServiceRequestSaveRequest(
            @NotNull @CommonCode(group = CodeKeys.SvcType.GROUP) String type, // 공통코드 SVC_TYPE(사용 중인 코드만)
            @NotBlank @Size(max = 100) String title,
            @NotBlank @Size(max = 2000) String content) {
    }

    /** 처리자(관리자)의 처리 요청. 반려는 comment 필수(Service 검사). */
    public record ServiceDecisionRequest(
            @NotNull @Pattern(regexp = "IN_PROGRESS|COMPLETED|REJECTED") String status,
            @Size(max = 500) String comment) {
    }

    // ----- 포털 홈 · 업무 대시보드 -----
    public record HomeNotice(Long id, String category, String title, boolean pinned, LocalDateTime createdAt) {
        /** pin_yn이 Y인 공지를 홈 화면의 상단 고정 항목으로 표시한다. */
        public static HomeNotice from(CamelHashMap row) {
            return new HomeNotice(row.getLong("noticeId"), row.getString("categoryNm"), row.getString("noticeTitle"),
                    YesNo.Y.equals(row.getString("pinYn")), row.getLocalDateTime("createdAt"));
        }
    }

    public record HomeApproval(Long id, String title, boolean urgent, String drafterName, LocalDateTime createdAt) {
        /** urgent_yn이 Y인 결재 문서를 홈 화면의 긴급 항목으로 표시한다. */
        public static HomeApproval from(CamelHashMap row) {
            return new HomeApproval(row.getLong("aprvDocId"), row.getString("title"), YesNo.Y.equals(row.getString("urgentYn")),
                    row.getString("drafterName"), row.getLocalDateTime("createdAt"));
        }
    }

    public record HomeSchedule(Long id, String kind, String title, String time, boolean done) {
        /** done_yn이 Y인 일정을 홈 화면에서 완료 상태로 표시한다. */
        public static HomeSchedule from(CamelHashMap row) {
            return new HomeSchedule(row.getLong("scheduleId"), row.getString("kind"), row.getString("title"),
                    row.getString("scheduleTime"), YesNo.Y.equals(row.getString("doneYn")));
        }
    }

    public record Home(List<HomeNotice> notices, long waitingApprovalCount, List<HomeApproval> waitingApprovals,
            List<HomeSchedule> todaySchedules, long unreadNotificationCount, List<Favorite> favorites) {
    }

    /** 업무 대시보드: 상태별 건수 맵(예: {PROGRESS=2, APPROVED=5}). 없는 상태는 키가 없다. */
    public record WorkDashboard(long waitingApprovalCount, Map<String, Long> approvals, Map<String, Long> leaves,
            Map<String, Long> services) {
    }

    // ----- 내 신청 이력(결재·휴가·서비스 통합) -----
    @Getter
    @Setter
    public static class MyRequestSearch extends PageCondition {
        @Pattern(regexp = "APPROVAL|LEAVE|SERVICE")
        private String kind;
        @Pattern(regexp = "[A-Z_]{1,20}")
        private String status;
    }

    public record MyRequest(String kind, Long id, String title, String status, LocalDate refDate, LocalDateTime requestedAt) {
        /** 결재·휴가·서비스 신청을 같은 목록 모양으로 합친 조회 결과를 응답으로 옮긴다. */
        public static MyRequest from(CamelHashMap row) {
            return new MyRequest(row.getString("kind"), row.getLong("id"), row.getString("title"), row.getString("statusCode"),
                    row.getLocalDate("refDate"), row.getLocalDateTime("requestedAt"));
        }
    }

    /** 현재 원천에서 조회 가능한 본인 신청 이력 필드. */
    public record ApplicationRow(String bizType, Long id, String title, String status,
            LocalDate refDate, LocalDateTime appliedAt) {
        public static ApplicationRow from(CamelHashMap row) {
            String bizType = switch (row.getString("kind")) {
                case "APPROVAL" -> "APPR";
                case "SERVICE" -> "SVC";
                case "LEAVE" -> "LEAVE";
                default -> row.getString("kind");
            };
            return new ApplicationRow(bizType, row.getLong("id"), row.getString("title"),
                    row.getString("statusCode"), row.getLocalDate("refDate"), row.getLocalDateTime("requestedAt"));
        }
    }

    // ----- 통합검색 -----
    @Getter
    @Setter
    public static class SearchCondition extends PageCondition {
        @NotNull
        @Size(min = 2, max = 50)
        private String keyword;
        @Pattern(regexp = "NOTICE|BOARD|FAQ|LIBRARY|DOCUMENT")
        private String type;
        private LocalDate from;
        private LocalDate to;
    }

    public record SearchResult(String type, Long id, String title, String summary, String path, LocalDateTime createdAt) {
        /** 검색 결과 종류에 맞는 화면 경로를 서버의 허용 목록에서 선택한다. */
        public static SearchResult from(CamelHashMap row) {
            String kind = row.getString("kind");
            return new SearchResult(kind, row.getLong("id"), row.getString("title"), row.getString("summary"),
                    PortalConstants.pathOf(kind), row.getLocalDateTime("createdAt"));
        }
    }
}
