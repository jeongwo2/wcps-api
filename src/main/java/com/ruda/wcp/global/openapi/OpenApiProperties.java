package com.ruda.wcp.global.openapi;

import java.time.Duration;
import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * wcps.openapi.* 설정 (application.yml). 인증키는 환경변수로만 받는다.
 * [주의] record 의 toString 에는 key 가 들어가므로 Source 객체를 로그에 남기지 않는다.
 */
@ConfigurationProperties(prefix = "wcps.openapi")
public record OpenApiProperties(Duration timeout, Site site, Map<String, Source> sources) {

    /** 기준 사업장(본사) 1곳: 이름, 기상청 격자(nx, ny), 대기 측정소, 실거래 법정동 앞 5자리 */
    public record Site(String name, int nx, int ny, String station, String lawdCd) {
    }

    /** 원천 하나의 호출 설정. keyId 는 네이버처럼 ID 가 따로 있는 원천만 쓴다. */
    public record Source(boolean enabled, String url, String key, String keyId) {
    }

    public Source source(String name) {
        Source source = sources.get(name);
        if (source == null) {
            throw new IllegalStateException("원천 설정 없음: " + name);
        }
        return source;
    }

    /** 사용 설정이고 인증키가 있을 때만 호출한다. */
    public boolean usable(String name) {
        Source source = sources.get(name);
        return source != null && source.enabled() && source.key() != null && !source.key().isBlank();
    }
}
