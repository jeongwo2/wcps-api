/**
 * 외부 기관 Open API 연계. 의존 방향은 module → integration → global 이며 여기서는 module 을 import 하지 않는다.
 *
 * <pre>
 * controller  화면이 바로 조회하는 API
 * service     PublicDataService(공공데이터포털), ExchangeRateService(수출입은행), EconomicStatService(한국은행),
 *             FuelPriceService(오피넷), MapSearchService(브이월드), AddressCoordService(행안부)
 * dto         서비스별 요청·응답
 * </pre>
 * 공용 도구(호출기·설정·응답 해석·캐시)는 global.openapi 에 있다.
 * 수집 값의 저장 테이블은 하나라서 Mapper 를 따로 두지 않고 module.portal.info.mapper.InfoMapper 를 쓴다.
 * 읽는 순서: controller → service → global.openapi.OpenApiClient.
 */
package com.ruda.wcp.integration.publicdata;
