package com.ruda.wcp.module.system.user.dto.response;

import java.time.LocalDateTime;
import java.util.List;

import com.ruda.wcp.global.util.CamelHashMap;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.user.dto.response.UserDetailResponse
 * 프로그램 목적: 사용자 상세(기본정보·부서·권한·잠금 상태)를 돌려준다. 비밀번호 해시 등 비밀정보는 포함하지 않는다.
 *  - 업무 설명: version 은 수정 요청에 그대로 돌려보내는 낙관적 잠금 값(updated_at)이다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 응답 항목 정의  2) 조인 결과(CamelHashMap) + 권한 목록 → 응답 변환
 * 코딩 순서 : ① 화면 항목 확인 → ② record 선언 → ③ of(CamelHashMap, roles)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.12  WCPS    최초작성
 * 2026.11.12  WCPS    DDL 반영: 인증 유형·잠금 일시 추가
 * ============================================================================
 */
public record UserDetailResponse(
        Long userId,
        String loginId,
        String userNm,
        Long deptId,
        String deptNm,
        String positionCode,
        String dutyCode,
        String positionNm,
        String dutyNm,
        // [변경 2026.11.12] tb_user.auth_type_code 추가 (LOCAL, SSO)
        String authTypeCode,
        String email,
        String mobileNo,
        String statusCode,
        String statusNm,
        String lockYn,
        Integer passwordErrCnt,
        // [변경 2026.11.12] tb_user.locked_at 추가
        LocalDateTime lockedAt,
        LocalDateTime lastLoginAt,
        String useYn,
        LocalDateTime createdAt,
        String createdBy,
        LocalDateTime updatedAt,
        String updatedBy,
        LocalDateTime version,
        List<UserRoleResponse> roles, Long employeeId, String employeeNo, String employeeStatus, String externalNo,
        String userNmEn, String extensionTel, String adminMemo, java.time.LocalDate validFrom, java.time.LocalDate validTo) {

    public UserDetailResponse {
        roles = List.copyOf(roles); // 변경 불가 복사본
    }

    /**
     * 메소드명 : of
     * 하는 일  : 상세 조인 결과 1행 + 권한 목록 → 응답 DTO
     * @param row   UserMapper.selectUserDetail 결과
     * @param roles 부여된 권한그룹 목록
     * @return 응답 DTO
     */
    public static UserDetailResponse of(CamelHashMap row, List<UserRoleResponse> roles) {
        // [주의] 키 이름은 XML 별칭과 맞아야 한다. 오타는 컴파일 오류가 아니라 null 이 되므로 Mapper 테스트로 확인한다
        LocalDateTime updatedAt = row.getLocalDateTime("updatedAt");
        return new UserDetailResponse(
                row.getLong("userId"),
                row.getString("loginId"),
                row.getString("userNm"),
                row.getLong("deptId"),
                row.getString("deptNm"),
                row.getString("positionCode"),
                row.getString("dutyCode"),
                row.getString("positionNm"),
                row.getString("dutyNm"),
                row.getString("authTypeCode"),
                row.getString("email"),
                row.getString("mobileNo"),
                row.getString("statusCode"),
                row.getString("statusNm"),
                row.getString("lockYn"),
                row.getInteger("passwordErrCnt"),
                row.getLocalDateTime("lockedAt"),
                row.getLocalDateTime("lastLoginAt"),
                row.getString("useYn"),
                row.getLocalDateTime("createdAt"),
                row.getString("createdBy"),
                updatedAt,
                row.getString("updatedBy"),
                updatedAt,
                roles, row.getLong("employeeId"), row.getString("employeeNo"), row.getString("employeeStatus"), row.getString("externalNo"),
                row.getString("userNmEn"), row.getString("extensionTel"), row.getString("adminMemo"), row.getLocalDate("validFrom"), row.getLocalDate("validTo"));
    }
}

/* ============================================================================
 * [코드 리뷰] 사용자 상세 응답. 데이터 흐름: selectUserDetail(CamelHashMap) + selectUserRoles → of() → JSON.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 낙관적 잠금 : 조회할 때 받은 버전값을 수정 요청에 함께 보내고, 저장 시 DB 값과 같을 때만 수정한다. 다르면 누군가 먼저 수정한 것이다.
 * 2) 비밀정보 제외 : 응답 DTO 에 필드가 없으면 실수로도 노출되지 않는다. 그래서 Entity·Map 을 그대로 응답하지 않는다.
 * ============================================================================
 */
