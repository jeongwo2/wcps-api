package com.ruda.wcp.module.content.notification.service;

import java.net.URLEncoder;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.util.JsonUtils;
import com.ruda.wcp.module.content.notification.NotificationErrorCode;
import com.ruda.wcp.module.content.notification.dto.NotifTplRequests.ChannelItem;
import com.ruda.wcp.module.content.notification.dto.NotifTplResponses.PreviewResult;
import com.ruda.wcp.module.content.notification.dto.NotifTplResponses.Rendered;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notification.service.NotifRenderService
 * 프로그램 목적: 알림 템플릿의 채널별 문구 검증·정리·변수 치환(렌더링) 단일 구현
 *  - 업무 설명: 저장 검증, 미리보기, 테스트 발송이 같은 렌더러를 써서 화면에서 본 문구와 받은 문구가 같게 한다. DB·HTTP 의존이 없다.
 * 주요 기능 : 1) normalize(채널 4개 정리)  2) validate(길이·형식·변수·필수 변수)  3) render(치환·채널별 정리)
 * 변경이력: 2026.12.15  WCPS    최초작성 (설계서 SDS-CSM_MSG_TPL v0.1)
 *           2026.12.29  WCPS    검증을 항목별 메서드로 분리 — 동작 변경 없음
 * ============================================================================
 */
@Component
public class NotifRenderService {

    private static final String YES = "Y";
    private static final String NO = "N";
    private static final int WEB_TITLE_MAX = 250;
    private static final int WEB_BODY_MAX = 500;
    private static final int MAIL_TITLE_MAX = 200;
    private static final int MAIL_BODY_MAX = 4000;
    private static final int SMS_BYTES_MAX = 2000;
    private static final int SMS_ONLY_BYTES = 90;
    private static final int LINK_MAX = 200;
    private static final int JSON_MAX = 32 * 1024;
    private static final String TEST_PREFIX = "[테스트] ";
    private static final Pattern TOKEN = Pattern.compile("#\\{([^}]*)}");
    private static final Pattern VAR_KEY = Pattern.compile("^[a-z][a-z0-9_]{0,49}$");
    private static final Pattern HTML_TAG = Pattern.compile("<[^>]*>");
    private static final Pattern TALK_CODE = Pattern.compile("^[A-Za-z0-9_]{1,40}$");
    private static final Pattern CONTROL = Pattern.compile("[\\p{Cntrl}&&[^\\n]]");
    private static final Charset MS949 = Charset.forName("x-windows-949"); // 문자 중계사 바이트 기준(EUC-KR 확장)

    /**
     * 메소드명 : normalize
     * 하는 일  : 입력 채널 맵을 WEB·MAIL·SMS·PUSH 4개 키로 정리한다(없는 채널은 사용 N, 문자열은 trim, 빈 문자열은 null).
     * @param body 화면에서 받은 channel_body
     * @return 키 순서가 고정된 채널 맵(저장 JSON 과 같은 순서)
     * <pre>
     *  [사용처] NotifTplAdminService.saveTemplate / preview / testSend
     * </pre>
     */
    public Map<String, ChannelItem> normalize(Map<String, ChannelItem> body) {
        Map<String, ChannelItem> out = new LinkedHashMap<>();
        for (String ch : NotifTplCatalog.CHANNELS) {
            ChannelItem in = body == null ? null : body.get(ch);
            if (in == null) {
                out.put(ch, new ChannelItem(NO, null, null, null, null, null, null, null));
                continue;
            }
            boolean sms = NotifTplCatalog.SMS.equals(ch);
            boolean mail = NotifTplCatalog.MAIL.equals(ch);
            out.put(ch, new ChannelItem(YES.equals(in.useYn()) ? YES : NO, trim(in.title()), trim(in.body()),
                    NotifTplCatalog.WEB.equals(ch) ? trim(in.linkUrl()) : null,
                    mail ? (in.bodyFmt() == null ? "TEXT" : in.bodyFmt()) : null,
                    sms ? (in.sendMode() == null ? "SMS_ONLY" : in.sendMode()) : null,
                    sms ? trim(in.talkTplCode()) : null, sms ? in.talkStatCode() : null));
        }
        return out;
    }

    /**
     * 메소드명 : validate
     * 하는 일  : 정리된 채널 맵을 검증한다. 사용 채널 1개 이상, 채널별 길이·형식, HTML 태그 금지, 허용 변수, 필수 변수.
     * @param type 알림유형
     * @param body normalize 를 거친 채널 맵
     * @throws BusinessException NTF_003, NTF_006~NTF_010
     * <pre>
     *  [사용처] NotifTplAdminService.saveTemplate, testSend
     *  [3 단계] 핵심 로직: 1) 사용 채널 수 2) 채널별 항목 3) 변수 4) 전체 크기
     * </pre>
     */
    public void validate(String type, Map<String, ChannelItem> body) {
        requireUsableChannel(body);
        for (Map.Entry<String, ChannelItem> e : body.entrySet()) {
            validateChannel(type, e.getKey(), e.getValue());
        }
        String json = JsonUtils.toJson(body);
        if (json == null || json.length() > JSON_MAX) {
            throw new BusinessException(NotificationErrorCode.CHANNEL_INVALID);
        }
    }

    /** 채널을 하나 이상 사용해야 한다. PUSH 는 토큰 저장소가 없어 켤 수 없다. */
    private static void requireUsableChannel(Map<String, ChannelItem> body) {
        boolean none = body.values().stream().noneMatch(i -> YES.equals(i.useYn()));
        if (none || YES.equals(body.get(NotifTplCatalog.PUSH).useYn())) {
            throw new BusinessException(NotificationErrorCode.CHANNEL_INVALID);
        }
    }

    /** 채널 1개 검증: 필수 문구 → 길이 → 채널 전용 항목 → 문구 속 태그·변수 → 필수 변수. */
    private void validateChannel(String type, String ch, ChannelItem item) {
        boolean on = YES.equals(item.useYn());
        boolean web = NotifTplCatalog.WEB.equals(ch);
        String title = item.title();
        String text = item.body();
        if (on) {
            requireText(ch, title, text);
        }
        checkLength(title, web ? WEB_TITLE_MAX : MAIL_TITLE_MAX);
        checkLength(text, web ? WEB_BODY_MAX : MAIL_BODY_MAX);
        checkChannelOnlyFields(ch, item, on);
        for (String s : new String[] {title, text, item.linkUrl()}) {
            checkTextAndVariables(type, s);
        }
        if (on) {
            requireVariables(type, title, text);
        }
    }

    /** 사용하는 채널은 본문이 필수이고, 문자(SMS)를 뺀 채널은 제목도 필수다. */
    private static void requireText(String ch, String title, String text) {
        boolean titleMissing = !NotifTplCatalog.SMS.equals(ch) && isBlank(title);
        if (isBlank(text) || titleMissing) {
            throw new BusinessException(NotificationErrorCode.CHANNEL_INVALID);
        }
    }

    /** 채널마다 다른 항목: 메일 형식, 웹 이동 URL, 문자 발송 방식. */
    private void checkChannelOnlyFields(String ch, ChannelItem item, boolean on) {
        // [주의] 메일 HTML 은 정화기(OWASP) 도입 전까지 막는다
        boolean htmlMail = NotifTplCatalog.MAIL.equals(ch) && item.bodyFmt() != null && !"TEXT".equals(item.bodyFmt());
        if (htmlMail) {
            throw new BusinessException(NotificationErrorCode.CHANNEL_INVALID);
        }
        if (NotifTplCatalog.WEB.equals(ch) && item.linkUrl() != null) {
            checkLink(item.linkUrl());
        }
        if (NotifTplCatalog.SMS.equals(ch)) {
            checkSms(item, on);
        }
    }

    /** 알림유형의 필수 변수(#{...})가 제목이나 본문에 들어 있어야 한다. */
    private static void requireVariables(String type, String title, String text) {
        String all = (title == null ? "" : title) + " " + (text == null ? "" : text);
        for (NotifTplCatalog.Var v : NotifTplCatalog.variablesOf(type)) {
            if (v.requiredFor(type) && !all.contains("#{" + v.key() + "}")) {
                throw new BusinessException(NotificationErrorCode.VAR_REQUIRED);
            }
        }
    }

    private void checkSms(ChannelItem item, boolean on) {
        if ("TALK_FIRST".equals(item.sendMode()) && on && (item.talkTplCode() == null || !TALK_CODE.matcher(item.talkTplCode()).matches())) {
            throw new BusinessException(NotificationErrorCode.CHANNEL_INVALID);
        }
        if (item.body() != null) {
            checkSmsBytes(item.body());
        }
    }

    private void checkSmsBytes(String text) {
        if (!MS949.newEncoder().canEncode(text) || smsBytes(text) > SMS_BYTES_MAX) { // 이모지 등은 MS949 로 표현되지 않는다
            throw new BusinessException(NotificationErrorCode.SMS_TOO_LONG);
        }
    }

    private void checkLength(String s, int max) {
        if (s != null && s.length() > max) {
            throw new BusinessException(NotificationErrorCode.CHANNEL_INVALID);
        }
    }

    private void checkLink(String link) {
        if (!isInternalPath(link) || link.length() > LINK_MAX) {
            throw new BusinessException(NotificationErrorCode.URL_INVALID);
        }
    }

    /** /pages/ 로 시작하는 내부 경로만 허용 (프로토콜·//·역슬래시·상위 경로·공백/제어문자 거부) */
    static boolean isInternalPath(String link) {
        return link.startsWith("/pages/") && !link.contains("//") && !link.contains("\\") && !link.contains("..")
                && link.chars().noneMatch(c -> c <= ' ' || c == 0x7f) && !link.contains(":");
    }

    private void checkTextAndVariables(String type, String s) {
        if (s == null) {
            return;
        }
        if (HTML_TAG.matcher(s).find()) {
            throw new BusinessException(NotificationErrorCode.TEMPLATE_INVALID_CONTENT);
        }
        Set<String> allowed = NotifTplCatalog.variablesOf(type).stream().map(NotifTplCatalog.Var::key).collect(Collectors.toSet());
        Matcher m = TOKEN.matcher(s);
        while (m.find()) {
            String key = m.group(1);
            if (!VAR_KEY.matcher(key).matches() || !allowed.contains(key)) {
                throw new BusinessException(NotificationErrorCode.VAR_INVALID);
            }
        }
        if (TOKEN.matcher(s).replaceAll("").contains("#{")) { // 닫히지 않은 #{
            throw new BusinessException(NotificationErrorCode.VAR_INVALID);
        }
    }

    /**
     * 메소드명 : render
     * 하는 일  : 사용 채널의 제목·본문·이동URL 에 예시 값을 치환한다. 이동URL 은 값을 URL 인코딩한 뒤 내부 경로인지 다시 검사한다.
     * @param type 알림유형
     * @param body 정리·검증된 채널 맵
     * @param sample 화면에서 준 예시 값(없으면 변수 사전 예시)
     * @param testPrefix true 면 제목/문자 본문 앞에 [테스트] 를 붙인다
     * @return 채널별 치환 결과와 경고
     * @throws BusinessException NTF_006(허용 밖 예시 키), NTF_008
     * <pre>
     *  [사용처] NotifTplAdminService.preview, testSend
     * </pre>
     */
    public PreviewResult render(String type, Map<String, ChannelItem> body, Map<String, String> sample, boolean testPrefix) {
        Map<String, String> values = new HashMap<>();
        NotifTplCatalog.variablesOf(type).forEach(v -> values.put(v.key(), v.sample()));
        if (sample != null) {
            for (Map.Entry<String, String> e : sample.entrySet()) {
                if (!values.containsKey(e.getKey())) {
                    throw new BusinessException(NotificationErrorCode.VAR_INVALID);
                }
                values.put(e.getKey(), e.getValue() == null ? "" : e.getValue());
            }
        }
        Map<String, Rendered> out = new LinkedHashMap<>();
        List<String> warnings = new ArrayList<>();
        for (Map.Entry<String, ChannelItem> e : body.entrySet()) {
            ChannelItem item = e.getValue();
            if (!YES.equals(item.useYn())) {
                continue;
            }
            String ch = e.getKey();
            String title = item.title() == null ? null : oneLine(fill(item.title(), values, false));
            String text = fill(item.body(), values, false);
            if (testPrefix) {
                title = title == null ? null : TEST_PREFIX + title;
                text = NotifTplCatalog.SMS.equals(ch) ? TEST_PREFIX + text : text;
            }
            if (NotifTplCatalog.WEB.equals(ch) && item.linkUrl() != null) {
                String link = fill(item.linkUrl(), values, true);
                checkLink(link);
            }
            out.put(ch, toRendered(ch, item, title, text, warnings));
        }
        return new PreviewResult(out, warnings);
    }

    private Rendered toRendered(String ch, ChannelItem item, String title, String text, List<String> warnings) {
        if (!NotifTplCatalog.SMS.equals(ch)) {
            return new Rendered(title, text, text.length(), ch);
        }
        int bytes = smsBytes(text);
        if ("TALK_FIRST".equals(item.sendMode()) && !"APPROVED".equals(item.talkStatCode())) {
            warnings.add("알림톡 승인 전이라 문자로 대체 발송됩니다.");
        }
        return new Rendered(null, text, bytes, bytes > SMS_ONLY_BYTES ? "LMS" : "SMS");
    }

    private String fill(String template, Map<String, String> values, boolean urlEncode) {
        Matcher m = TOKEN.matcher(template == null ? "" : template);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String v = CONTROL.matcher(values.getOrDefault(m.group(1), "")).replaceAll(" ");
            m.appendReplacement(sb, Matcher.quoteReplacement(urlEncode ? URLEncoder.encode(v, StandardCharsets.UTF_8) : v));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private static String oneLine(String s) {
        return s.replace('\n', ' ').trim();
    }

    /** 문자 바이트(한글 등 비ASCII 2byte, MS949 기준) */
    public static int smsBytes(String text) {
        return text.getBytes(MS949).length;
    }

    private static String trim(String s) {
        return s == null || s.isBlank() ? null : s.strip();
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 채널 문구 정리·검증·치환. 저장·미리보기·테스트 발송이 같은 규칙을 쓴다. 메일 HTML·PUSH 는 막아 두었다(정화기·토큰 저장소 미정).
 * - 데이터 흐름: 화면 channel_body → normalize → validate(저장 시) → render(예시 값) → 채널별 Rendered.
 * - 개선점: TODO:[개선안] 변수 사전을 공통코드로 옮기고, 메일 HTML 은 OWASP Java HTML Sanitizer 도입 승인 후 허용한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 허용 목록(화이트리스트): 허용한 변수 키만 통과시켜 임의 값이 문구에 들어가는 것을 막는다.
 * 2) 출력 맥락별 처리: 같은 값도 이동URL 에는 URL 인코딩, 제목에는 줄바꿈 제거처럼 쓰이는 곳마다 다르게 처리한다.
 * ============================================================================
 */
