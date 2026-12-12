package com.ruda.wcp.module.content.board.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.module.content.board.BoardErrorCode;
import com.ruda.wcp.module.content.board.dto.request.BoardPostSearchRequest;
import com.ruda.wcp.module.content.board.dto.request.BoardPostStatusRequest;
import com.ruda.wcp.module.content.board.dto.response.BoardPostResponse;
import com.ruda.wcp.module.content.board.mapper.BoardMapper;
import com.ruda.wcp.shared.auth.AdministratorChecker;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.service.BoardService
 * 프로그램 목적: 게시물 모니터링: 조회, 블라인드·해제, 삭제
 *  - 업무 설명: 관리자 모니터링 화면용이라 게시물 작성·수정 API 는 두지 않는다. 최고관리자만 접근한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BoardService {

    private final BoardMapper boardMapper;
    private final AdministratorChecker administratorChecker;

    /**
     * 메소드명 : getPosts
     * 하는 일  : 게시글 목록을 검색·페이징 조회한다. 관리자만 조회할 수 있다.
     * @param condition 검색 조건·페이지 정보
     * @return 목록과 전체 건수
     * @throws BusinessException COM_403
     * <pre>
     *  [사용처] BoardController.getPosts
     * </pre>
     */
    public PageResponse<BoardPostResponse> getPosts(BoardPostSearchRequest condition) {
        administratorChecker.requireAdministrator();
        return PageResponse.ofLoaded(boardMapper.countPostList(condition), condition,
                () -> boardMapper.selectPostList(condition).stream().map(BoardPostResponse::from).toList());
    }

    /**
     * 메소드명 : updatePostStatus
     * 하는 일  : 게시글 상태(정상·블라인드)를 바꾼다. 대상이 없으면 오류로 처리한다.
     * @param postId 게시글 PK
     * @param request 상태 변경 요청
     * @throws BusinessException POST_NOT_FOUND, COM_403
     * <pre>
     *  [사용처] BoardController.updatePostStatus
     * </pre>
     */
    @Transactional
    public void updatePostStatus(Long postId, BoardPostStatusRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        if (boardMapper.updatePostStatus(postId, request.getPostStatusCode(), loginId) == 0) {
            throw new BusinessException(BoardErrorCode.POST_NOT_FOUND);
        }
        log.info("[게시판] 게시글 상태 변경 완료: postId={}, status={}", postId, request.getPostStatusCode());
    }

    /**
     * 메소드명 : deletePost
     * 하는 일  : 게시글을 삭제한다. 삭제된 행이 없으면 대상이 없는 것으로 본다.
     * @param postId 게시글 PK
     * @throws BusinessException POST_NOT_FOUND, COM_403
     * <pre>
     *  [사용처] BoardController.deletePost
     * </pre>
     */
    @Transactional
    public void deletePost(Long postId) {
        administratorChecker.requireAdministrator();
        if (boardMapper.deletePost(postId) == 0) {
            throw new BusinessException(BoardErrorCode.POST_NOT_FOUND);
        }
        log.info("[게시판] 게시글 삭제 완료: postId={}", postId);
    }
}

/* ============================================================================
 * [코드 리뷰] 게시물 모니터링 서비스. 데이터 흐름: 관리자 확인 → 목록 조회 / 블라인드·해제(상태 변경) / 삭제 → 영향 행 0 이면 404.
 * - 작성·수정 API 는 두지 않는다(관리자 모니터링 전용). 사용자 게시판은 PortalBoardService.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 영향 행 수 검사: UPDATE·DELETE 결과가 0 이면 대상이 없는 것이므로 오류로 처리한다.
 * 2) 관리자 전용 서비스: 모든 메서드 첫 줄에서 AdministratorChecker 로 서버 인가를 확인한다(화면 숨김만으로는 부족).
 * ============================================================================
 */
