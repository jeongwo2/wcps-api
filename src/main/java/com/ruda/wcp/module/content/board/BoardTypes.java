package com.ruda.wcp.module.content.board;

import java.util.Map;
import java.util.Set;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.BoardTypes
 * 프로그램 목적: 게시판 유형 기준값. 게시판 관리 화면이 글(게시물·댓글)을 직접 다루는 유형과
 *   전용 화면이 따로 있는 유형을 구분한다.
 * 주요 기능 : 1) 전체 유형 목록  2) 이 화면 소관 유형  3) 전용 화면ID 조회
 * 코딩 순서 : ① 유형 상수 ② 소관 판정 메서드(Service 가 호출)
 * 변경이력: 2026.12.15  WCPS    최초작성
 * ============================================================================
 */
public final class BoardTypes {

    /** 설정 화면에서 고를 수 있는 전체 유형. */
    public static final Set<String> ALL = Set.of("NOTICE", "GENERAL", "WORK", "LIBRARY", "FAQ", "QNA", "GALLERY", "SURVEY", "EVENT");

    /** 게시물·댓글 조치를 이 화면에서 하는 유형(자유·업무·갤러리). */
    public static final Set<String> ADMIN_MANAGED = Set.of("GENERAL", "WORK", "GALLERY");

    /** 글 관리를 전용 화면이 맡는 유형 → 화면ID(바로가기 안내용). */
    private static final Map<String, String> OWNER_SCREEN = Map.of("NOTICE", "CSM_NOTI_MGT", "FAQ", "CSM_FAQ_MGT", "QNA", "CSM_FAQ_MGT",
            "LIBRARY", "CSM_RESOURCE_MGT");

    private BoardTypes() {
    }

    /** 다른 화면 소관이면 그 화면ID, 이 화면 소관(또는 매핑 없음)이면 null. */
    public static String ownerScreen(String boardTypeCode) {
        return OWNER_SCREEN.get(boardTypeCode);
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 게시판 유형 기준값. 소관 유형에서 벗어난 글은 Service 가 BRD_006 으로 거부한다.
 * - 데이터 흐름: tb_board.board_type_code → ADMIN_MANAGED 포함 여부 → 허용/거부
 * - 개선점: TODO:[개선안] 유형 코드를 공통코드(BOARD_TYPE)로 옮기면 하드코딩 목록을 없앨 수 있다.
 * [초보자 핵심 개념]
 * 1) 상수 집합(Set.of): 허용 값을 한 곳에 모아 두면 if 문 여러 곳을 고치지 않아도 된다.
 * 2) 소관 판정: 같은 테이블을 여러 화면이 나눠 쓸 때 "누가 책임지는가"를 코드로 정해 둔다.
 * ============================================================================
 */