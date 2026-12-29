package com.ruda.wcp.global.audit;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.audit.AccessAction
 * 프로그램 목적: 개인정보 접근 이력의 행위 코드(actionCode) 공통 enum.
 *  - 업무 설명: Service 마다 "VIEW", "EXPORT" 문자열 상수를 따로 두지 않고 이 enum 을 사용한다.
 *  - 책임      : 행위 코드 값의 단일 원본 (DB 저장값 = code())
 *  - 허용 의존 : 없음 (JDK 만)
 *  - 변경 영향 : tb_indvdl_info_inq_his.action_code 저장값 - 값 변경 시 기존 이력과 불일치
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.21  WCPS    최초작성 (UserService·EmployeeService 행위 코드 상수 통합)
 * ============================================================================
 */
public enum AccessAction {
    VIEW, CREATE, UPDATE, DELETE, EXPORT, UNLOCK;

    /** DB 에 저장하는 행위 코드 (enum 이름과 동일). */
    public String code() {
        return name();
    }
}
