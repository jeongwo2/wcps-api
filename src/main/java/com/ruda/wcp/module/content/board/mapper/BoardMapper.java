package com.ruda.wcp.module.content.board.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.content.board.dto.request.BoardPostSearchRequest;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.mapper.BoardMapper
 * 프로그램 목적: 게시물 SQL 연결 (SQL: resources/mapper/content/board/BoardMapper.xml)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Mapper
public interface BoardMapper {

    /**
     * 메소드명 : selectPostList
     * 하는 일  : Post 목록 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 조회 목록
     * <pre>
     *  [사용처] BoardService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectPostList(BoardPostSearchRequest condition);

    /**
     * 메소드명 : countPostList
     * 하는 일  : Post 목록 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] BoardService 에서 호출
     * </pre>
     */
    long countPostList(BoardPostSearchRequest condition);

    /**
     * 메소드명 : updatePostStatus
     * 하는 일  : Post Status 수정 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param postId SQL #{postId} 에 바인딩되는 값
     * @param postStatusCode SQL #{postStatusCode} 에 바인딩되는 값
     * @param updatedBy SQL #{updatedBy} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] BoardService 에서 호출
     * </pre>
     */
    int updatePostStatus(@Param("postId") Long postId, @Param("postStatusCode") String postStatusCode,
            @Param("updatedBy") String updatedBy);

    int deletePost(@Param("postId") Long postId);
}
