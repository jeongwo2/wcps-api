package com.ruda.wcp.global.api;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.api.CardLoader
 * 프로그램 목적: 여러 카드를 한 번에 돌려주는 홈 API 에서, 카드 1개의 실패가 전체를 실패시키지 않게 한다.
 *  - 사용처: AdminHomeService(관리자 홈), PortalHomeDashboardService(일반사용자 홈)
 *  - [주의] 호출하는 메서드에 트랜잭션을 걸지 않는다. 한 트랜잭션이면 1건의 실패가 전체를 롤백 상태로 만든다.
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    최초작성 (관리자·일반 홈 공통)
 * ============================================================================
 */
@Slf4j
public final class CardLoader {

    private final Map<String, CardStatus> cards = new LinkedHashMap<>();

    /**
     * 메소드명 : load
     * 하는 일  : 카드 1개를 조회하고 상태를 기록한다.
     * @param card  카드 이름
     * @param query 조회
     * @return 조회 결과. 실패하면 null
     */
    public <T> T load(String card, Supplier<T> query) {
        try {
            T result = query.get();
            boolean empty = result instanceof Collection<?> rows && rows.isEmpty();
            cards.put(card, empty ? CardStatus.EMPTY : CardStatus.OK);
            return result;
        } catch (RuntimeException e) {
            // [주의] 원인은 서버 로그에만 남긴다. 응답에는 상태(ERROR)만 싣는다.
            log.error("[Home] card query failed: card={}", card, e);
            cards.put(card, CardStatus.ERROR);
            return null;
        }
    }

    /** 지금까지 조회한 카드의 상태(조회 순서 유지). */
    public Map<String, CardStatus> cards() {
        return cards;
    }
}

/* ============================================================================
 * [코드 리뷰] 요청마다 new 로 만들어 쓴다(상태를 갖기 때문에 Bean 으로 등록하지 않는다).
 *
 * [초보자 핵심 개념] 1) Supplier<T>: "나중에 실행할 조회"를 인자로 넘긴다. 2) 제네릭 <T>: 카드마다 다른 결과 타입을 그대로 돌려준다.
 * ============================================================================
 */
