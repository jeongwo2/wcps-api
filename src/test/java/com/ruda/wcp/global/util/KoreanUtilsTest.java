package com.ruda.wcp.global.util;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.nio.charset.Charset;
import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.ruda.wcp.global.util.KoreanStringUtils.Josa;

/** 국내 형식·검증·금액·날짜·한글 문자열 유틸 검증. */
class KoreanUtilsTest {

    @Test
    @DisplayName("날짜: STRICT 파싱, 형식 변환, 기간 검증, 만 나이")
    void dateTime() {
        assertThat(DateTimeUtils.parseDate("20240229")).contains(LocalDate.of(2024, 2, 29));
        assertThat(DateTimeUtils.parseDate("2024-02-29")).contains(LocalDate.of(2024, 2, 29));
        assertThat(DateTimeUtils.isValidDate("20230229")).isFalse();
        assertThat(DateTimeUtils.isValidDate("2024133")).isFalse();
        assertThat(DateTimeUtils.parseDateTime("20261111093000")).isPresent();
        assertThat(DateTimeUtils.formatDashed("20261111")).isEqualTo("2026-11-11");
        assertThat(DateTimeUtils.formatDashed("bad")).isEqualTo("bad");
        assertThat(DateTimeUtils.todayString()).hasSize(8);

        LocalDate from = LocalDate.of(2026, 1, 1);
        assertThat(DateTimeUtils.isValidPeriod(from, LocalDate.of(2026, 12, 31), 365)).isTrue();
        assertThat(DateTimeUtils.isValidPeriod(from, LocalDate.of(2027, 1, 1), 365)).isFalse();
        assertThat(DateTimeUtils.isValidPeriod(LocalDate.of(2026, 2, 1), from, 0)).isFalse();

        assertThat(DateTimeUtils.lastDayOfMonth(LocalDate.of(2024, 2, 10))).isEqualTo(LocalDate.of(2024, 2, 29));
        assertThat(DateTimeUtils.isWeekend(LocalDate.of(2026, 11, 14))).isTrue();
        assertThat(DateTimeUtils.dayOfWeekKorean(LocalDate.of(2026, 11, 11))).isEqualTo("수");
        assertThat(DateTimeUtils.age(LocalDate.of(1990, 11, 12), LocalDate.of(2026, 11, 11))).isEqualTo(35);
        assertThat(DateTimeUtils.age(LocalDate.of(1990, 11, 11), LocalDate.of(2026, 11, 11))).isEqualTo(36);
    }

    @Test
    @DisplayName("검증: 사업자·법인·주민번호, 전화, 이메일, 우편번호")
    void validation() {
        assertThat(KoreanValidationUtils.isValidBizNo("220-81-62517")).isTrue();
        assertThat(KoreanValidationUtils.isValidBizNo("2208162518")).isFalse();
        assertThat(KoreanValidationUtils.isValidBizNo(null)).isFalse();

        assertThat(KoreanValidationUtils.isValidCorpNo("110111-0000002")).isTrue();
        assertThat(KoreanValidationUtils.isValidCorpNo("1101110000004")).isFalse();

        assertThat(KoreanValidationUtils.isValidResidentNo("900101-1234567")).isTrue();
        assertThat(KoreanValidationUtils.isValidResidentNo("0502293123456")).isFalse();
        assertThat(KoreanValidationUtils.isValidResidentNo("900101-12345")).isFalse();

        assertThat(KoreanValidationUtils.isValidMobile("010-1234-5678")).isTrue();
        assertThat(KoreanValidationUtils.isValidMobile("02-123-4567")).isFalse();
        assertThat(KoreanValidationUtils.isValidTel("02-123-4567")).isTrue();
        assertThat(KoreanValidationUtils.isValidTel("031-1234-5678")).isTrue();
        assertThat(KoreanValidationUtils.isValidTel("1588-1234")).isTrue();
        assertThat(KoreanValidationUtils.isValidTel("123-456")).isFalse();

        assertThat(KoreanValidationUtils.isValidEmail("hong.gd@example.co.kr")).isTrue();
        assertThat(KoreanValidationUtils.isValidEmail("hong@localhost")).isFalse();
        assertThat(KoreanValidationUtils.isValidEmail("a".repeat(250) + "@ex.com")).isFalse();
        assertThat(KoreanValidationUtils.isValidZipCode("06236")).isTrue();
        assertThat(KoreanValidationUtils.isValidZipCode("135-080")).isFalse();
    }

    @Test
    @DisplayName("형식: 전화·사업자·법인번호 하이픈, 금액 콤마")
    void format() {
        assertThat(FormatUtils.formatPhone("021234567")).isEqualTo("02-123-4567");
        assertThat(FormatUtils.formatPhone("0212345678")).isEqualTo("02-1234-5678");
        assertThat(FormatUtils.formatPhone("01012345678")).isEqualTo("010-1234-5678");
        assertThat(FormatUtils.formatPhone("0311234567")).isEqualTo("031-123-4567");
        assertThat(FormatUtils.formatPhone("15881234")).isEqualTo("1588-1234");
        assertThat(FormatUtils.formatPhone("050412345678")).isEqualTo("0504-1234-5678");
        assertThat(FormatUtils.formatPhone("12")).isEqualTo("12");
        assertThat(FormatUtils.formatBizNo("2208162517")).isEqualTo("220-81-62517");
        assertThat(FormatUtils.formatBizNo(null)).isNull();
        assertThat(FormatUtils.formatCorpNo("1101110000003")).isEqualTo("110111-0000003");
        assertThat(FormatUtils.formatAmount(1234567L)).isEqualTo("1,234,567");
        assertThat(FormatUtils.formatAmount(new BigDecimal("1234.50"))).isEqualTo("1,234.5");
    }

    @Test
    @DisplayName("금액: 한글 표기, 절사")
    void amount() {
        assertThat(AmountUtils.toKorean(0)).isEqualTo("영");
        assertThat(AmountUtils.toKorean(10_000)).isEqualTo("일만");
        assertThat(AmountUtils.toKorean(1_230_000)).isEqualTo("일백이십삼만");
        assertThat(AmountUtils.toKorean(100_005_000)).isEqualTo("일억오천");
        assertThat(AmountUtils.toKoreanText(1_000_000)).isEqualTo("일금 일백만원정");
        assertThatThrownBy(() -> AmountUtils.toKorean(-1)).isInstanceOf(IllegalArgumentException.class);
        assertThat(AmountUtils.truncate(12_345, 10)).isEqualTo(12_340);
        assertThat(AmountUtils.truncate(12_345, 1000)).isEqualTo(12_000);
    }

    @Test
    @DisplayName("한글: 초성, 조사, 바이트 자르기, 전각→반각")
    void koreanString() {
        assertThat(KoreanStringUtils.getChosung("홍길동A1")).isEqualTo("ㅎㄱㄷA1");
        assertThat(KoreanStringUtils.withJosa("사과", Josa.EUL_REUL)).isEqualTo("사과를");
        assertThat(KoreanStringUtils.withJosa("수박", Josa.EUL_REUL)).isEqualTo("수박을");
        assertThat(KoreanStringUtils.withJosa("서울", Josa.EURO_RO)).isEqualTo("서울로");
        assertThat(KoreanStringUtils.withJosa("부산", Josa.EURO_RO)).isEqualTo("부산으로");
        assertThat(KoreanStringUtils.withJosa("ABC", Josa.I_GA)).isEqualTo("ABC이(가)");

        Charset ms949 = Charset.forName("MS949");
        assertThat(KoreanStringUtils.byteLength("가a", UTF_8)).isEqualTo(4);
        assertThat(KoreanStringUtils.byteLength("가a", ms949)).isEqualTo(3);
        assertThat(KoreanStringUtils.truncateByBytes("가나다", 7, UTF_8)).isEqualTo("가나");
        assertThat(KoreanStringUtils.truncateByBytes("a😀b", 3, UTF_8)).isEqualTo("a");
        assertThat(KoreanStringUtils.toHalfWidth("ＡＢＣ　１２３한글")).isEqualTo("ABC 123한글");
    }
}
