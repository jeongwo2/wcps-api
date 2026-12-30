package com.ruda.wcp.global.openapi;

import java.time.LocalDateTime;

/** 원천 하나를 담당한다. source() 는 설정 이름, code() 는 화면 카드 코드(tb_info_source.info_code). */
public interface InfoCollector {

    /** 이름 두 개와 수집 메서드를 묶어 수집기 하나를 만든다. */
    static InfoCollector of(String source, String code, java.util.function.Supplier<Snapshot> collect) {
        return new InfoCollector() {
            @Override
            public String source() {
                return source;
            }

            @Override
            public String code() {
                return code;
            }

            @Override
            public Snapshot collect() {
                return collect.get();
            }
        };
    }

    String source();

    String code();

    /** 원천을 호출해 저장할 값을 만든다. 실패하면 OpenApiException. */
    Snapshot collect();

    /** 저장 1건: 카드 코드, 지역, 원천 기준시각, 정리한 JSON */
    record Snapshot(String infoCode, String regionKey, LocalDateTime baseAt, String payloadJson) {
    }
}
