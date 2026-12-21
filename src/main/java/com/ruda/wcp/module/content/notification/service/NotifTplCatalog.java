package com.ruda.wcp.module.content.notification.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notification.service.NotifTplCatalog
 * 프로그램 목적: 알림 템플릿 관리(CSM_MSG_TPL)의 기준값(알림유형·채널·치환 변수 사전) 한 곳 정의
 *  - 업무 설명: 알림유형은 tb_ntcn_tmpl.biz_cat_code 의 CHECK 값 7종과 같다. 변수 사전은 공통코드 시드(NOTIF_VAR) 확정 전까지 코드로 둔다 [확인 필요].
 * 변경이력: 2026.12.15  WCPS    최초작성
 * ============================================================================
 */
public final class NotifTplCatalog {

    public static final String WEB = "WEB";
    public static final String MAIL = "MAIL";
    public static final String SMS = "SMS";
    public static final String PUSH = "PUSH";
    /** 화면 채널 순서(저장 JSON 키 순서이기도 하다) */
    public static final List<String> CHANNELS = List.of(WEB, MAIL, SMS, PUSH);
    /** 화면 채널 → tb_ntcn_tmpl/tb_ntcn_his.send_type_code (알림함은 PUSH 행) */
    public static final Map<String, String> SEND_TYPE = Map.of(WEB, "PUSH", MAIL, "EMAIL", SMS, "SMS");

    /** 알림유형(biz_cat_code CHECK 값과 동일) */
    public static final Map<String, String> TYPES = new LinkedHashMap<>();

    /** 변수 정의: 키, 한글명, 예시 값, 적용 알림유형(빈 집합이면 전체), 필수 알림유형 */
    public record Var(String key, String label, String sample, Set<String> types, Set<String> requiredTypes) {
        public boolean appliesTo(String type) {
            return types.isEmpty() || types.contains(type);
        }

        public boolean requiredFor(String type) {
            return requiredTypes.contains(type);
        }
    }

    public static final List<Var> VARIABLES = List.of(
            new Var("user_nm", "수신자명", "홍길동", Set.of(), Set.of()),
            new Var("req_dt", "처리시각", "2026-12-13 09:30", Set.of(), Set.of()),
            new Var("link_url", "바로가기", "/pages/portal/home.html", Set.of(), Set.of()),
            new Var("doc_title", "문서제목", "출장비 정산", Set.of("APPR", "SVC", "STD"), Set.of("APPR")),
            new Var("drafter_nm", "기안자명", "김기안", Set.of("APPR"), Set.of()),
            new Var("doc_id", "문서ID", "10234", Set.of("APPR", "SVC"), Set.of()),
            new Var("leave_period", "휴가기간", "2026-12-20 ~ 2026-12-22", Set.of("LEAVE", "ATT"), Set.of()),
            new Var("notice_title", "공지제목", "연말 시스템 점검 안내", Set.of("BRD"), Set.of()),
            new Var("event_dt", "일정일시", "2026-12-20 14:00", Set.of("CAL"), Set.of()));

    static {
        TYPES.put("APPR", "전자결재");
        TYPES.put("ATT", "근태");
        TYPES.put("LEAVE", "휴가");
        TYPES.put("CAL", "일정");
        TYPES.put("SVC", "서비스");
        TYPES.put("STD", "표준");
        TYPES.put("BRD", "게시판");
    }

    private NotifTplCatalog() {
    }

    /** 알림유형에서 쓸 수 있는 변수 목록 (type 이 null 이면 전체) */
    public static List<Var> variablesOf(String type) {
        return VARIABLES.stream().filter(v -> type == null || v.appliesTo(type)).toList();
    }
}
