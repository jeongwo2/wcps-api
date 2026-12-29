/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.service.PortalBoardService
 * 프로그램 목적: 읽을 수 있는 게시판 탭과 게시판별 작성 정책을 제공한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 탭 목록 2) 작성 정책 3) 읽기 권한 확인(다른 서비스 공용)
 * 코딩 순서 : requireBoard → boards → info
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
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.content.board.BoardErrorCode;
import com.ruda.wcp.module.content.board.PortalBoardCodes;
import com.ruda.wcp.module.content.board.dto.response.PortalBoardInfoResponse;
import com.ruda.wcp.module.content.board.dto.response.PortalBoardResponse;
import com.ruda.wcp.module.content.board.mapper.PortalBoardMapper;
import com.ruda.wcp.module.content.board.mapper.PortalPostMapper;
import com.ruda.wcp.global.security.UserScope;
import com.ruda.wcp.global.security.UserScopeResolver;
import com.ruda.wcp.global.code.CodeItem;
import com.ruda.wcp.global.code.CodeProvider;

import lombok.RequiredArgsConstructor;

@Service // 게시판 정책 조회
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PortalBoardService {

    private final PortalBoardMapper boardMapper;
    private final PortalPostMapper postMapper;
    private final UserScopeResolver userScopeResolver;
    private final CodeProvider codeProvider;

    /**
     * 메소드명 : boards
     * 하는 일  : 내가 읽을 수 있는 게시판 목록(글 수·새 글 수·권한 포함).
     * @return 게시판 탭 목록
     */
    public List<PortalBoardResponse> boards() {
        return boardMapper.selectBoards(userScopeResolver.current(), null).stream().map(PortalBoardResponse::from).toList();
    }

    /**
     * 메소드명 : info
     * 하는 일  : 글쓰기 화면에 필요한 게시판 정책을 돌려준다.
     * @param boardId 게시판 ID
     * @return 정책·말머리·양식·내 임시저장 수
     * @throws BusinessException 읽을 수 없는 게시판(404)
     */
    public PortalBoardInfoResponse info(Long boardId) {
        UserScope scope = userScopeResolver.current();
        CamelHashMap board = requireBoard(scope, boardId);
        return new PortalBoardInfoResponse(boardId, board.getString("boardNm"), board.getString("boardDesc"),
                board.getString("scopeTypeCode"), yes(board, "writeYn"), yes(board, "commentYn"), yes(board, "approvalYn"),
                yes(board, "atchUseYn"), yes(board, "anonYn"), yes(board, "secretAllowYn"), yes(board, "categoryReqYn"),
                categories(board), board.getString("tplTitle"), board.getString("tplBody"), PortalBoardCodes.ATTACH_MAX,
                postMapper.countDrafts(boardId, scope.userId()));
    }

    /** 읽을 수 있는 게시판 1건. 없거나 권한이 없으면 존재를 알리지 않고 404. */
    CamelHashMap requireBoard(UserScope scope, Long boardId) {
        return boardMapper.selectBoards(scope, boardId).stream().findFirst()
                .orElseThrow(() -> new BusinessException(BoardErrorCode.BOARD_NOT_FOUND));
    }

    /** 게시판에 말머리 코드그룹이 있으면 그 코드명 목록. */
    List<String> categories(CamelHashMap board) {
        String groupCode = board.getString("categoryGrpCode");
        if (groupCode == null) {
            return List.of();
        }
        return codeProvider.getCodes(groupCode).stream().map(CodeItem::name).toList();
    }

    private static boolean yes(CamelHashMap row, String key) {
        return "Y".equals(row.getString(key));
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 정책 조회. 데이터 흐름: UserScope → Mapper → DTO.
 *
 * [초보자 핵심 개념]
 * 1) 404 숨김 : 권한이 없으면 "없음"으로 응답해 존재를 알리지 않는다.
 * 2) 공통코드 : 말머리 목록은 코드 테이블에서 가져온다.
 * ============================================================================
 */
