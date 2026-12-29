package com.ruda.wcp.global.code;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.code.PlatformCodes
 * 프로그램 목적: 이 플랫폼 자신을 가리키는 기준 코드(시스템 코드, 최고관리자 권한그룹 코드)를 한 곳에 둔다.
 *               Java 와 MyBatis XML 이 같은 값을 쓰도록 XML 에서는 bind 로 이 상수를 참조한다.
 *  - 업무 설명: 권한그룹·공통코드·개인정보 접근 이력 등은 tb_sys(sys_id) 에 속한다.
 *               이 API 가 관리하는 데이터는 sys_code = WCP 시스템 소속으로 저장한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 플랫폼 시스템 코드  2) 최고관리자 권한그룹 코드
 * 코딩 순서 : ① 상수 선언 → ② XML: <bind name="sysCode" value="@com.ruda.wcp.global.code.PlatformCodes@SYS_CODE"/>
 *  - 책임      : 플랫폼 기준 코드(시스템 WCP, 최고관리자 SYS_ADMIN) 상수 단일 원본
 *  - 허용 의존 : 없음 (순수 상수)
 *  - 사용처    : RoleService(최고관리자 그룹 보호), DashboardService(관리자 역할 판정), PlatformSql.xml(wcpSysId·adminAuthorGrpCode 조각)
 *                → AdminAccessMapper·LogMapper 등 shared 의 XML 이 include 로 같은 값을 사용
 *  - 변경 영향 : PlatformSql.xml·RoleService·관리자 판단·로그 sys_id - 값 변경 시 tb_sys·tb_author_grp 데이터와 함께 변경
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.12  WCPS    최초작성 (DDL 전체 구축 스크립트 반영: sys_id 추가, 관리자 코드 SYS_ADMIN)
 * ============================================================================
 */
public final class PlatformCodes {

    /** 이 플랫폼의 시스템 코드 (tb_sys.sys_code) */
    public static final String SYS_CODE = "WCP";

    /** 최고관리자 권한그룹 코드 (tb_author_grp.author_grp_code, 시스템 WCP 소속) */
    public static final String ADMIN_AUTHOR_GRP_CODE = "SYS_ADMIN";

    private PlatformCodes() {
    }
}

/* ============================================================================
 * [코드 리뷰] 기준 코드 상수 모음. 데이터 흐름: Service(Java 상수) / Mapper XML(bind → #{} 바인딩) → SQL 조건.
 * - TODO:[개선안] 여러 시스템을 한 API 에서 관리하게 되면 요청별 시스템 선택(sys_id)으로 바꾼다.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 매직 값 제거 : 같은 문자열을 여러 파일에 직접 쓰면 바꿀 때 누락이 생긴다. 상수 한 곳만 고치면 되게 한다.
 * 2) MyBatis bind : XML 안에서 Java 상수를 변수로 만들어 #{} 로 바인딩한다. ${} 문자열 치환이 아니라서 SQL 삽입 위험이 없다.
 * ============================================================================
 */
