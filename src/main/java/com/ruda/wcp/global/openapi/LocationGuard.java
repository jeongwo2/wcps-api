package com.ruda.wcp.global.openapi;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Supplier;

import org.springframework.stereotype.Component;

import com.ruda.wcp.global.openapi.OpenApiException;
import com.ruda.wcp.global.openapi.LocationProperties;

/**
 * 지도·좌표 조회의 공통 규칙: 호출 가능 여부 → 캐시 → 호출. 설정·키가 없으면 UNAVAILABLE, 호출 실패는 ERROR.
 * [주의] 좌표·주소는 개인정보가 될 수 있어 로그·DB 에 남기지 않는다. 캐시는 메모리에만 TTL 동안 보관한다.
 */
@Component // Bean 등록
public class LocationGuard {

    private static final int MAX_CACHE = 200;

    private final LocationProperties settings;
    private final Map<String, Cached> cache = new ConcurrentHashMap<>();

    public LocationGuard(LocationProperties settings) {
        this.settings = settings;
    }

    private record Cached(Object value, long until) {
    }

    /**
     * 메소드명 : run
     * 하는 일  : ready 가 아니면 부르지 않고, 성공(OK)한 결과만 캐시한다.
     * @param key    캐시 이름. 앞부분("region:" 등)마다 값 타입이 하나로 정해진다.
     * @param status 결과에서 상태 글자를 꺼내는 함수
     * @param empty  상태 글자만 담은 빈 결과를 만드는 함수
     */
    public <T> T run(boolean ready, Class<T> type, String key, Supplier<T> call, Function<T, String> status,
            Function<String, T> empty) {
        if (!ready) {
            return empty.apply("UNAVAILABLE");
        }
        boolean cacheOn = settings.cache().enabled();
        Cached hit = cacheOn ? cache.get(key) : null;
        if (hit != null && System.nanoTime() - hit.until() < 0) {
            return type.cast(hit.value());
        }
        try {
            T value = call.get();
            if (cacheOn && "OK".equals(status.apply(value))) {
                if (cache.size() >= MAX_CACHE) {
                    cache.clear();
                }
                cache.put(key, new Cached(value, System.nanoTime() + settings.cache().ttl().toNanos()));
            }
            return value;
        } catch (OpenApiException | NumberFormatException e) {
            return empty.apply("ERROR");
        }
    }

    /** 설정의 제공처 이름을 비교하기 쉬운 모양으로 바꾼다. */
    public static String providerName(String provider) {
        return provider == null ? "" : provider.trim().toLowerCase(Locale.ROOT);
    }
}
