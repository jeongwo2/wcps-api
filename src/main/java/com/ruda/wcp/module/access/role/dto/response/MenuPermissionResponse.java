package com.ruda.wcp.module.access.role.dto.response;

import com.ruda.wcp.global.util.CamelHashMap;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.role.dto.response.MenuPermissionResponse
 * 프로그램 목적: 권한그룹 상세 화면의 메뉴별 권한 한 줄(메뉴 정보 + 조회·등록·수정·삭제·다운로드 권한)을 돌려준다.
 *  - 업무 설명: 메뉴(tb_menu)와 메뉴 권한(tb_author_menu)의 조인 결과. 권한이 없는 메뉴는 모두 N으로 온다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 응답 항목 정의  2) 조인 결과(CamelHashMap) → 응답 변환
 * 코딩 순서 : ① 화면 항목 확인 → ② record 선언 → ③ from(CamelHashMap)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    조인 결과를 전용 모델(AuthorMenuPermission) 대신 CamelHashMap 으로 받도록 변경
 * 2026.11.12  WCPS    DDL 반영: 메뉴 권한 항목명 변경
 * ============================================================================
 */
public record MenuPermissionResponse(
        Long menuId,
        Long parentMenuId,
        String menuNm,
        String menuPath,
        Integer sortOrdr,
        String inquireYn,
        // [변경 2026.11.12] registerYn → createYn·updateYn, excelYn → exportYn (tb_author_menu 컬럼 변경)
        String createYn,
        String updateYn,
        String deleteYn,
        String exportYn) {

    /**
     * 메소드명 : from
     * 하는 일  : 조인 조회 결과 1행 → 응답 DTO. 키는 XML 의 컬럼명·별칭(menu_path 등)을 camelCase 로 바꾼 이름이다.
     * @param row RoleMapper.selectMenuPermissions 결과 1행
     * @return 응답 DTO
     */
    public static MenuPermissionResponse from(CamelHashMap row) {
        // [주의] 키 이름은 XML 별칭과 맞아야 한다. 오타가 나도 컴파일 오류가 아니라 null 이 되므로 Mapper 테스트로 확인한다
        return new MenuPermissionResponse(
                row.getLong("menuId"),
                row.getLong("parentMenuId"),
                row.getString("menuNm"),
                row.getString("menuPath"),
                row.getInteger("sortOrdr"),
                row.getString("inquireYn"),
                row.getString("createYn"),
                row.getString("updateYn"),
                row.getString("deleteYn"),
                row.getString("exportYn"));
    }
}

/* ============================================================================
 * [코드 리뷰] 조인 결과 응답 DTO. 데이터 흐름: XML(resultType=CamelHashMap) → List<CamelHashMap> → from() → JSON.
 * - API 응답은 Map 이 아닌 이 DTO 로 내보낸다 (CamelHashMap 은 Mapper ↔ Service 사이에서만 사용).
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) Map 결과의 타입 : DB 드라이버가 정한 타입(Long, BigInteger, Integer ...)이 그대로 담긴다. getLong 같은 변환 메서드로 꺼내야 안전하다.
 * 2) 조인 결과용 모델을 만들지 않는 이유 : 테이블과 1:1 이 아닌 조회 모양마다 클래스를 만들면 파일이 늘어난다. 응답 DTO 하나로 정리한다.
 * ============================================================================
 */
