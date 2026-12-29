/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.mapper.PortalPostMapper
 * 프로그램 목적: 사용자 게시글의 조회·저장·추천·열람 SQL 연결.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 목록·상세 2) 저장·삭제 3) 추천·조회수
 * 코딩 순서 : XML → 인터페이스 → Service
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    게시판·공지 포털 설계 구현
 * ============================================================================
 */
package com.ruda.wcp.module.content.board.mapper;

import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.content.board.dto.request.PortalBoardSearchRequest;
import com.ruda.wcp.module.content.board.model.PortalBoardPost;
import com.ruda.wcp.global.security.UserScope;

@Mapper
public interface PortalPostMapper {

    long countPosts(@Param("c") PortalBoardSearchRequest condition, @Param("scope") UserScope scope);

    List<CamelHashMap> selectPosts(@Param("c") PortalBoardSearchRequest condition, @Param("scope") UserScope scope);

    /** 볼 수 있는 글만 돌려준다(게시 중 또는 내 글). */
    Optional<CamelHashMap> selectPost(@Param("postId") Long postId, @Param("scope") UserScope scope);

    Optional<CamelHashMap> selectNeighbor(@Param("postId") Long postId, @Param("boardId") Long boardId,
            @Param("older") boolean older, @Param("scope") UserScope scope);

    List<CamelHashMap> selectDrafts(@Param("boardId") Long boardId, @Param("userId") Long userId);

    int countDrafts(@Param("boardId") Long boardId, @Param("userId") Long userId);

    int countRecentPosts(@Param("userId") Long userId);

    int insertPost(PortalBoardPost post);

    int updatePost(PortalBoardPost post);

    int softDeletePost(@Param("postId") Long postId, @Param("userId") Long userId, @Param("loginId") String loginId);

    int countReadToday(@Param("postId") Long postId, @Param("userId") Long userId);

    int upsertRead(@Param("postId") Long postId, @Param("userId") Long userId);

    int increaseViews(@Param("postId") Long postId);

    int insertLike(@Param("postId") Long postId, @Param("userId") Long userId);

    int deleteLike(@Param("postId") Long postId, @Param("userId") Long userId);

    int countLikes(@Param("postId") Long postId);

    int countMyLike(@Param("postId") Long postId, @Param("userId") Long userId);
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 게시글 SQL. 데이터 흐름: Service → XML.
 *
 * [초보자 핵심 개념]
 * 1) Optional : 결과가 없을 수 있음을 타입으로 알린다.
 * 2) 논리 삭제 : 행을 지우지 않고 상태만 바꾼다.
 * ============================================================================
 */
