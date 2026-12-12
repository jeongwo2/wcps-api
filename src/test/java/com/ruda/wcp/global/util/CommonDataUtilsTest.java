package com.ruda.wcp.global.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.core.type.TypeReference;
import com.ruda.wcp.global.util.ListUtils.Diff;

/** String·Number·Map·List·Json·Date 유틸 검증. */
class CommonDataUtilsTest {

    @Test
    @DisplayName("String: nvl, 표기 변환, 분리, 태그 제거, HTML 이스케이프, 로그 정리")
    void string() {
        assertThat(StringUtils.nvl(null, "-")).isEqualTo("-");
        assertThat(StringUtils.nvl(" ", "-")).isEqualTo("-");
        assertThat(StringUtils.nvl(10L, "-")).isEqualTo("10");
        assertThat(StringUtils.snakeToCamel("USER_LOGIN_ID")).isEqualTo("userLoginId");
        assertThat(StringUtils.camelToSnake("userLoginId")).isEqualTo("user_login_id");
        assertThat(StringUtils.splitToList(" A, B,,C ", ",")).containsExactly("A", "B", "C");
        assertThat(StringUtils.splitToList(null, ",")).isEmpty();
        assertThat(StringUtils.stripTags("<p>내용<script>x</script></p>")).isEqualTo("내용x");
        assertThat(StringUtils.escapeHtmlWithBr("a<b>\r\nc")).isEqualTo("a&lt;b&gt;<br>c");
        assertThat(StringUtils.sanitizeForLog("a\r\nb")).isEqualTo("a  b");
    }

    @Test
    @DisplayName("Number: 콤마 문자열·Object 변환, null 안전 계산, 0 나누기")
    void number() {
        assertThat(NumberUtils.toLong("1,234", 0L)).isEqualTo(1234L);
        assertThat(NumberUtils.toLong("1.5", -1L)).isEqualTo(-1L);
        assertThat(NumberUtils.toLong("abc", -1L)).isEqualTo(-1L);
        assertThat(NumberUtils.toInt(new BigDecimal("12"), 0)).isEqualTo(12);
        assertThat(NumberUtils.toInt("99999999999", 0)).isZero();
        assertThat(NumberUtils.toBigDecimal(" 1,234.5 ")).isEqualByComparingTo("1234.5");
        assertThat(NumberUtils.toBigDecimal("")).isNull();
        assertThat(NumberUtils.nvl(null)).isEqualByComparingTo("0");
        assertThat(NumberUtils.sum(Arrays.asList(BigDecimal.ONE, null, BigDecimal.TEN))).isEqualByComparingTo("11");
        assertThat(NumberUtils.round(new BigDecimal("1.235"), 2)).isEqualByComparingTo("1.24");
        assertThat(NumberUtils.divide(BigDecimal.TEN, BigDecimal.ZERO, 2)).isEqualByComparingTo("0");
        assertThat(NumberUtils.divide(BigDecimal.TEN, new BigDecimal("3"), 2)).isEqualByComparingTo("3.33");
        assertThat(NumberUtils.percent(1, 3, 2)).isEqualByComparingTo("33.33");
        assertThat(NumberUtils.percent(1, 0, 1)).isEqualByComparingTo("0");
    }

    @Test
    @DisplayName("Map: 타입별 조회, Y/N, camelCase 키, null 값 제거")
    void map() {
        Map<String, Object> row = new HashMap<>();
        row.put("USER_NM", "홍길동");
        row.put("LOGIN_CNT", "1,200");
        row.put("AMT", 1500);
        row.put("USE_YN", "y");
        row.put("EMPTY", null);

        assertThat(MapUtils.getString(row, "USER_NM")).isEqualTo("홍길동");
        assertThat(MapUtils.getString(row, "EMPTY", "-")).isEqualTo("-");
        assertThat(MapUtils.getLong(row, "LOGIN_CNT", 0L)).isEqualTo(1200L);
        assertThat(MapUtils.getInt(row, "NONE", 7)).isEqualTo(7);
        assertThat(MapUtils.getBigDecimal(row, "AMT")).isEqualByComparingTo("1500");
        assertThat(MapUtils.getYn(row, "USE_YN")).isTrue();
        assertThat(MapUtils.getYn(null, "USE_YN")).isFalse();
        assertThat(MapUtils.toCamelCaseKeys(row)).containsKeys("userNm", "loginCnt", "useYn");
        assertThat(MapUtils.removeNullValues(row)).doesNotContainKey("EMPTY").hasSize(4);
        assertThat(MapUtils.toStringValues(row))
                .containsEntry("LOGIN_CNT", "1,200")
                .containsEntry("AMT", "1500")
                .containsEntry("EMPTY", "");
        assertThat(MapUtils.toStringValues(null)).isEmpty();
    }

    @Test
    @DisplayName("List: 분할, 중복 제거, Map·그룹, 변경분 비교")
    void list() {
        assertThat(ListUtils.partition(List.of(1, 2, 3, 4, 5), 2))
                .containsExactly(List.of(1, 2), List.of(3, 4), List.of(5));
        assertThat(ListUtils.partition(null, 2)).isEmpty();
        assertThatThrownBy(() -> ListUtils.partition(List.of(1), 0)).isInstanceOf(IllegalArgumentException.class);
        String first = ListUtils.firstOrNull(List.<String>of());
        assertThat(first).isNull();
        assertThat(ListUtils.distinctBy(List.of("a", "B", "A"), String::toLowerCase)).containsExactly("a", "B");
        assertThat(ListUtils.toMap(List.of("aa", "b", "cc"), String::length)).containsEntry(2, "aa").hasSize(2);
        assertThat(ListUtils.groupBy(List.of("aa", "b", "cc"), String::length))
                .containsEntry(2, List.of("aa", "cc")).containsEntry(1, List.of("b"));

        Diff<Integer> diff = ListUtils.diff(List.of(1, 2, 3), List.of(2, 3, 4), n -> n);
        assertThat(diff.added()).containsExactly(4);
        assertThat(diff.removed()).containsExactly(1);
        assertThat(diff.retained()).containsExactly(2, 3);
    }

    @Test
    @DisplayName("List: 평면 목록 → 트리 (정렬 순서 유지, 상위 없음·자기참조는 최상위)")
    void tree() {
        class Node {
            final Long id;
            final Long parentId;
            List<Node> children = new ArrayList<>();

            Node(Long id, Long parentId) {
                this.id = id;
                this.parentId = parentId;
            }
        }
        List<Node> nodes = List.of(new Node(1L, null), new Node(2L, 1L), new Node(3L, 1L),
                new Node(4L, 2L), new Node(5L, 99L), new Node(6L, 6L));

        List<Node> roots = ListUtils.buildTree(nodes, n -> n.id, n -> n.parentId, (n, c) -> n.children = c);

        assertThat(roots).extracting(n -> n.id).containsExactly(1L, 5L, 6L);
        assertThat(roots.get(0).children).extracting(n -> n.id).containsExactly(2L, 3L);
        assertThat(roots.get(0).children.get(0).children).extracting(n -> n.id).containsExactly(4L);
        assertThat(roots.get(2).children).isEmpty();
    }

    record Sample(String name, LocalDate date, Long amount) {
    }

    @Test
    @DisplayName("Json: 직렬화·역직렬화(Java Time), Map·List 변환, 형식 오류 시 원문 미노출")
    void json() {
        Sample sample = new Sample("홍길동", LocalDate.of(2026, 11, 11), 1000L);
        String json = JsonUtils.toJson(sample);

        assertThat(json).isEqualTo("{\"name\":\"홍길동\",\"date\":\"2026-11-11\",\"amount\":1000}");
        assertThat(JsonUtils.fromJson(json, Sample.class)).isEqualTo(sample);
        assertThat(JsonUtils.fromJson("{\"name\":\"a\",\"unknown\":1}", Sample.class).name()).isEqualTo("a");
        assertThat(JsonUtils.fromJson("[" + json + "]", new TypeReference<List<Sample>>() { })).containsExactly(sample);
        assertThat(JsonUtils.toList("[" + json + "]", Sample.class)).containsExactly(sample);
        assertThat(JsonUtils.toMap(json)).containsEntry("name", "홍길동");
        assertThat(JsonUtils.toMap(null)).isEmpty();
        assertThat(JsonUtils.convert(Map.of("name", "a", "amount", 5), Sample.class).amount()).isEqualTo(5L);
        assertThat(JsonUtils.toPrettyJson(Map.of("a", 1))).contains("\n");
        assertThat(JsonUtils.isValidJson("{\"a\":1}")).isTrue();
        assertThat(JsonUtils.isValidJson("{")).isFalse();
        assertThat(JsonUtils.toJson(null)).isNull();

        assertThatThrownBy(() -> JsonUtils.fromJson("{\"name\":\"900101-1234567\"", Sample.class))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageNotContaining("900101")
                .hasNoCause();
    }

    @Test
    @DisplayName("Date: 일·월 더하기(말일 보정), 범위, 연월, 하루 범위, java.util.Date 변환")
    void date() {
        assertThat(DateTimeUtils.plusDays("20261130", 1)).isEqualTo("20261201");
        assertThat(DateTimeUtils.plusMonths("2024-01-31", 1)).isEqualTo("20240229");
        assertThatThrownBy(() -> DateTimeUtils.plusDays("bad", 1)).isInstanceOf(IllegalArgumentException.class);
        assertThat(DateTimeUtils.monthsBetween(LocalDate.of(2026, 1, 15), LocalDate.of(2026, 3, 14))).isEqualTo(1);

        LocalDate day = LocalDate.of(2026, 11, 11);
        assertThat(DateTimeUtils.isBetween(day, day, day)).isTrue();
        assertThat(DateTimeUtils.isBetween(day, day.plusDays(1), day.plusDays(2))).isFalse();
        assertThat(DateTimeUtils.isBetween(null, day, day)).isFalse();
        assertThat(DateTimeUtils.parseYearMonth("202611")).contains(YearMonth.of(2026, 11));
        assertThat(DateTimeUtils.parseYearMonth("202613")).isEmpty();
        assertThat(DateTimeUtils.startOfDay(day)).isEqualTo(LocalDateTime.of(2026, 11, 11, 0, 0));
        assertThat(DateTimeUtils.startOfNextDay(day)).isEqualTo(LocalDateTime.of(2026, 11, 12, 0, 0));

        LocalDateTime dateTime = LocalDateTime.of(2026, 11, 11, 9, 30, 15);
        Date legacy = DateTimeUtils.toDate(dateTime);
        assertThat(legacy.toInstant().toString()).isEqualTo("2026-11-11T00:30:15Z");
        assertThat(DateTimeUtils.toLocalDateTime(legacy)).isEqualTo(dateTime);
        assertThat(DateTimeUtils.toLocalDate(DateTimeUtils.toDate(day))).isEqualTo(day);
        assertThat(DateTimeUtils.toDate((LocalDate) null)).isNull();
    }

    @Test
    @DisplayName("Map: 순서 유지 (LinkedHashMap)")
    void mapOrder() {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("B_COL", 1);
        row.put("A_COL", 2);
        assertThat(MapUtils.toCamelCaseKeys(row).keySet()).containsExactly("bCol", "aCol");
    }
}
