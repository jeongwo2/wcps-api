package com.ruda.wcp.global.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;

class WebRequestUtilsTest {

    @Test
    @DisplayName("모바일 User-Agent를 판별한다")
    void mobileUserAgent() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.USER_AGENT,
                "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36");

        assertThat(WebRequestUtils.isMobile(request)).isTrue();
    }

    @Test
    @DisplayName("PC 또는 User-Agent가 없는 요청은 모바일이 아니다")
    void desktopOrMissingUserAgent() {
        MockHttpServletRequest desktop = new MockHttpServletRequest();
        desktop.addHeader(HttpHeaders.USER_AGENT,
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36");

        assertThat(WebRequestUtils.isMobile(desktop)).isFalse();
        assertThat(WebRequestUtils.isMobile(new MockHttpServletRequest())).isFalse();
        assertThat(WebRequestUtils.isMobile(null)).isFalse();
    }
}
