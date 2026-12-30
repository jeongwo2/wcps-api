package com.ruda.wcp.module.portal.info.service;

import com.ruda.wcp.global.openapi.InfoErrorCode;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.openapi.OpenApiClient;
import com.ruda.wcp.global.openapi.OpenApiException;
import com.ruda.wcp.global.openapi.ExtText;
import com.ruda.wcp.global.openapi.OpenApiProperties;
import com.ruda.wcp.module.portal.info.dto.PortalInfoDtos.SearchItem;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** NAVER API HUB 검색. 결과는 저장하지 않는다. 검색 종류(type)는 Controller 에서 4종만 통과시킨다. */
@Slf4j
@Service // 업무 로직 Bean
@RequiredArgsConstructor // final 필드 생성자 주입
public class ExtSearchService {

    private static final String SOURCE = "naver";

    private final OpenApiClient client;
    private final OpenApiProperties props;
    private final ObjectMapper json;

    /**
     * 메소드명 : search
     * 하는 일  : 외부 검색 결과 5건을 제목·링크로 돌려준다.
     * @throws BusinessException INFO_503 원천 미설정·호출 실패
     */
    public List<SearchItem> search(String type, String query) {
        if (!props.usable(SOURCE)) {
            throw new BusinessException(InfoErrorCode.SOURCE_UNAVAILABLE);
        }
        OpenApiProperties.Source src = props.source(SOURCE);
        try {
            byte[] body = client.get(src.url() + "/" + type, Map.of("query", query, "display", "5"),
                    Map.of("X-NCP-APIGW-API-KEY-ID", src.keyId(), "X-NCP-APIGW-API-KEY", src.key()));
            List<SearchItem> items = new ArrayList<>();
            json.readTree(body).path("items").forEach(node -> {
                String link = node.path("link").asText();
                if (ExtText.isWebLink(link)) {
                    items.add(new SearchItem(ExtText.plain(node.path("title").asText()), link));
                }
            });
            return items;
        } catch (IOException | OpenApiException e) {
            log.warn("[ExtSearch] 호출 실패: {}", e.getClass().getSimpleName());
            throw new BusinessException(InfoErrorCode.SOURCE_UNAVAILABLE);
        }
    }
}
