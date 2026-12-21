package com.ruda.wcp.module.content.notification.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.ruda.wcp.global.request.PageCondition;
import com.ruda.wcp.global.validation.YesNo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notification.dto.NotifTplRequests
 * 프로그램 목적: 알림 템플릿 관리(CSM_MSG_TPL) 요청 DTO 묶음. JSON 은 snake_case, 쿼리 DTO 는 setter 별칭으로 snake_case 를 받는다.
 *  - 낙관적 잠금 version 은 대상 행의 updated_at(채널 설정은 NOTIF 설정 행의 최대 updated_at)이다.
 * 변경이력: 2026.12.15  WCPS    최초작성 (설계서 SDS-CSM_MSG_TPL v0.1)
 * ============================================================================
 */
public final class NotifTplRequests {

    public static final int REASON_MAX = 200;
    public static final int TPL_CODE_MAX = 30;
    private static final String YN_ALL = "^(ALL|Y|N)$";

    private NotifTplRequests() {
    }

    /** 템플릿 목록 검색 조건. 사용 기본값은 Y, 'ALL' 은 조건 없음. */
    @Getter
    @Setter
    public static class TplSearch extends PageCondition {
        @Pattern(regexp = "^(ALL|APPR|ATT|LEAVE|CAL|SVC|STD|BRD)$")
        private String notifTypeCode;
        @Pattern(regexp = "^(ALL|WEB|MAIL|SMS|PUSH)$")
        private String channelCode;
        @Size(max = 100)
        private String keyword;
        @Pattern(regexp = YN_ALL)
        private String urgentYn;
        @Pattern(regexp = YN_ALL)
        private String useYn = "Y";

        public void setNotif_type_code(String v) {
            this.notifTypeCode = v;
        }

        public void setChannel_code(String v) {
            this.channelCode = v;
        }

        public void setUrgent_yn(String v) {
            this.urgentYn = v;
        }

        public void setUse_yn(String v) {
            this.useYn = v;
        }
    }

    /** 변경 이력 조회 조건(기간은 KST 날짜, 기본 최근 6개월). */
    @Getter
    @Setter
    public static class HistSearch extends PageCondition {
        private LocalDate from;
        private LocalDate to;
        @Pattern(regexp = "^(CREATE|UPDATE|USE|TEST)$")
        private String changeType;

        public void setChange_type(String v) {
            this.changeType = v;
        }
    }

    /** 채널 1개의 문구. 채널별로 쓰는 항목만 채운다(WEB: title/body/link_url, MAIL: title/body_fmt/body, SMS: send_mode 등/body, PUSH: title/body). */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonPropertyOrder({"use_yn", "title", "body_fmt", "send_mode", "talk_tpl_code", "talk_stat_code", "body", "link_url"})
    public record ChannelItem(
            @YesNo String useYn,
            @Size(max = 250) String title,
            @Size(max = 4000) String body,
            @Size(max = 200) String linkUrl,
            @Pattern(regexp = "^(TEXT|HTML)$") String bodyFmt,
            @Pattern(regexp = "^(TALK_FIRST|SMS_ONLY)$") String sendMode,
            @Size(max = 40) String talkTplCode,
            @Pattern(regexp = "^(APPROVED|REVIEW|REJECTED)$") String talkStatCode) {
    }

    /** 템플릿 등록·수정 본문. 등록은 tpl_code 필수·version 없음, 수정은 version 필수·tpl_code 무시. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record TplSave(
            @Pattern(regexp = "^[A-Z][A-Z0-9_]{1,29}$") String tplCode,
            @NotBlank @Size(max = 100) String tplNm,
            @NotBlank @Pattern(regexp = "^(APPR|ATT|LEAVE|CAL|SVC|STD|BRD)$") String notifTypeCode,
            @NotBlank @YesNo String urgentYn,
            @NotNull @Size(min = 1, max = 4) Map<@Pattern(regexp = "^(WEB|MAIL|SMS|PUSH)$") String, @Valid ChannelItem> channelBody,
            LocalDateTime version,
            @Size(max = REASON_MAX) String changeReason) {
    }

    /** 사용 전환. 중지(N)는 사유 필수. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record UseChange(
            @NotNull @Positive Long tplId,
            @NotBlank @YesNo String useYn,
            @NotNull LocalDateTime version,
            @Size(max = REASON_MAX) String changeReason) {
    }

    /** 미리보기(저장하지 않는다). sample_vars 가 없으면 변수 사전의 예시 값을 쓴다. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Preview(
            @NotBlank @Pattern(regexp = "^(APPR|ATT|LEAVE|CAL|SVC|STD|BRD)$") String notifTypeCode,
            @NotNull @Size(min = 1, max = 4) Map<@Pattern(regexp = "^(WEB|MAIL|SMS|PUSH)$") String, @Valid ChannelItem> channelBody,
            @Size(max = 20) Map<@Size(max = 50) String, @Size(max = 200) String> sampleVars) {
    }

    /**
     * 테스트 발송 요청. 받는 사람은 항상 로그인한 본인이라 수신자 항목이 없다.
     * 알 수 없는 항목(user_id·addr·to 등)이 오면 {@link #getExtraKeys()} 에 모아 Service 가 거부한다.
     */
    @Getter
    @Setter
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public static class TestSend {
        @Positive
        private Long tplId;
        @NotBlank
        @Pattern(regexp = "^(APPR|ATT|LEAVE|CAL|SVC|STD|BRD)$")
        private String notifTypeCode;
        @NotNull
        @Size(min = 1, max = 4)
        private Map<@Pattern(regexp = "^(WEB|MAIL|SMS|PUSH)$") String, @Valid ChannelItem> channelBody;
        @Size(max = 20)
        private Map<@Size(max = 50) String, @Size(max = 200) String> sampleVars;
        @NotNull
        @Size(min = 1, max = 4)
        private List<@Pattern(regexp = "^(WEB|MAIL|SMS|PUSH)$") String> channels;
        @JsonIgnore
        private final List<String> extraKeys = new ArrayList<>();

        @JsonAnySetter
        public void collectExtra(String key, Object value) {
            this.extraKeys.add(key);
        }
    }

    /** 채널 공통 설정 저장. 값은 Service 에서 범위·형식을 다시 검증한다. 비밀값(SMTP 비밀번호, 중계사 키) 항목은 두지 않는다. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ConfigSave(
            @NotNull Map<@Pattern(regexp = "^(WEB|MAIL|SMS|PUSH)$") String, @Pattern(regexp = YesNo.REGEXP) String> channelOn,
            @Size(max = 100) String mailSender,
            @Size(max = 50) String mailSenderNm,
            @Size(max = 13) String smsSender,
            @Size(max = 30) String talkProfile,
            @NotBlank @YesNo String quietUseYn,
            @Size(max = 5) String quietStartHm,
            @Size(max = 5) String quietEndHm,
            Integer autoRetryCnt,
            Integer retryIntervalMin,
            Integer manualResendMax,
            Integer testLimitMin,
            Integer testLimitDay,
            Integer webKeepDays,
            LocalDateTime version,
            @Size(max = REASON_MAX) String changeReason) {
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 템플릿 검색·이력 조건, 저장·사용 전환·미리보기·테스트 발송·설정 저장 요청. 형식 검증은 Bean Validation, 업무 검증(변수·길이)은 Service.
 * - 데이터 흐름: JSON(snake_case) → record/DTO → NotifTplAdminService. channel_body 는 키 4개만 허용한다.
 * - 개선점: TODO:[개선안] 변수 사전·알림유형을 공통코드(NOTIF_TYPE/NOTIF_VAR)로 옮기면 @Pattern 하드코딩을 줄일 수 있다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 과다 할당 방지: 테스트 발송에 수신자 필드를 두지 않고, 모르는 필드는 @JsonAnySetter 로 모아 거부한다.
 * 2) 낙관적 잠금: 화면이 읽은 version(updated_at)을 저장 때 돌려보내 다른 사람이 먼저 저장했는지 비교한다.
 * ============================================================================
 */
