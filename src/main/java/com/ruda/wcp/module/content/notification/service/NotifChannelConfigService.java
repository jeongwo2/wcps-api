package com.ruda.wcp.module.content.notification.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.content.notification.NotificationErrorCode;
import com.ruda.wcp.module.content.notification.dto.NotifTplRequests;
import com.ruda.wcp.module.content.notification.dto.NotifTplResponses;
import com.ruda.wcp.module.content.notification.mapper.NotifTplAdminMapper;
import com.ruda.wcp.global.security.AdministratorChecker;
import com.ruda.wcp.global.audit.HistoryRecorder;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notification.service.NotifChannelConfigService
 * 프로그램 목적: 알림 채널 공통 설정(채널 사용, 발신 정보, 야간 방해금지, 재시도, 테스트 한도) 조회·저장
 *  - 업무 설명: tb_sys_config(conf_cat_code NOTIF)에 키별로 저장한다. 행이 없으면 기본값을 돌려준다. 비밀값(SMTP 비밀번호, 중계사 키)은 다루지 않는다.
 *  - 낙관적 잠금 version 은 NOTIF 설정 행의 최대 updated_at 이다(설정 행이 아직 없으면 null).
 * 변경이력: 2026.12.15  WCPS    최초작성 (설계서 SDS-CSM_MSG_TPL v0.1)
 * ============================================================================
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true) // 기본은 조회 전용, 저장 메서드만 @Transactional
public class NotifChannelConfigService {

    private static final String YES = "Y";
    private static final int HISTORY_VALUE_MAX = 400;
    private static final String NO = "N";
    private static final String CHNL_PREFIX = "NOTIF.CHNL.";
    private static final String K_MAIL_SENDER = "NOTIF.MAIL.SENDER";
    private static final String K_MAIL_SENDER_NM = "NOTIF.MAIL.SENDER_NM";
    private static final String K_SMS_SENDER = "NOTIF.SMS.SENDER";
    private static final String K_TALK_PROFILE = "NOTIF.TALK.PROFILE";
    private static final String K_QUIET_USE = "NOTIF.QUIET.USE";
    private static final String K_QUIET_START = "NOTIF.QUIET.START";
    private static final String K_QUIET_END = "NOTIF.QUIET.END";
    private static final String K_AUTO_RETRY = "NOTIF.RETRY.AUTO_CNT";
    private static final String K_RETRY_INTERVAL = "NOTIF.RETRY.INTERVAL_MIN";
    private static final String K_MANUAL_MAX = "NOTIF.RETRY.MANUAL_MAX";
    private static final String K_TEST_MIN = "NOTIF.TEST.LIMIT_MIN";
    private static final String K_TEST_DAY = "NOTIF.TEST.LIMIT_DAY";
    private static final String K_WEB_KEEP = "NOTIF.WEB.KEEP_DAYS";
    private static final String TYPE_STRING = "STRING";
    private static final String TYPE_NUMBER = "NUMBER";
    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]{1,64}@[A-Za-z0-9.-]{1,60}\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE = Pattern.compile("^[0-9-]{8,13}$");
    private static final Pattern TALK_PROFILE = Pattern.compile("^@[A-Za-z0-9_]{1,29}$");
    private static final Pattern HM = Pattern.compile("^([01]\\d|2[0-3]):(00|30)$");

    /** 기본값(설정 행이 없을 때) */
    private static final Map<String, String> DEFAULTS = new LinkedHashMap<>();

    static {
        DEFAULTS.put(CHNL_PREFIX + "WEB.ON", YES);
        DEFAULTS.put(CHNL_PREFIX + "MAIL.ON", YES);
        DEFAULTS.put(CHNL_PREFIX + "SMS.ON", YES);
        DEFAULTS.put(CHNL_PREFIX + "PUSH.ON", NO);
        DEFAULTS.put(K_MAIL_SENDER, "noreply@example.com");
        DEFAULTS.put(K_MAIL_SENDER_NM, "기업통합포털");
        DEFAULTS.put(K_SMS_SENDER, "0200000000");
        DEFAULTS.put(K_TALK_PROFILE, "@wcps_portal");
        DEFAULTS.put(K_QUIET_USE, YES);
        DEFAULTS.put(K_QUIET_START, "21:00");
        DEFAULTS.put(K_QUIET_END, "08:00");
        DEFAULTS.put(K_AUTO_RETRY, "3");
        DEFAULTS.put(K_RETRY_INTERVAL, "1");
        DEFAULTS.put(K_MANUAL_MAX, "5");
        DEFAULTS.put(K_TEST_MIN, "5");
        DEFAULTS.put(K_TEST_DAY, "50");
        DEFAULTS.put(K_WEB_KEEP, "30");
    }

    private final NotifTplAdminMapper mapper;
    private final AdministratorChecker administratorChecker;
    private final HistoryRecorder historyRecorder;

    /**
     * 메소드명 : getConfig
     * 하는 일  : 채널 공통 설정을 읽는다(없는 키는 기본값). 비밀값 항목은 없다.
     * @return 설정과 version(없으면 null)
     * @throws BusinessException COM_403
     * <pre>
     *  [사용처] NotifTplAdminController.getConfig
     * </pre>
     */
    public NotifTplResponses.ChannelConfig getConfig() {
        administratorChecker.requireAdministrator();
        List<CamelHashMap> rows = mapper.selectConfigs();
        Map<String, String> v = merge(rows);
        Map<String, String> on = new LinkedHashMap<>();
        NotifTplCatalog.CHANNELS.forEach(ch -> on.put(ch, v.get(CHNL_PREFIX + ch + ".ON")));
        return new NotifTplResponses.ChannelConfig(on, v.get(K_MAIL_SENDER), v.get(K_MAIL_SENDER_NM), v.get(K_SMS_SENDER), v.get(K_TALK_PROFILE),
                v.get(K_QUIET_USE), v.get(K_QUIET_START), v.get(K_QUIET_END), num(v, K_AUTO_RETRY), num(v, K_RETRY_INTERVAL), num(v, K_MANUAL_MAX),
                num(v, K_TEST_MIN), num(v, K_TEST_DAY), num(v, K_WEB_KEEP), maxUpdated(rows));
    }

    /** 서버 내부용: 설정 값 맵(관리자 확인 없음, 테스트 발송 한도·채널 사용 확인에 사용) */
    Map<String, String> values() {
        return merge(mapper.selectConfigs());
    }

    int testLimitMin(Map<String, String> v) {
        return num(v, K_TEST_MIN);
    }

    int testLimitDay(Map<String, String> v) {
        return num(v, K_TEST_DAY);
    }

    boolean channelOn(Map<String, String> v, String ch) {
        return YES.equals(v.get(CHNL_PREFIX + ch + ".ON"));
    }

    /**
     * 메소드명 : saveConfig
     * 하는 일  : 채널 공통 설정을 검증해 키별로 저장한다(UPDATE 후 없으면 INSERT). version 이 다르면 충돌.
     * @param req 저장 요청
     * @return 새 version
     * @throws BusinessException NTF_016, COM_409, COM_403
     * <pre>
     *  [사용처] NotifTplAdminController.saveConfig
     *  [3 단계] 핵심 로직: 1) 검증 2) 행 잠금·version 비교 3) 키별 저장 4) 변경 이력
     * </pre>
     */
    @Transactional
    public NotifTplResponses.ConfigSaveResult saveConfig(NotifTplRequests.ConfigSave req) {
        String actor = administratorChecker.requireAdministrator();
        List<CamelHashMap> rows = mapper.selectConfigsForUpdate();
        LocalDateTime current = maxUpdated(rows);
        if (current != null && !current.equals(req.version())) { // 다른 관리자가 먼저 저장
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        Map<String, String> before = merge(rows);
        Map<String, String> after = new LinkedHashMap<>(before);
        applyRequest(req, after);
        List<String> changed = new ArrayList<>();
        for (Map.Entry<String, String> e : after.entrySet()) {
            if (Objects.equals(before.get(e.getKey()), e.getValue()) && hasRow(rows, e.getKey())) {
                continue;
            }
            upsert(e.getKey(), e.getValue(), actor);
            changed.add(e.getKey());
        }
        if (!changed.isEmpty()) { // 값은 이력에 남기지 않고 바뀐 키 이름만 남긴다(발신 정보 노출 최소화)
            historyRecorder.recordMasterChange("NOTIF_CFG", "CHANNEL", "알림 채널 공통 설정", null, HistoryRecorder.MASTER_UPDATE, null,
                    StringUtils.truncate(String.join(",", changed), HISTORY_VALUE_MAX), req.changeReason());
        }
        return new NotifTplResponses.ConfigSaveResult(maxUpdated(mapper.selectConfigs()));
    }

    private void applyRequest(NotifTplRequests.ConfigSave req, Map<String, String> out) {
        for (String ch : NotifTplCatalog.CHANNELS) {
            String on = req.channelOn().get(ch);
            if (on == null) {
                continue;
            }
            if (NotifTplCatalog.PUSH.equals(ch) && YES.equals(on)) { // 푸시 토큰 저장소 미정이라 켤 수 없다
                throw invalid();
            }
            out.put(CHNL_PREFIX + ch + ".ON", on);
        }
        putText(out, K_MAIL_SENDER, req.mailSender(), EMAIL);
        putText(out, K_MAIL_SENDER_NM, req.mailSenderNm(), null);
        putText(out, K_SMS_SENDER, req.smsSender(), PHONE);
        putText(out, K_TALK_PROFILE, req.talkProfile(), TALK_PROFILE);
        out.put(K_QUIET_USE, req.quietUseYn());
        putText(out, K_QUIET_START, req.quietStartHm(), HM);
        putText(out, K_QUIET_END, req.quietEndHm(), HM);
        if (YES.equals(req.quietUseYn()) && Objects.equals(out.get(K_QUIET_START), out.get(K_QUIET_END))) { // 시작과 종료가 같으면 의미가 없다
            throw invalid();
        }
        putRange(out, K_AUTO_RETRY, req.autoRetryCnt(), 0, 5);
        putRange(out, K_RETRY_INTERVAL, req.retryIntervalMin(), 1, 60);
        putRange(out, K_MANUAL_MAX, req.manualResendMax(), 1, 10);
        putRange(out, K_TEST_MIN, req.testLimitMin(), 1, 100);
        putRange(out, K_TEST_DAY, req.testLimitDay(), 1, 100);
        putRange(out, K_WEB_KEEP, req.webKeepDays(), 7, 365);
    }

    private void putText(Map<String, String> out, String key, String value, Pattern pattern) {
        if (value == null || value.isBlank()) {
            return; // 보내지 않은 항목은 현재 값을 유지한다
        }
        String t = value.strip();
        if (pattern != null && !pattern.matcher(t).matches()) {
            throw invalid();
        }
        out.put(key, t);
    }

    private void putRange(Map<String, String> out, String key, Integer value, int min, int max) {
        if (value == null) {
            return;
        }
        if (value < min || value > max) {
            throw invalid();
        }
        out.put(key, String.valueOf(value));
    }

    private void upsert(String key, String val, String actor) {
        if (mapper.updateConfig(key, val, actor) == 0) {
            mapper.insertConfig(key, val, isNumberKey(key) ? TYPE_NUMBER : TYPE_STRING, key, actor);
        }
    }

    private static boolean isNumberKey(String key) {
        return K_AUTO_RETRY.equals(key) || K_RETRY_INTERVAL.equals(key) || K_MANUAL_MAX.equals(key) || K_TEST_MIN.equals(key)
                || K_TEST_DAY.equals(key) || K_WEB_KEEP.equals(key);
    }

    private static boolean hasRow(List<CamelHashMap> rows, String key) {
        return rows.stream().anyMatch(r -> key.equals(r.getString("configKey")));
    }

    private static Map<String, String> merge(List<CamelHashMap> rows) {
        Map<String, String> v = new LinkedHashMap<>(DEFAULTS);
        rows.forEach(r -> v.put(r.getString("configKey"), r.getString("configVal")));
        return v;
    }

    private static LocalDateTime maxUpdated(List<CamelHashMap> rows) {
        return rows.stream().map(r -> r.getLocalDateTime("updatedAt")).filter(Objects::nonNull).max(LocalDateTime::compareTo).orElse(null);
    }

    private static int num(Map<String, String> v, String key) {
        return Integer.parseInt(v.get(key));
    }

    private static BusinessException invalid() {
        return new BusinessException(NotificationErrorCode.CONFIG_INVALID);
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 채널 공통 설정을 tb_sys_config(NOTIF)로 읽고 쓴다. 검증은 서버에서 다시 한다(범위, 형식, 푸시 켜기 금지).
 * - 데이터 흐름: 관리자 확인 → 행 잠금 → version(최대 updated_at) 비교 → 바뀐 키만 UPSERT → 이력(키 이름만).
 * - 개선점: TODO:[개선안] 설정 캐시 갱신·다중 서버 전파는 캐시 도입 시 추가한다(현재 캐시 없음).
 *
 * [초보자 핵심 개념 2가지]
 * 1) UPSERT: 먼저 UPDATE 하고 영향 행이 0이면 INSERT 해서 키가 없을 때도 저장되게 한다.
 * 2) 기본값 병합: 저장된 값 위에 기본값을 깔아 두면 시드가 없어도 화면이 항상 값을 받는다.
 * ============================================================================
 */
