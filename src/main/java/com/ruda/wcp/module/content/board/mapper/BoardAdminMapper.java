package com.ruda.wcp.module.content.board.mapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.request.PageCondition;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.content.board.dto.BoardAdminRequests;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.mapper.BoardAdminMapper
 * 프로그램 목적: 게시판 관리(CSM_BRD_MGT) 데이터 접근. 게시판 설정·권한·게시물·댓글 조치 SQL 호출만 한다(업무 판단은 Service).
 * 연결 XML  : resources/mapper/content/board/BoardAdminMapper.xml
 * 주요 기능 : 1) 게시판 설정·권한  2) 게시물·댓글 조회·조치  3) 변경 이력 조회
 * 코딩 순서 : ① 인터페이스 ② BoardAdminMapper.xml 쿼리 ③ Service 호출
 * 변경이력: 2026.12.15  WCPS    최초작성
 * ============================================================================
 */
@Mapper
public interface BoardAdminMapper {

    /** 게시판 목록(정렬순서) 조회 */
    List<CamelHashMap> selectBoardList(@Param("c") BoardAdminRequests.BoardSearch condition);

    /** 게시판 목록 건수 */
    int countBoardList(@Param("c") BoardAdminRequests.BoardSearch condition);

    /** 게시판 상세(글 수·고정 수·운영부서명 포함) */
    Optional<CamelHashMap> selectBoardDetail(@Param("boardId") Long boardId);

    /** 저장 직전 게시판 행 잠금(FOR UPDATE) */
    Optional<CamelHashMap> selectBoardForUpdate(@Param("boardId") Long boardId);

    /** 게시판 코드 중복 건수(사전 확인용) */
    int existsBoardCode(@Param("boardCode") String boardCode);

    /** 등록 직후 코드로 PK 재조회 */
    Long selectBoardIdByCode(@Param("boardCode") String boardCode);

    /** 새 게시판의 정렬순서(맨 뒤) */
    int selectNextSortOrdr();

    /** 게시판 등록 */
    int insertBoard(@Param("p") BoardAdminRequests.BoardSave p, @Param("sortOrdr") int sortOrdr, @Param("actor") String actor);

    /** 게시판 수정 - version(updated_at) 불일치면 0건 */
    int updateBoard(@Param("boardId") Long boardId, @Param("p") BoardAdminRequests.BoardSave p, @Param("version") LocalDateTime version,
            @Param("actor") String actor);

    /** 권한만 바뀔 때 버전(updated_at) 갱신 */
    int touchBoard(@Param("boardId") Long boardId, @Param("version") LocalDateTime version, @Param("actor") String actor);

    /** 게시판 정렬순서 변경 - version 불일치면 0건 */
    int updateBoardSort(@Param("boardId") Long boardId, @Param("sortOrdr") int sortOrdr, @Param("version") LocalDateTime version,
            @Param("actor") String actor);

    /** 게시판 역할별 권한 목록 */
    List<CamelHashMap> selectBoardAuthors(@Param("boardId") Long boardId);

    /** 게시판 권한 전체 삭제(교체 1단계) */
    int deleteBoardAuthors(@Param("boardId") Long boardId);

    /** 게시판 권한 1건 등록(교체 2단계) */
    int insertBoardAuthor(@Param("boardId") Long boardId, @Param("a") BoardAdminRequests.Author author, @Param("actor") String actor);

    /** 사용 중인 이 플랫폼 권한그룹 수(검증용) */
    int countUsableRoles(@Param("ids") List<Long> authorGrpIds);

    /** 삭제 제외 글 수(유형 잠금 판정) */
    int countBoardPosts(@Param("boardId") Long boardId);

    /** 고정된 게시 글 수(고정 상한 판정) */
    int countPinned(@Param("boardId") Long boardId);

    /** 변경 이력 목록(최신순) */
    List<CamelHashMap> selectHistories(@Param("targetCode") String targetCode, @Param("refId") Long refId, @Param("c") PageCondition condition);

    /** 변경 이력 건수 */
    int countHistories(@Param("targetCode") String targetCode, @Param("refId") Long refId);

    /** 게시물 목록(고정글 우선) */
    List<CamelHashMap> selectPostList(@Param("c") BoardAdminRequests.PostSearch c, @Param("raw") String rawStatus,
            @Param("fromUtc") LocalDateTime fromUtc, @Param("toUtc") LocalDateTime toUtc);

    /** 게시물 목록 건수 */
    int countPostList(@Param("c") BoardAdminRequests.PostSearch c, @Param("raw") String rawStatus, @Param("fromUtc") LocalDateTime fromUtc,
            @Param("toUtc") LocalDateTime toUtc);

    /** 엑셀용 게시물 목록(본문 제외, limit 건) */
    List<CamelHashMap> selectPostExport(@Param("c") BoardAdminRequests.PostSearch c, @Param("raw") String rawStatus,
            @Param("fromUtc") LocalDateTime fromUtc, @Param("toUtc") LocalDateTime toUtc, @Param("limit") int limit);

    /** 상태 칩 건수(상태 조건 제외) */
    Optional<CamelHashMap> selectPostSummary(@Param("c") BoardAdminRequests.PostSearch c, @Param("fromUtc") LocalDateTime fromUtc,
            @Param("toUtc") LocalDateTime toUtc);

    /** 게시물 상세 */
    Optional<CamelHashMap> selectPostDetail(@Param("postId") Long postId);

    /** 조치 직전 게시물 행 잠금(FOR UPDATE) */
    Optional<CamelHashMap> selectPostForUpdate(@Param("postId") Long postId);

    /** 게시물 상태 전이 - version 불일치면 0건 */
    int updatePostStatus(@Param("postId") Long postId, @Param("status") String status, @Param("prevStatus") String prevStatus,
            @Param("reason") String reason, @Param("version") LocalDateTime version, @Param("actor") String actor);

    /** 게시물 상단 고정 변경 - version 불일치면 0건 */
    int updatePostPin(@Param("postId") Long postId, @Param("topYn") String topYn, @Param("reason") String reason,
            @Param("version") LocalDateTime version, @Param("actor") String actor);

    /** 댓글 목록(등록순) */
    List<CamelHashMap> selectCommentList(@Param("postId") Long postId, @Param("includeDeleted") boolean includeDeleted,
            @Param("c") PageCondition condition);

    /** 댓글 건수 */
    int countCommentList(@Param("postId") Long postId, @Param("includeDeleted") boolean includeDeleted);

    /** 조치 직전 댓글 행 잠금(FOR UPDATE) */
    Optional<CamelHashMap> selectCommentForUpdate(@Param("commentId") Long commentId);

    /** 댓글 숨김·삭제 상태 변경 - version 불일치면 0건 */
    int updateCommentState(@Param("commentId") Long commentId, @Param("hideYn") String hideYn, @Param("useYn") String useYn,
            @Param("reason") String reason, @Param("version") LocalDateTime version, @Param("actor") String actor);

    /** 작성자 실명 조회(접근 이력 저장 성공 후에만 호출) */
    Optional<CamelHashMap> selectAuthorForUnmask(@Param("postId") Long postId);
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 게시판 관리 SQL 호출 창구. 업무 판단 없이 조회·행 잠금·조건부 UPDATE 만 한다.
 * - 데이터 흐름: Service → Mapper → tb_board / tb_board_author / tb_board_post / tb_board_comment / tb_master_change_his
 * - 개선점: TODO:[개선안] 게시물·댓글 SQL 이 늘면 PostAdminMapper 로 분리한다.
 * [초보자 핵심 개념]
 * 1) 조건부 UPDATE(낙관적 잠금): WHERE updated_at = 읽은 값 이 0건이면 누가 먼저 바꾼 것이다.
 * 2) FOR UPDATE: 행을 읽으면서 잠가 같은 행을 동시에 바꾸지 못하게 한다.
 * ============================================================================
 */
