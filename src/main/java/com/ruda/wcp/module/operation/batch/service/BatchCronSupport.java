package com.ruda.wcp.module.operation.batch.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.scheduling.support.CronExpression;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.module.operation.batch.BatchErrorCode;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.batch.service.BatchCronSupport
 * 프로그램 목적: 배치 cron 식 검증·한글 해석·다음 실행 시각 계산(상태 없는 순수 계산)
 *  - 업무 설명: Spring 6칸(초 분 시 일 월 요일)만 저장한다. 초는 고정 숫자, 실행 간격은 최소 5분이다.
 *    과거 5칸 값(분 시 일 월 요일)은 읽을 때 앞에 초 0 을 붙여 같은 규칙으로 해석한다(저장값은 바꾸지 않는다).
 * 주요 기능 : 1) validate  2) describe(매일·평일·매주·매월·N분마다, 그 외는 원문)  3) nextTimes
 * 변경이력: 2026.12.15  WCPS    최초작성
 * ============================================================================
 */
public final class BatchCronSupport {

    public static final int MIN_INTERVAL_MIN = 5;
    private static final int FIELDS = 6;
    private static final int LEGACY_FIELDS = 5;
    private static final int CHECK_COUNT = 10;
    private static final Pattern SECOND = Pattern.compile("^[0-9]{1,2}$");
    private static final Pattern NUM = Pattern.compile("^[0-9]+$");
    private static final Pattern EVERY_MIN = Pattern.compile("^(?:0/|\\*/)([0-9]+)$");
    private static final Map<String, String> DOW = Map.ofEntries(Map.entry("0", "일"), Map.entry("7", "일"), Map.entry("SUN", "일"),
            Map.entry("1", "월"), Map.entry("MON", "월"), Map.entry("2", "화"), Map.entry("TUE", "화"), Map.entry("3", "수"),
            Map.entry("WED", "수"), Map.entry("4", "목"), Map.entry("THU", "목"), Map.entry("5", "금"), Map.entry("FRI", "금"),
            Map.entry("6", "토"), Map.entry("SAT", "토"));

    private BatchCronSupport() {
    }

    /** 6칸으로 맞춘다. 5칸이면 초 0 을 붙이고, 그 외 칸 수는 그대로 둔다(검증에서 걸러진다). */
    public static String normalize(String expr) {
        String t = expr == null ? "" : expr.trim().replaceAll("\\s+", " ");
        return t.split(" ").length == LEGACY_FIELDS ? "0 " + t : t;
    }

    /**
     * 저장 전 검증. 6칸 여부, 초 필드 고정 숫자, 문법, 최소 간격을 차례로 확인한다.
     * @throws BusinessException BAT_007(형식), BAT_008(간격)
     */
    public static void validate(String expr) {
        String t = expr == null ? "" : expr.trim().replaceAll("\\s+", " ");
        String[] f = t.split(" ");
        if (f.length != FIELDS || !SECOND.matcher(f[0]).matches() || !CronExpression.isValidExpression(t)) {
            throw new BusinessException(BatchErrorCode.INVALID_CRON);
        }
        if (minIntervalMin(t) < MIN_INTERVAL_MIN) {
            throw new BusinessException(BatchErrorCode.CRON_TOO_FREQUENT);
        }
    }

    /** 앞으로 count 번의 실행 시각(KST). 문법이 틀리면 빈 목록. */
    public static List<LocalDateTime> nextTimes(String expr, LocalDateTime from, int count) {
        String t = normalize(expr);
        if (!CronExpression.isValidExpression(t)) {
            return List.of();
        }
        CronExpression cron = CronExpression.parse(t);
        List<LocalDateTime> out = new ArrayList<>();
        LocalDateTime cur = from;
        for (int i = 0; i < count; i++) {
            cur = cron.next(cur);
            if (cur == null) {
                break;
            }
            out.add(cur);
        }
        return out;
    }

    /** 다음 10회 실행 사이의 최소 간격(분). 실행이 2회 미만이면 큰 값(제한 없음). */
    public static long minIntervalMin(String expr) {
        List<LocalDateTime> times = nextTimes(expr, DateTimeUtils.now(), CHECK_COUNT);
        long min = Long.MAX_VALUE;
        for (int i = 1; i < times.size(); i++) {
            min = Math.min(min, Duration.between(times.get(i - 1), times.get(i)).toMinutes());
        }
        return min;
    }

    /** 한글 해석. 알려진 모양이 아니면 정규화한 원문을 돌려준다. */
    public static String describe(String expr) {
        if (expr == null || expr.isBlank()) {
            return "수동 전용";
        }
        String t = normalize(expr);
        String[] f = t.split(" ");
        if (f.length != FIELDS || !"0".equals(f[0])) {
            return t;
        }
        String every = everyMinutes(f);
        if (every != null) {
            return every;
        }
        if (!NUM.matcher(f[1]).matches() || !NUM.matcher(f[2]).matches()) {
            return t;
        }
        String hhmm = "%02d:%02d".formatted(Integer.parseInt(f[2]), Integer.parseInt(f[1]));
        boolean anyDom = isAny(f[3]);
        boolean anyDow = isAny(f[5]);
        if (isAny(f[4]) && anyDom && anyDow) {
            return "매일 " + hhmm;
        }
        if (isAny(f[4]) && anyDom && ("1-5".equals(f[5]) || "MON-FRI".equals(f[5]))) {
            return "평일 " + hhmm;
        }
        if (isAny(f[4]) && anyDom && DOW.containsKey(f[5])) {
            return "매주 " + DOW.get(f[5]) + "요일 " + hhmm;
        }
        if (isAny(f[4]) && anyDow && NUM.matcher(f[3]).matches()) {
            return "매월 " + Integer.parseInt(f[3]) + "일 " + hhmm;
        }
        return t;
    }

    private static String everyMinutes(String[] f) {
        var m = EVERY_MIN.matcher(f[1]);
        if (m.matches() && "*".equals(f[2]) && isAny(f[3]) && isAny(f[4]) && isAny(f[5])) {
            return "매 " + Integer.parseInt(m.group(1)) + "분마다";
        }
        return null;
    }

    private static boolean isAny(String field) {
        return "*".equals(field) || "?".equals(field);
    }
}
