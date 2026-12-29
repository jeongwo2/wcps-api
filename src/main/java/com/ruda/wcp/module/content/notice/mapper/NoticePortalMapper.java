/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notice.mapper.NoticePortalMapper
 * 프로그램 목적: 사용자 공지 조회 SQL. 모든 쿼리가 같은 노출 조건을 쓴다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 목록·건수 2) 요약 3) 상세·이웃
 * 코딩 순서 : XML → 인터페이스 → NoticePortalService
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    게시판·공지 포털 설계 구현
 * ============================================================================
 */
package com.ruda.wcp.module.content.notice.mapper;

import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.content.notice.dto.request.NoticePortalSearchRequest;
import com.ruda.wcp.global.security.UserScope;

@Mapper
public interface NoticePortalMapper {

    long countNotices(@Param("c") NoticePortalSearchRequest condition, @Param("scope") UserScope scope);

    List<CamelHashMap> selectNotices(@Param("c") NoticePortalSearchRequest condition, @Param("scope") UserScope scope);

    List<CamelHashMap> selectPinned(@Param("c") NoticePortalSearchRequest condition, @Param("scope") UserScope scope);

    CamelHashMap selectSummary(@Param("c") NoticePortalSearchRequest condition, @Param("scope") UserScope scope);

    Optional<CamelHashMap> selectNotice(@Param("noticeId") Long noticeId, @Param("scope") UserScope scope);

    Optional<CamelHashMap> selectNeighbor(@Param("noticeId") Long noticeId, @Param("older") boolean older,
            @Param("c") NoticePortalSearchRequest condition, @Param("scope") UserScope scope);

    List<CamelHashMap> selectDepts(@Param("scope") UserScope scope);

    int countReadToday(@Param("noticeId") Long noticeId, @Param("userId") Long userId);
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 공지 포털 SQL. 데이터 흐름: 조건 + UserScope → 결과.
 *
 * [초보자 핵심 개념]
 * 1) 노출 조건 공유 : 목록에 없는 공지는 상세·첨부도 열리지 않는다.
 * 2) Optional : 없는 결과를 안전하게 처리한다.
 * ============================================================================
 */
