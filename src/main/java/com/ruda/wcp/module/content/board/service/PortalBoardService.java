package com.ruda.wcp.module.content.board.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.global.response.SaveResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.content.board.BoardErrorCode;
import com.ruda.wcp.module.content.board.dto.request.PortalBoardSearchRequest;
import com.ruda.wcp.module.content.board.dto.request.PortalCommentRequest;
import com.ruda.wcp.module.content.board.dto.request.PortalPostRequest;
import com.ruda.wcp.module.content.board.dto.response.PortalBoardResponse;
import com.ruda.wcp.module.content.board.dto.response.PortalCommentResponse;
import com.ruda.wcp.module.content.board.dto.response.PortalPostResponse;
import com.ruda.wcp.module.content.board.mapper.PortalBoardMapper;
import com.ruda.wcp.module.content.board.model.PortalBoardComment;
import com.ruda.wcp.module.content.board.model.PortalBoardPost;
import com.ruda.wcp.shared.auth.UserIdResolver;
import com.ruda.wcp.shared.auth.CurrentUserProvider;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.service.PortalBoardService
 * 프로그램 목적: 로그인 사용자가 쓰는 게시판(CMN_BRD_POST)의 게시글·댓글 조회와 본인 글·댓글 저장·삭제를 처리한다.
 *  - 업무 설명: 게시글·댓글의 수정·삭제는 작성자 본인만 가능하다. (관리자용 게시판 관리는 BoardService)
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 게시판·게시글 목록 조회  2) 게시글 상세(조회수 증가)·등록·수정·삭제  3) 댓글 등록·삭제
 * 코딩 순서 : ① 로그인 사용자 확인 → ② 대상 조회(없으면 404) → ③ 작성자 본인 검증 → ④ 변경
 *  - 책임      : 사용자 게시판 업무 규칙 (SQL 은 PortalBoardMapper)
 *  - 허용 의존 : global, shared.auth, module.content.board 내부
 *  - 변경 영향 : /api/portal/boards, 게시글·댓글 테이블
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    한 줄 if 를 블록으로 정리하고 주석 표준화 (동작 변경 없음)
 * ============================================================================
 */
@Service // 사용자 게시판 업무 서비스
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본은 조회 전용, 변경 메서드만 @Transactional
public class PortalBoardService {

    private final PortalBoardMapper mapper;
    private final UserIdResolver userIdResolver; // 로그인 사용자 PK 조회(공통)
    private final CurrentUserProvider currentUserProvider;

    // ------------------------------------------------------------------------
    // [조회] 게시판 · 게시글 목록 · 게시글 상세
    // ------------------------------------------------------------------------

    /**
     * 메소드명 : boards
     * 하는 일  : 게시판 목록. 로그인 사용자만 조회할 수 있다.
     * <pre>[사용처] PortalBoardController.boards</pre>
     */
    public List<PortalBoardResponse> boards() {
        currentUser();
        return mapper.listBoards().stream().map(PortalBoardResponse::from).toList();
    }

    /**
     * 메소드명 : posts
     * 하는 일  : 검색 조건으로 게시글 목록을 페이징 조회한다. 각 글에 본인 글 여부를 표시한다.
     * <pre>[사용처] PortalBoardController.posts</pre>
     */
    public PageResponse<PortalPostResponse> posts(PortalBoardSearchRequest condition) {
        Long userId = currentUser();
        long total = mapper.countPosts(condition);
        List<PortalPostResponse> rows = total == 0 ? List.of() : mapper.listPosts(condition).stream()
                .map(row -> PortalPostResponse.from(row, userId, List.of())).toList();
        return PageResponse.of(rows, total, condition);
    }

    /**
     * 메소드명 : post
     * 하는 일  : 게시글 상세를 조회한다. 조회수를 1 올리고 댓글 목록을 함께 반환한다.
     * @throws BusinessException POST_NOT_FOUND 글이 없을 때
     * <pre>[사용처] PortalBoardController.post</pre>
     */
    @Transactional // 조회수 증가(UPDATE)가 있어 조회 전용 트랜잭션을 덮어쓴다
    public PortalPostResponse post(Long id) {
        Long userId = currentUser();
        if (mapper.increaseViews(id) == 0) {
            throw new BusinessException(BoardErrorCode.POST_NOT_FOUND);
        }
        CamelHashMap row = findPost(id);
        List<PortalCommentResponse> comments = mapper.listComments(id).stream()
                .map(comment -> PortalCommentResponse.from(comment, userId)).toList();
        return PortalPostResponse.from(row, userId, comments);
    }

    // ------------------------------------------------------------------------
    // [변경] 게시글 · 댓글 저장과 삭제
    // ------------------------------------------------------------------------

    /**
     * 메소드명 : save
     * 하는 일  : 게시글을 등록(id 가 null)하거나 수정한다. 수정·삭제는 작성자 본인만 가능하다.
     * @throws BusinessException 없는 게시판(400), 글 없음(POST_NOT_FOUND), 작성자 아님(403)
     * <pre>[사용처] PortalBoardController.create, PortalBoardController.update</pre>
     */
    @Transactional
    public SaveResponse save(Long id, PortalPostRequest request) {
        String loginId = currentUserProvider.getLoginId();
        Long userId = userIdResolver.requireUserId(loginId);
        if (mapper.countBoard(request.boardId()) == 0) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        PortalBoardPost post = request.toModel();
        post.setAuthorId(userId); // 작성자는 요청 본문이 아니라 로그인 사용자로 고정한다 (과다 할당 방지)
        if (id == null) {
            post.markCreatedBy(loginId);
            if (mapper.insertPost(post) == 0) {
                throw new BusinessException(CommonErrorCode.INVALID_INPUT);
            }
        } else {
            requireOwner(findPost(id), userId);
            post.setPostId(id);
            post.markUpdatedBy(loginId);
            if (mapper.updatePost(post) == 0) {
                throw new BusinessException(BoardErrorCode.POST_NOT_FOUND);
            }
        }
        return new SaveResponse(post.getPostId(), findPost(post.getPostId()).getLocalDateTime("updatedAt"));
    }

    /**
     * 메소드명 : delete
     * 하는 일  : 작성자 본인이 게시글을 삭제한다.
     * @throws BusinessException POST_NOT_FOUND 글 없음, COM_403 작성자 아님
     * <pre>[사용처] PortalBoardController.delete</pre>
     */
    @Transactional
    public void delete(Long id) {
        Long userId = currentUser();
        requireOwner(findPost(id), userId);
        if (mapper.deletePost(id, userId) == 0) {
            throw new BusinessException(BoardErrorCode.POST_NOT_FOUND);
        }
    }

    /**
     * 메소드명 : addComment
     * 하는 일  : 게시글에 댓글을 등록한다. 작성자는 로그인 사용자로 고정한다.
     * @throws BusinessException POST_NOT_FOUND 글 없음
     * <pre>[사용처] PortalBoardController.comment</pre>
     */
    @Transactional
    public void addComment(Long id, PortalCommentRequest request) {
        String loginId = currentUserProvider.getLoginId();
        Long userId = userIdResolver.requireUserId(loginId);
        findPost(id);
        PortalBoardComment comment = new PortalBoardComment();
        comment.setPostId(id);
        comment.setAuthorId(userId);
        comment.setBody(request.body().trim());
        comment.markCreatedBy(loginId);
        if (mapper.insertComment(comment) == 0) {
            throw new BusinessException(BoardErrorCode.POST_NOT_FOUND);
        }
    }

    /**
     * 메소드명 : deleteComment
     * 하는 일  : 작성자 본인이 댓글을 삭제한다. 글과 댓글이 서로 속해 있는지도 확인한다.
     * @throws BusinessException COM_404 글·댓글 없음, COM_403 작성자 아님
     * <pre>[사용처] PortalBoardController.deleteComment</pre>
     */
    @Transactional
    public void deleteComment(Long id, Long commentId) {
        Long userId = currentUser();
        findPost(id);
        CamelHashMap comment = mapper.findComment(id, commentId)
                .orElseThrow(() -> new BusinessException(CommonErrorCode.NOT_FOUND));
        requireOwner(comment, userId);
        if (mapper.deleteComment(id, commentId, userId) == 0) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND);
        }
    }

    // ------------------------------------------------------------------------
    // [내부] 사용자 확인 · 조회 · 작성자 검증
    // ------------------------------------------------------------------------

    /** 로그인 사용자 PK. */
    private Long currentUser() {
        return userIdResolver.requireUserId(currentUserProvider.getLoginId());
    }


    /** 게시글 1건 조회. 없으면 POST_NOT_FOUND. */
    private CamelHashMap findPost(Long id) {
        return mapper.findPost(id).orElseThrow(() -> new BusinessException(BoardErrorCode.POST_NOT_FOUND));
    }

    /** 글·댓글의 작성자(authorId)가 로그인 사용자와 같지 않으면 403. */
    private void requireOwner(CamelHashMap row, Long userId) {
        if (!userId.equals(row.getLong("authorId"))) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN);
        }
    }
}

/* ============================================================================
 * [코드 리뷰] 사용자 게시판 서비스. 데이터 흐름: Controller → 로그인 사용자 → 대상 조회 → 작성자 검증 → 변경 → 응답.
 * - 보안 관련: 작성자 본인 검증(IDOR 방지)·작성자를 서버에서 고정(과다 할당 방지) → SonarQube·ZAP 점검 대상.
 * - TODO:[개선안] 게시글 상세는 열 때마다 UPDATE 가 일어난다(조회수). 트래픽이 늘면 조회수를 따로 모아 반영한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 소유자 검증(IDOR 방지): 글 번호만 알면 남의 글을 지울 수 있으므로, 서버에서 "내 글인지" 반드시 확인한다.
 * 2) @Transactional 덮어쓰기: 클래스는 조회 전용이지만 데이터를 바꾸는 메서드에는 따로 @Transactional 을 붙여 쓰기를 허용한다.
 * ============================================================================
 */
