package com.ruda.wcp.module.portal.info.service;

import com.ruda.wcp.global.openapi.InfoCollector;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.openapi.OpenApiException;
import com.ruda.wcp.global.openapi.OpenApiProperties;
import com.ruda.wcp.module.portal.info.mapper.InfoMapper;

import com.ruda.wcp.integration.publicdata.service.PublicDataService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 서버를 켜고 30초 뒤 한 번, 그 뒤 매시 10분 수집. 원천 하나가 실패해도 나머지는 계속한다.
 * DB 의 use_yn='Y' 이고 설정의 enabled·인증키가 모두 있을 때만 외부를 호출한다(키가 없으면 호출 없음).
 */
@Slf4j
@Component // Bean 등록
@RequiredArgsConstructor // final 필드 생성자 주입
public class InfoCollectJob {

    private final List<InfoCollector> collectors; // 환율·경제통계·유가 서비스
    private final PublicDataService publicData; // 공공데이터포털 원천들
    private final OpenApiProperties props;
    private final InfoMapper mapper;

    /** 키를 넣고 서버를 켜면 바로 값을 볼 수 있게 한 번 실행한다. */
    @Scheduled(initialDelay = 30_000)
    public void runOnStart() {
        run();
    }

    // synchronized: 기동 수집과 정시 수집이 겹쳐 같은 값을 두 번 받지 않게 한다.
    @Scheduled(cron = "0 10 * * * *", zone = "Asia/Seoul")
    public synchronized void run() {
        Set<String> active = Set.copyOf(mapper.selectActiveCodes());
        for (InfoCollector collector : Stream.concat(collectors.stream(), publicData.collectors().stream()).toList()) {
            if (active.contains(collector.code()) && props.usable(collector.source())) {
                collect(collector);
            }
        }
    }

    private void collect(InfoCollector collector) {
        try {
            mapper.upsertSnapshot(collector.collect(), DateTimeUtils.now());
            mapper.updateSourceResult(collector.code(), true);
        } catch (OpenApiException e) {
            log.warn("[InfoCollect] {} 실패: {}", collector.code(), e.getMessage());
            mapper.updateSourceResult(collector.code(), false);
        } catch (RuntimeException e) {
            // 예상 못한 오류도 다른 원천을 막지 않는다. 메시지에 주소가 섞일 수 있어 종류만 남긴다.
            log.warn("[InfoCollect] {} 실패: {}", collector.code(), e.getClass().getSimpleName());
            mapper.updateSourceResult(collector.code(), false);
        }
    }
}
