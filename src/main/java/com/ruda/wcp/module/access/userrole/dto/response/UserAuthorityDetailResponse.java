package com.ruda.wcp.module.access.userrole.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.ruda.wcp.global.util.CamelHashMap;

/**
 * 사용자 권한 상세 = 사용자 기본 정보 + 부여된 시스템 권한 목록.
 *  - 사용처: 권한별 사원 (GET /api/access/users/{userId}/authorities)
 */
public record UserAuthorityDetailResponse(UserHeader user, List<AuthorityItem> authorities) {

    /** 사용자 기본 정보 (화면 상단 표시). */
    public record UserHeader(Long userId, String loginId, String userNm, Long deptId, String deptNm, String statusCode) {

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(UserAuthorityDetailResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
        public static UserHeader from(CamelHashMap row) {
            return new UserHeader(
                    row.getLong("userId"),
                    row.getString("loginId"),
                    row.getString("userNm"),
                    row.getLong("deptId"),
                    row.getString("deptNm"),
                    row.getString("statusCode"));
        }
    }

    /** 부여된 권한 1건 (시스템·권한그룹·유효기간·버전). version 은 기간변경·회수 요청에 돌려보내는 updated_at. */
    public record AuthorityItem(
            Long userAuthorId,
            Long sysId,
            String sysCode,
            String sysNm,
            Long authorGrpId,
            String authorGrpCode,
            String authorGrpNm,
            LocalDate validFrom,
            LocalDate validTo,
            LocalDateTime version) {

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(UserAuthorityDetailResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
        public static AuthorityItem from(CamelHashMap row) {
            return new AuthorityItem(
                    row.getLong("userAuthorId"),
                    row.getLong("sysId"),
                    row.getString("sysCode"),
                    row.getString("sysNm"),
                    row.getLong("authorGrpId"),
                    row.getString("authorGrpCode"),
                    row.getString("authorGrpNm"),
                    row.getLocalDate("validFrom"),
                    row.getLocalDate("validTo"),
                    row.getLocalDateTime("updatedAt"));
        }
    }

    /** 사용자 헤더 1건 + 권한 목록 → 응답. */
    public static UserAuthorityDetailResponse of(CamelHashMap userRow, List<CamelHashMap> authorityRows) {
        return new UserAuthorityDetailResponse(
                UserHeader.from(userRow),
                authorityRows.stream().map(AuthorityItem::from).toList());
    }
}
