/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.service.PortalPostSaveService
 * 프로그램 목적: 게시글 등록·임시저장·수정·삭제 업무 규칙.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 권한·정책 확인 2) 상태 결정(임시/승인대기/게시) 3) 첨부 연결
 * 코딩 순서 : save → check… → write → delete
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    게시판·공지 포털 설계 구현
 * ============================================================================
 */
package com.ruda.wcp.module.content.board.service;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.api.SaveResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.content.attachment.service.AttachmentService;
import com.ruda.wcp.module.content.board.BoardErrorCode;
import com.ruda.wcp.module.content.board.PortalBoardCodes;
import com.ruda.wcp.module.content.board.dto.request.PortalPostRequest;
import com.ruda.wcp.module.content.board.mapper.PortalPostMapper;
import com.ruda.wcp.module.content.board.model.PortalBoardPost;
import com.ruda.wcp.global.security.UserScope;
import com.ruda.wcp.global.security.UserScopeResolver;

import lombok.RequiredArgsConstructor;

@Service // 게시글 저장
@RequiredArgsConstructor
@Transactional // 저장·첨부 연결이 함께 성공하거나 함께 취소된다
public class PortalPostSaveService {

    private final PortalPostMapper postMapper;
    private final PortalPostReader reader;
    private final PortalBoardService boardService;
    private final AttachmentService attachmentService;
    private final UserScopeResolver userScopeResolver;

    /**
     * 메소드명 : save
     * 하는 일  : [3 단계] 등록(postId 없음) 또는 수정.
     * @param postId  수정할 글 (등록이면 null)
     * @param request 입력값
     * @return 글 ID 와 버전
     * @throws BusinessException 권한·정책·상태·버전 오류
     * <pre>
     *  [사용처] PortalBoardController, PortalPostController
     * </pre>
     */
    public SaveResponse save(Long postId, PortalPostRequest request) {
        UserScope scope = userScopeResolver.current();
        // 1) 수정이면 내 글인지 먼저 확인한다
        CamelHashMap current = postId == null ? null : requireOwnPost(postId, scope);
        // 2) 게시판 쓰기 권한
        Long boardId = request.boardId() != null || current == null ? request.boardId() : current.getLong("boardId");
        if (boardId == null) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        CamelHashMap board = boardService.requireBoard(scope, boardId);
        require("Y".equals(board.getString("writeYn")), BoardErrorCode.WRITE_DENIED);
        // 3) 입력값을 모델로 옮기고 정책을 확인한다
        PortalBoardPost post = request.toModel();
        post.setBoardId(boardId);
        post.setAuthorId(scope.userId()); // 작성자는 요청이 아니라 로그인 사용자
        keepCurrentValues(post, request, current);
        checkPolicy(post, request, board);
        applyDepartment(post, request, current, board, scope);
        post.setStatusCode(decideStatus(request, current, board));
        checkLimits(post, current, scope);
        // 4) 저장하고 첨부를 연결한다
        Long savedId = current == null ? insert(post, scope) : update(postId, post, request, scope);
        linkFiles(savedId, request, current, board, scope);
        return new SaveResponse(savedId, reader.requireReadable(savedId, scope).getLocalDateTime("updatedAt"));
    }

    /**
     * 메소드명 : delete
     * 하는 일  : 본인 글을 논리 삭제한다(관리자가 복구할 수 있다).
     * @param postId  게시글 ID
     * @param version 조회한 updatedAt (선택)
     */
    public void delete(Long postId, LocalDateTime version) {
        UserScope scope = userScopeResolver.current();
        CamelHashMap current = requireOwnPost(postId, scope);
        require(version == null || version.equals(current.getLocalDateTime("updatedAt")), BoardErrorCode.VERSION_CONFLICT);
        require(postMapper.softDeletePost(postId, scope.userId(), scope.loginId()) > 0, BoardErrorCode.STATE_INVALID);
    }

    /** 남의 글은 403, 관리자가 숨긴 글은 수정·삭제 불가. */
    private CamelHashMap requireOwnPost(Long postId, UserScope scope) {
        CamelHashMap row = reader.requireReadable(postId, scope);
        require(scope.userId().equals(row.getLong("authorId")), CommonErrorCode.FORBIDDEN);
        require(!PortalBoardCodes.STATUS_BLIND.equals(row.getString("postStatusCode")), BoardErrorCode.STATE_INVALID);
        return row;
    }

    /** 수정 요청에서 생략한 값은 기존 값을 유지한다. 익명 여부는 등록 뒤 바꿀 수 없다. */
    private void keepCurrentValues(PortalBoardPost post, PortalPostRequest request, CamelHashMap current) {
        if (current == null) {
            return;
        }
        post.setAnonYn(current.getString("anonYn"));
        if (request.secretYn() == null) {
            post.setSecretYn(current.getString("secretYn"));
        }
        if (request.commentYn() == null) {
            post.setCommentYn(current.getString("commentYn"));
        }
        if (request.categoryName() == null) {
            post.setCategoryName(current.getString("catNm"));
        }
        if (request.fileGrpId() == null) {
            post.setFileGrpId(current.getLong("fileGrpId"));
        }
    }

    private void checkPolicy(PortalBoardPost post, PortalPostRequest request, CamelHashMap board) {
        require(!"Y".equals(post.getAnonYn()) || "Y".equals(board.getString("anonYn")), BoardErrorCode.POLICY_VIOLATION);
        require(!"Y".equals(post.getSecretYn()) || "Y".equals(board.getString("secretAllowYn")), BoardErrorCode.POLICY_VIOLATION);
        String category = post.getCategoryName();
        boolean knownCategory = category == null || board.getString("categoryGrpCode") == null
                || boardService.categories(board).contains(category);
        require(knownCategory, BoardErrorCode.CATEGORY_INVALID);
        if (request.isDraft()) {
            return; // 임시저장은 제목만 있으면 된다
        }
        require(!post.getBody().isEmpty(), BoardErrorCode.BODY_REQUIRED);
        require(category != null || !"Y".equals(board.getString("categoryReqYn")), BoardErrorCode.CATEGORY_INVALID);
    }

    /** 부서 게시판의 게시부서는 반드시 내 소속이어야 한다. */
    private void applyDepartment(PortalBoardPost post, PortalPostRequest request, CamelHashMap current, CamelHashMap board,
            UserScope scope) {
        if (!PortalBoardCodes.SCOPE_DEPT.equals(board.getString("scopeTypeCode"))) {
            post.setScopeCode("ALL");
            return;
        }
        Long deptId = request.deptId();
        if (deptId == null) {
            deptId = current != null && current.getLong("targetDeptId") != null
                    ? current.getLong("targetDeptId") : scope.deptIds().get(0);
        }
        require(scope.deptIds().contains(deptId) && deptId > 0, BoardErrorCode.DEPT_INVALID);
        post.setScopeCode(PortalBoardCodes.SCOPE_DEPT);
        post.setTargetDeptId(deptId);
    }

    private String decideStatus(PortalPostRequest request, CamelHashMap current, CamelHashMap board) {
        if (request.isDraft()) {
            boolean alreadyPublished = current != null && !isDraft(current);
            require(!alreadyPublished, BoardErrorCode.STATE_INVALID);
            return PortalBoardCodes.STATUS_DRAFT;
        }
        // 승인 게시판은 새 글도, 게시된 글의 수정도 다시 승인을 받는다
        return "Y".equals(board.getString("approvalYn")) ? PortalBoardCodes.STATUS_PENDING : PortalBoardCodes.STATUS_NORMAL;
    }

    /** 새 임시저장은 개수 상한, 새 게시는 도배 방지 상한을 확인한다. */
    private void checkLimits(PortalBoardPost post, CamelHashMap current, UserScope scope) {
        boolean draft = PortalBoardCodes.STATUS_DRAFT.equals(post.getStatusCode());
        if (draft && current == null) {
            require(postMapper.countDrafts(post.getBoardId(), scope.userId()) < PortalBoardCodes.DRAFT_LIMIT,
                    BoardErrorCode.DRAFT_LIMIT);
        }
        if (!draft && (current == null || isDraft(current))) {
            require(postMapper.countRecentPosts(scope.userId()) < PortalBoardCodes.POST_LIMIT_PER_MINUTE,
                    BoardErrorCode.TOO_MANY_REQUESTS);
        }
    }

    private Long insert(PortalBoardPost post, UserScope scope) {
        post.markCreatedBy(scope.loginId());
        require(postMapper.insertPost(post) > 0, CommonErrorCode.INVALID_INPUT);
        return post.getPostId();
    }

    private Long update(Long postId, PortalBoardPost post, PortalPostRequest request, UserScope scope) {
        post.setPostId(postId);
        post.setVersion(request.version());
        post.markUpdatedBy(scope.loginId());
        require(postMapper.updatePost(post) > 0, BoardErrorCode.VERSION_CONFLICT);
        return postId;
    }

    /** 새 첨부 묶음이면 내 업로드인지 확인해 연결하고, fileIds 가 오면 목록에 없는 파일을 뺀다. */
    private void linkFiles(Long postId, PortalPostRequest request, CamelHashMap current, CamelHashMap board, UserScope scope) {
        Long newGroupId = request.fileGrpId();
        Long oldGroupId = current == null ? null : current.getLong("fileGrpId");
        if (newGroupId != null && !newGroupId.equals(oldGroupId)) {
            require("Y".equals(board.getString("atchUseYn")), BoardErrorCode.POLICY_VIOLATION);
            attachmentService.linkToPost(newGroupId, postId, scope.loginId());
        }
        Long groupId = newGroupId != null ? newGroupId : oldGroupId;
        if (groupId != null && request.fileIds() != null) {
            attachmentService.keepOnly(groupId, request.fileIds());
        }
    }

    private static boolean isDraft(CamelHashMap row) {
        return PortalBoardCodes.STATUS_DRAFT.equals(row.getString("postStatusCode"));
    }

    private static void require(boolean condition, com.ruda.wcp.global.exception.ErrorCode errorCode) {
        if (!condition) {
            throw new BusinessException(errorCode);
        }
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 저장 규칙. 데이터 흐름: 요청 → 권한·정책 → INSERT/UPDATE → 첨부 연결. TODO:[개선안] 작성·수정 감사 이력, 30일 지난 임시저장 정리 배치.
 *
 * [초보자 핵심 개념]
 * 1) require 메서드 : 조건이 거짓이면 바로 예외를 던져 중첩 if 를 줄인다.
 * 2) @Transactional : 중간에 실패하면 앞의 저장도 취소된다.
 * ============================================================================
 */
