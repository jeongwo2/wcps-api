package com.ruda.wcp.global.openapi;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/** 이름 주의: global.config.OpenApiConfig(Swagger)와 겹치면 서버가 켜지지 않는다. wcps.openapi 설정 바인딩 등록. 현재 시각은 Clock 빈 대신 공통 DateTimeUtils 를 쓴다. */
@Configuration // 설정 클래스
@EnableConfigurationProperties({ OpenApiProperties.class, LocationProperties.class }) // yml 값을 record 에 담는다
public class InfoApiConfig {
}
