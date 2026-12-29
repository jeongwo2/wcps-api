/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.mapper.PortalCommentMapper
 * 프로그램 목적: 게시글 댓글·답글 SQL 연결.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 목록 2) 등록·수정 3) 논리 삭제
 * 코딩 순서 : XML → 인터페이스 → PortalCommentService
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
import com.ruda.wcp.module.content.board.model.PortalBoardComment;

@Mapper
public interface PortalCommentMapper {

    List<CamelHashMap> selectComments(@Param("postId") Long postId, @Param("cursor") Long cursor, @Param("limit") int limit);

    int countComments(@Param("postId") Long postId);

    /** 익명 댓글 작성자 ID 를 "처음 댓글을 쓴 순서"로 돌려준다(익명1, 익명2 번호용). */
    List<Long> selectAnonymousAuthorIds(@Param("postId") Long postId);

    Optional<CamelHashMap> selectComment(@Param("commentId") Long commentId);

    int countRecentComments(@Param("userId") Long userId);

    int insertComment(PortalBoardComment comment);

    int updateComment(PortalBoardComment comment);

    int softDeleteComment(@Param("commentId") Long commentId, @Param("userId") Long userId, @Param("loginId") String loginId);
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 댓글 SQL. 데이터 흐름: Service → XML.
 *
 * [초보자 핵심 개념]
 * 1) 커서 조건 : 마지막 ID 보다 큰 행부터 읽는다.
 * 2) 소유자 조건 : UPDATE 에 작성자 ID 를 넣어 남의 댓글 수정을 막는다.
 * ============================================================================
 */
