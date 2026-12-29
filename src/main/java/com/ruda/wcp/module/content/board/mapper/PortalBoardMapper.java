/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.mapper.PortalBoardMapper
 * 프로그램 목적: 읽을 수 있는 게시판과 작성 정책을 조회한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 게시판 탭 2) 단건 정책
 * 코딩 순서 : XML → 인터페이스 → PortalBoardService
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
import com.ruda.wcp.global.security.UserScope;

@Mapper
public interface PortalBoardMapper {

    /** 읽기 권한이 있는 게시판. boardId 가 null 이면 전체. */
    List<CamelHashMap> selectBoards(@Param("scope") UserScope scope, @Param("boardId") Long boardId);
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 게시판 조회. 데이터 흐름: UserScope → SQL.
 *
 * [초보자 핵심 개념]
 * 1) @Param : XML 에서 쓰는 파라미터 이름.
 * 2) 권한 조건 : 화면이 아니라 SQL 에서 걸러야 안전하다.
 * ============================================================================
 */
