/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.service.PortalCommentService
 * 프로그램 목적: 댓글·답글 조회·등록·수정·삭제 규칙.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 커서 목록(익명 번호) 2) 답글 1단계·도배 방지 3) 본인만 수정·삭제
 * 코딩 순서 : list → add → update → delete
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    게시판·공지 포털 설계 구현
 * ============================================================================
 */
package com.ruda.wcp.module.content.board.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.exception.ErrorCode;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.MaskingUtils;
import com.ruda.wcp.module.content.board.BoardErrorCode;
import com.ruda.wcp.module.content.board.PortalBoardCodes;
import com.ruda.wcp.module.content.board.dto.request.PortalCommentRequest;
import com.ruda.wcp.module.content.board.dto.response.PortalCommentPageResponse;
import com.ruda.wcp.module.content.board.dto.response.PortalCommentResponse;
import com.ruda.wcp.module.content.board.mapper.PortalCommentMapper;
import com.ruda.wcp.module.content.board.model.PortalBoardComment;
import com.ruda.wcp.global.security.UserScope;
import com.ruda.wcp.global.security.UserScopeResolver;

import lombok.RequiredArgsConstructor;

@Service // 댓글
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PortalCommentService {

    private static final String REMOVED_TEXT = "삭제된 댓글입니다.";
    private static final String HIDDEN_TEXT = "관리자에 의해 숨김 처리된 댓글입니다.";

    private final PortalCommentMapper commentMapper;
    private final PortalPostReader reader;
    private final PortalBoardService boardService;
    private final UserScopeResolver userScopeResolver;

    /**
     * 메소드명 : list
     * 하는 일  : cursor 다음 댓글을 size 건 읽는다.
     * @param postId 게시글 ID
     * @param cursor 마지막으로 받은 댓글 ID (처음이면 null)
     * @param size   최대 100
     * @return 목록·다음 커서·전체 수
     */
    public PortalCommentPageResponse list(Long postId, Long cursor, int size) {
        UserScope scope = userScopeResolver.current();
        CamelHashMap post = reader.requireReadable(postId, scope);
        // 1건을 더 읽어 "다음이 있는지" 확인한다
        List<PortalCommentResponse> rows = commentsOf(post, scope, cursor, size + 1);
        boolean hasNext = rows.size() > size;
        List<PortalCommentResponse> page = hasNext ? rows.subList(0, size) : rows;
        Long nextCursor = hasNext ? page.get(page.size() - 1).id() : null;
        return new PortalCommentPageResponse(page, nextCursor, commentMapper.countComments(postId));
    }

    /**
     * 메소드명 : add
     * 하는 일  : [3 단계] 댓글 또는 답글 등록.
     * @param postId  게시글 ID
     * @param request 내용·부모 댓글·익명
     * @return 생성된 댓글 ID
     */
    @Transactional
    public Long add(Long postId, PortalCommentRequest request) {
        UserScope scope = userScopeResolver.current();
        CamelHashMap post = reader.requireReadable(postId, scope);
        CamelHashMap board = boardService.requireBoard(scope, post.getLong("boardId"));
        boolean open = PortalBoardCodes.STATUS_NORMAL.equals(post.getString("postStatusCode"))
                && "Y".equals(post.getString("commentYn")) && "Y".equals(board.getString("commentYn"));
        require(open, BoardErrorCode.COMMENT_DENIED);
        checkParent(postId, request.parentCommentId());
        require(commentMapper.countRecentComments(scope.userId()) < PortalBoardCodes.COMMENT_LIMIT_PER_10_SECONDS,
                BoardErrorCode.TOO_MANY_REQUESTS);

        PortalBoardComment comment = new PortalBoardComment();
        comment.setPostId(postId);
        comment.setAuthorId(scope.userId());
        comment.setParentCommentId(request.parentCommentId());
        comment.setAnonYn(anonymousYn(request, post, board, scope));
        comment.setBody(request.body().trim());
        comment.markCreatedBy(scope.loginId());
        commentMapper.insertComment(comment);
        return comment.getCommentId();
    }

    /** 본인 댓글 수정. version 이 오면 그 사이 다른 수정이 없었는지 확인한다. */
    @Transactional
    public void update(Long commentId, PortalCommentRequest request) {
        UserScope scope = userScopeResolver.current();
        CamelHashMap current = requireOwnComment(commentId, scope);
        require(!"Y".equals(current.getString("hideYn")), BoardErrorCode.STATE_INVALID);
        require(request.version() == null || request.version().equals(current.getLocalDateTime("updatedAt")),
                BoardErrorCode.VERSION_CONFLICT);
        PortalBoardComment comment = new PortalBoardComment();
        comment.setCommentId(commentId);
        comment.setAuthorId(scope.userId());
        comment.setBody(request.body().trim());
        comment.markUpdatedBy(scope.loginId());
        require(commentMapper.updateComment(comment) > 0, BoardErrorCode.COMMENT_NOT_FOUND);
    }

    /**
     * 메소드명 : delete
     * 하는 일  : 본인 댓글을 논리 삭제한다. 답글이 있으면 "삭제된 댓글" 자리가 남는다.
     * @param commentId 댓글 ID
     * @param postId    기존 경로(/posts/{id}/comments/{commentId})의 글 ID, 없으면 null
     */
    @Transactional
    public void delete(Long commentId, Long postId) {
        UserScope scope = userScopeResolver.current();
        CamelHashMap current = requireOwnComment(commentId, scope);
        require(postId == null || postId.equals(current.getLong("postId")), BoardErrorCode.COMMENT_NOT_FOUND);
        require(commentMapper.softDeleteComment(commentId, scope.userId(), scope.loginId()) > 0,
                BoardErrorCode.COMMENT_NOT_FOUND);
    }

    /** 이미 노출 확인을 마친 글의 댓글을 화면 모양으로 바꾼다. */
    List<PortalCommentResponse> commentsOf(CamelHashMap post, UserScope scope, Long cursor, int limit) {
        Long postId = post.getLong("postId");
        List<Long> anonymousAuthors = commentMapper.selectAnonymousAuthorIds(postId);
        return commentMapper.selectComments(postId, cursor, limit).stream()
                .map(row -> toResponse(row, post, anonymousAuthors, scope))
                .toList();
    }

    private PortalCommentResponse toResponse(CamelHashMap row, CamelHashMap post, List<Long> anonymousAuthors, UserScope scope) {
        boolean mine = scope.userId().equals(row.getLong("authorId"));
        boolean deleted = !"Y".equals(row.getString("useYn"));
        boolean hidden = "Y".equals(row.getString("hideYn")) && !mine;
        String body = deleted ? REMOVED_TEXT : hidden ? HIDDEN_TEXT : row.getString("body");
        String authorName = deleted || hidden ? "" : authorName(row, post, anonymousAuthors);
        return new PortalCommentResponse(row.getLong("commentId"), row.getLong("parentCommentId"), authorName,
                mine && !deleted, deleted || hidden, body, row.getLocalDateTime("createdAt"), row.getLocalDateTime("updatedAt"));
    }

    /** 익명 글의 작성자는 '글쓴이', 다른 익명 댓글은 처음 쓴 순서대로 익명1, 익명2. */
    private String authorName(CamelHashMap row, CamelHashMap post, List<Long> anonymousAuthors) {
        if (!"Y".equals(row.getString("anonYn"))) {
            return MaskingUtils.maskName(row.getString("authorName"));
        }
        Long authorId = row.getLong("authorId");
        if ("Y".equals(post.getString("anonYn")) && authorId.equals(post.getLong("authorId"))) {
            return "글쓴이";
        }
        return "익명" + (anonymousAuthors.indexOf(authorId) + 1);
    }

    private String anonymousYn(PortalCommentRequest request, CamelHashMap post, CamelHashMap board, UserScope scope) {
        // [주의] 익명 글의 글쓴이가 실명 댓글을 달면 신원이 드러나므로 익명으로 고정한다
        if ("Y".equals(post.getString("anonYn")) && scope.userId().equals(post.getLong("authorId"))) {
            return "Y";
        }
        boolean requested = "Y".equals(request.anonymousYn());
        require(!requested || "Y".equals(board.getString("anonYn")), BoardErrorCode.POLICY_VIOLATION);
        return requested ? "Y" : "N";
    }

    /** 답글은 같은 글의 1단계 댓글에만 달 수 있다. */
    private void checkParent(Long postId, Long parentCommentId) {
        if (parentCommentId == null) {
            return;
        }
        CamelHashMap parent = commentMapper.selectComment(parentCommentId)
                .orElseThrow(() -> new BusinessException(BoardErrorCode.COMMENT_NOT_FOUND));
        require(postId.equals(parent.getLong("postId")), BoardErrorCode.COMMENT_NOT_FOUND);
        require(parent.getLong("parentCommentId") == null, BoardErrorCode.REPLY_DEPTH);
    }

    private CamelHashMap requireOwnComment(Long commentId, UserScope scope) {
        CamelHashMap comment = commentMapper.selectComment(commentId)
                .orElseThrow(() -> new BusinessException(BoardErrorCode.COMMENT_NOT_FOUND));
        reader.requireReadable(comment.getLong("postId"), scope); // 볼 수 없는 글의 댓글은 다룰 수 없다
        require(scope.userId().equals(comment.getLong("authorId")), CommonErrorCode.FORBIDDEN);
        return comment;
    }

    private static void require(boolean condition, ErrorCode errorCode) {
        if (!condition) {
            throw new BusinessException(errorCode);
        }
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 댓글 규칙. 데이터 흐름: 노출 확인 → 댓글 SQL → 가공. TODO:[개선안] 댓글·답글 웹 알림(tb_notif) 연동.
 *
 * [초보자 핵심 개념]
 * 1) 커서 페이징 : size+1 건을 읽어 다음 존재 여부를 안다.
 * 2) indexOf : 목록에서의 순서를 익명 번호로 쓴다.
 * ============================================================================
 */
