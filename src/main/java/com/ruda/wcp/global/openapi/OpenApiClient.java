package com.ruda.wcp.global.openapi;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.ruda.wcp.global.openapi.OpenApiProperties;

/**
 * 외부 Open API 공통 호출 (제한 시간, 통신 실패·5xx 1회 재시도, 2MB 초과 거절, 리다이렉트 안 따라감).
 * [주의] 예외 메시지에 URL(인증키 포함)을 넣지 않는다.
 */
@Component // Bean 등록
public class OpenApiClient {

    private static final int MAX_BYTES = 2 * 1024 * 1024;
    private static final int MAX_ATTEMPTS = 2;

    private final OpenApiProperties props;
    private final HttpClient http;

    public OpenApiClient(OpenApiProperties props) {
        this.props = props;
        this.http = HttpClient.newBuilder().connectTimeout(props.timeout()).followRedirects(HttpClient.Redirect.NEVER).build();
    }

    /** GET 호출. query 값은 여기서 URL 인코딩한다. */
    public byte[] get(String url, Map<String, String> query, Map<String, String> headers) {
        return send(request(url, query, headers).GET().build());
    }

    /** 원천마다 제한 시간이 다를 때 쓰는 GET 호출(위치·지도 API). */
    public byte[] get(String url, Map<String, String> query, Map<String, String> headers, Duration timeout) {
        return send(request(url, query, headers).timeout(timeout).GET().build());
    }

    /** JSON 본문 POST 호출. */
    public byte[] postJson(String url, Map<String, String> query, String body) {
        return send(request(url, query, Map.of("Content-Type", "application/json"))
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8)).build());
    }

    private HttpRequest.Builder request(String url, Map<String, String> query, Map<String, String> headers) {
        String queryString = query.entrySet().stream()
                .map(entry -> entry.getKey() + "=" + URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8))
                .collect(Collectors.joining("&"));
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(queryString.isEmpty() ? url : url + "?" + queryString))
                    .timeout(props.timeout());
            headers.forEach(builder::header);
            return builder;
        } catch (IllegalArgumentException e) {
            // 원래 예외 메시지에는 주소(키 포함)가 들어 있으므로 넘기지 않는다.
            throw new OpenApiException("요청 주소 오류");
        }
    }

    private byte[] send(HttpRequest request) {
        for (int attempt = 1; ; attempt++) {
            try {
                HttpResponse<InputStream> response = http.send(request, HttpResponse.BodyHandlers.ofInputStream());
                try (InputStream stream = response.body()) {
                    if (response.statusCode() >= 500 && attempt < MAX_ATTEMPTS) {
                        continue;
                    }
                    if (response.statusCode() / 100 != 2) {
                        throw new OpenApiException("HTTP " + response.statusCode());
                    }
                    // 한도보다 1바이트 더 읽어 보면 전부 받지 않고도 초과를 알 수 있다.
                    byte[] body = stream.readNBytes(MAX_BYTES + 1);
                    if (body.length > MAX_BYTES) {
                        throw new OpenApiException("응답 크기 초과");
                    }
                    return body;
                }
            } catch (IOException e) {
                if (attempt >= MAX_ATTEMPTS) {
                    throw new OpenApiException("통신 실패");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new OpenApiException("호출 중단");
            }
        }
    }
}
