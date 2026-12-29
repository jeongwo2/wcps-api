/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.attachment.mapper.AttachmentMapper
 * 프로그램 목적: 첨부 묶음(tb_file_grp)과 파일(tb_file) SQL 연결.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 업로드 2) 연결 3) 다운로드 판정
 * 코딩 순서 : XML → 인터페이스 → Service
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    게시판·공지 포털 설계 구현
 * ============================================================================
 */
package com.ruda.wcp.module.content.attachment.mapper;

import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;

@Mapper
public interface AttachmentMapper {

    /** row 에 refType·refId·createdBy 를 넣으면 생성 PK 가 fileGrpId 로 채워진다. */
    int insertGroup(CamelHashMap row);

    Optional<CamelHashMap> selectGroup(@Param("fileGrpId") Long fileGrpId);

    int linkGroup(@Param("fileGrpId") Long fileGrpId, @Param("refType") String refType, @Param("refId") String refId);

    /** row 값으로 파일 등록. 생성 PK 는 fileId. */
    int insertFile(CamelHashMap row);

    List<CamelHashMap> selectFiles(@Param("fileGrpId") Long fileGrpId);

    Optional<CamelHashMap> selectFile(@Param("fileId") Long fileId);

    int softDeleteFilesExcept(@Param("fileGrpId") Long fileGrpId, @Param("keepIds") List<Long> keepIds);

    int increaseDownloadCount(@Param("fileId") Long fileId);

    List<Long> selectNoticeIds(@Param("fileGrpId") Long fileGrpId);

    List<Long> selectPostIds(@Param("fileGrpId") Long fileGrpId);
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 첨부 SQL. 데이터 흐름: Service → XML.
 *
 * [초보자 핵심 개념]
 * 1) useGeneratedKeys : 생성된 PK 를 파라미터 객체에 돌려받는다.
 * 2) 논리 삭제 : del_yn 으로 표시만 한다.
 * ============================================================================
 */
