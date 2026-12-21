package com.ruda.wcp.module.content.notification.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notification.dto.NotifTplResponses
 * 프로그램 목적: 알림 템플릿 관리(CSM_MSG_TPL) 응답 DTO 묶음(JSON snake_case). 일시는 KST 이다.
 * 변경이력: 2026.12.15  WCPS    최초작성
 * ============================================================================
 */
public final class NotifTplResponses {

    private NotifTplResponses() {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record TplRow(Long tplId, String tplCode, String tplNm, String notifTypeCode, String notifTypeNm, String urgentYn, String useYn,
            List<String> channels, String updatedByNm, LocalDateTime updatedAt) {
    }

    /** 목록 + 사용/중지 건수(검색 조건과 무관한 전체 기준) */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record TplList(List<TplRow> list, long total, long useCnt, long stopCnt) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record TplDetail(Long tplId, String tplCode, String tplNm, String notifTypeCode, String urgentYn, String useYn,
            Map<String, NotifTplRequests.ChannelItem> channelBody, LocalDateTime version, long recentSendCnt, long recentFailCnt,
            String updatedByNm, LocalDateTime updatedAt) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record SaveResult(Long tplId, LocalDateTime version) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Availability(boolean available) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Usage(long sendCnt30d, long failCnt30d, long pendingCnt) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record UseResult(Long tplId, String useYn, LocalDateTime version) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Variable(String key, String label, boolean required, String sample) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Rendered(String title, String body, int bytes, String msgKind) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record PreviewResult(Map<String, Rendered> channels, List<String> warnings) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record TargetChannel(String code, String addrMasked, boolean available) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record TestTargets(List<TargetChannel> channels, long remainMin, long remainDay) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record TestChannelResult(String channel, String status, String addrMasked) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record TestResult(String requestId, List<TestChannelResult> results, long remainMin, long remainDay) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record HistRow(Long historyId, LocalDateTime changedAt, String changeType, String beforeVal, String afterVal, String changeReason,
            String changedByNm) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ChannelConfig(Map<String, String> channelOn, String mailSender, String mailSenderNm, String smsSender, String talkProfile,
            String quietUseYn, String quietStartHm, String quietEndHm, int autoRetryCnt, int retryIntervalMin, int manualResendMax,
            int testLimitMin, int testLimitDay, int webKeepDays, LocalDateTime version) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ConfigSaveResult(LocalDateTime version) {
    }
}
