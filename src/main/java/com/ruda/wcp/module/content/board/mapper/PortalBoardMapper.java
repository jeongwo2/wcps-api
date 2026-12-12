package com.ruda.wcp.module.content.board.mapper;

import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.content.board.dto.request.PortalBoardSearchRequest;
import com.ruda.wcp.module.content.board.model.PortalBoardComment;
import com.ruda.wcp.module.content.board.model.PortalBoardPost;

/** 사용자 게시판 SQL 연결. 조회 결과는 공통 CamelHashMap으로 변환한다. */
@Mapper
public interface PortalBoardMapper {
    /**
     * 메소드명 : listBoards
     * 하는 일  : list Boards 실행 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @return 조회 목록
     * <pre>
     *  [사용처] PortalBoardService 에서 호출
     * </pre>
     */
    List<CamelHashMap> listBoards();
    /**
     * 메소드명 : countBoard
     * 하는 일  : Board 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param boardId SQL #{boardId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] PortalBoardService 에서 호출
     * </pre>
     */
    int countBoard(@Param("boardId") Long boardId);
    /**
     * 메소드명 : countPosts
     * 하는 일  : Posts 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] PortalBoardService 에서 호출
     * </pre>
     */
    long countPosts(PortalBoardSearchRequest condition);
    /**
     * 메소드명 : listPosts
     * 하는 일  : list Posts 실행 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 조회 목록
     * <pre>
     *  [사용처] PortalBoardService 에서 호출
     * </pre>
     */
    List<CamelHashMap> listPosts(PortalBoardSearchRequest condition);
    /**
     * 메소드명 : findPost
     * 하는 일  : Post 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param postId SQL #{postId} 에 바인딩되는 값
     * @return 조회 결과(없으면 빈 Optional)
     * <pre>
     *  [사용처] PortalBoardService 에서 호출
     * </pre>
     */
    Optional<CamelHashMap> findPost(@Param("postId") Long postId);
    /**
     * 메소드명 : increaseViews
     * 하는 일  : Views 증가 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param postId SQL #{postId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] FaqService, PortalBoardService 에서 호출
     * </pre>
     */
    int increaseViews(@Param("postId") Long postId);
    /**
     * 메소드명 : insertPost
     * 하는 일  : Post 등록 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param post SQL 바인딩 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] PortalBoardService 에서 호출
     * </pre>
     */
    int insertPost(PortalBoardPost post);
    /**
     * 메소드명 : updatePost
     * 하는 일  : Post 수정 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param post SQL 바인딩 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] PortalBoardService 에서 호출
     * </pre>
     */
    int updatePost(PortalBoardPost post);
    /**
     * 메소드명 : deletePost
     * 하는 일  : Post 삭제 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param postId SQL #{postId} 에 바인딩되는 값
     * @param authorId SQL #{authorId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] BoardService, PortalBoardService 에서 호출
     * </pre>
     */
    int deletePost(@Param("postId") Long postId, @Param("authorId") Long authorId);
    /**
     * 메소드명 : listComments
     * 하는 일  : list Comments 실행 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param postId SQL #{postId} 에 바인딩되는 값
     * @return 조회 목록
     * <pre>
     *  [사용처] PortalBoardService 에서 호출
     * </pre>
     */
    List<CamelHashMap> listComments(@Param("postId") Long postId);
    /**
     * 메소드명 : findComment
     * 하는 일  : Comment 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param postId SQL #{postId} 에 바인딩되는 값
     * @param commentId SQL #{commentId} 에 바인딩되는 값
     * @return 조회 결과(없으면 빈 Optional)
     * <pre>
     *  [사용처] PortalBoardService 에서 호출
     * </pre>
     */
    Optional<CamelHashMap> findComment(@Param("postId") Long postId, @Param("commentId") Long commentId);
    /**
     * 메소드명 : insertComment
     * 하는 일  : Comment 등록 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param comment SQL 바인딩 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] PortalBoardService 에서 호출
     * </pre>
     */
    int insertComment(PortalBoardComment comment);
    /**
     * 메소드명 : deleteComment
     * 하는 일  : Comment 삭제 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param postId SQL #{postId} 에 바인딩되는 값
     * @param commentId SQL #{commentId} 에 바인딩되는 값
     * @param authorId SQL #{authorId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] PortalBoardService 에서 호출
     * </pre>
     */
    int deleteComment(@Param("postId") Long postId, @Param("commentId") Long commentId, @Param("authorId") Long authorId);
}
