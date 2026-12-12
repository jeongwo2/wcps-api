package com.ruda.wcp.module.system.user.dto.response;

import java.time.LocalDateTime;

import com.ruda.wcp.global.util.CamelHashMap;

/**
 * 사용자 목록 1행. 개인정보 최소 노출을 위해 이메일·휴대전화는 목록에 넣지 않는다(상세에서 조회).
 * 키는 UserMapper.xml selectUserList 컬럼·별칭의 camelCase 이름이다.
 */
public record UserResponse(
        Long userId,
        String loginId,
        String userNm,
        Long deptId,
        String deptNm,
        String positionCode,
        String dutyCode,
        String positionNm,
        String dutyNm,
        String statusCode,
        String statusNm,
        String lockYn,
        LocalDateTime lastLoginAt,
        String useYn,
        LocalDateTime updatedAt, Long employeeId, String employeeNo, String employeeStatus, String externalNo,
        java.time.LocalDate validFrom, java.time.LocalDate validTo, int passwordErrCnt, int concurrentCount) {

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(UserResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static UserResponse from(CamelHashMap row) {
        return new UserResponse(
                row.getLong("userId"),
                row.getString("loginId"),
                row.getString("userNm"),
                row.getLong("deptId"),
                row.getString("deptNm"),
                row.getString("positionCode"),
                row.getString("dutyCode"),
                row.getString("positionNm"),
                row.getString("dutyNm"),
                row.getString("statusCode"),
                row.getString("statusNm"),
                row.getString("lockYn"),
                row.getLocalDateTime("lastLoginAt"),
                row.getString("useYn"),
                row.getLocalDateTime("updatedAt"), row.getLong("employeeId"), row.getString("employeeNo"), row.getString("employeeStatus"), row.getString("externalNo"),
                row.getLocalDate("validFrom"), row.getLocalDate("validTo"), row.getInt("passwordErrCnt", 0), row.getInt("concurrentCount", 0));
    }
}
