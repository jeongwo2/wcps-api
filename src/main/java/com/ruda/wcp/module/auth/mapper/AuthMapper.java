package com.ruda.wcp.module.auth.mapper;

import java.util.Optional;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import com.ruda.wcp.global.util.CamelHashMap;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.auth.mapper.AuthMapper
 * 프로그램 목적: 로그인 ID로 인증 정보를 조회한다.
 * 주요 기능 : 인증 사용자 조회
 * 코딩 순서 : Service → Mapper → XML
 * 변경이력 : 2026.11.12 WCPS 최초작성
 * ============================================================================
 */
@Mapper // XML에 정의된 안전한 바인딩 쿼리를 연결한다
public interface AuthMapper {
    int loginFailure(@Param("loginId") String loginId);
    int loginSuccess(@Param("loginId") String loginId, @Param("version") long version);
    /** 로그인 ID로 한 계정을 조회한다. 없으면 Optional.empty를 반환한다. */
    Optional<CamelHashMap> findByLoginId(@Param("loginId") String loginId);

    /** 해시 원문을 조회하지 않는 본인 비밀번호 상태. */
    Optional<CamelHashMap> selectPasswordStatus(@Param("loginId") String loginId);

    /** 유효한 WCP 권한그룹 코드를 조회한다. */
    List<String> selectActiveRoleCodes(@Param("loginId") String loginId);

    /** 권한그룹에서 조회가 허용된 WCP 메뉴를 표시 순서대로 조회한다. */
    List<CamelHashMap> selectAccessibleMenus(@Param("loginId") String loginId);
}

/* [코드 리뷰] 조회 결과는 인증 서비스에만 전달한다.
 * 핵심 개념: Optional은 조회 실패를 표현한다. MyBatis는 XML의 쿼리 ID와 메서드를 연결한다. */
