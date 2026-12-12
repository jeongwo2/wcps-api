package com.ruda.wcp.global.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MaskingUtilsTest {

    @Test
    @DisplayName("이름 마스킹")
    void maskName() {
        assertThat(MaskingUtils.maskName("홍길동")).isEqualTo("홍*동");
        assertThat(MaskingUtils.maskName("남궁길동")).isEqualTo("남**동");
        assertThat(MaskingUtils.maskName("홍길")).isEqualTo("홍*");
        assertThat(MaskingUtils.maskName("홍")).isEqualTo("*");
        assertThat(MaskingUtils.maskName(null)).isNull();
    }

    @Test
    @DisplayName("전화번호 마스킹 - 형식이 다르면 전체 마스킹")
    void maskPhone() {
        assertThat(MaskingUtils.maskPhone("010-1234-5678")).isEqualTo("010-****-5678");
        assertThat(MaskingUtils.maskPhone("01012345678")).isEqualTo("010-****-5678");
        assertThat(MaskingUtils.maskPhone("02-123-4567")).isEqualTo("02-***-4567");
        assertThat(MaskingUtils.maskPhone("abc")).isEqualTo("****");
    }

    @Test
    @DisplayName("이메일 마스킹 - 형식이 다르면 전체 마스킹")
    void maskEmail() {
        assertThat(MaskingUtils.maskEmail("hong@example.com")).isEqualTo("ho**@example.com");
        assertThat(MaskingUtils.maskEmail("a@example.com")).isEqualTo("a@example.com");
        assertThat(MaskingUtils.maskEmail("invalid")).isEqualTo("****");
    }
}
