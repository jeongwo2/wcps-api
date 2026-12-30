package com.ruda.wcp.global.openapi;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** 위치·지도 Open API 의 제공처·사용 여부·제한 시간·캐시 설정(wcps.location.*, 값은 .env.dev). */
@ConfigurationProperties(prefix = "wcps.location")
public record LocationProperties(Api map, Api coord, Cache cache) {

    /** provider: 제공처 이름, enabled: false 면 호출하지 않는다. */
    public record Api(String provider, boolean enabled, Duration timeout) {
    }

    /** [주의] 메모리에만 잠깐 보관한다. DB·파일에 저장하지 않는다. */
    public record Cache(boolean enabled, Duration ttl) {
    }
}
