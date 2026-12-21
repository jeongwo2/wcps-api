package com.ruda.wcp.module.content.library.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.content.library.dto.request.LibraryFileSearchRequest;
import com.ruda.wcp.module.content.library.model.LibraryFile;
import com.ruda.wcp.module.content.library.model.LibraryGroup;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.library.mapper.LibraryMapper
 * 프로그램 목적: 자료실 파일 SQL 연결 (SQL: resources/mapper/content/library/LibraryMapper.xml)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Mapper
public interface LibraryMapper {

    /**
     * 메소드명 : selectFileList
     * 하는 일  : File 목록 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 조회 목록
     * <pre>
     *  [사용처] LibraryService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectFileList(LibraryFileSearchRequest condition);

    /**
     * 메소드명 : countFileList
     * 하는 일  : File 목록 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] LibraryService 에서 호출
     * </pre>
     */
    long countFileList(LibraryFileSearchRequest condition);

    /**
     * 메소드명 : selectFileSummary
     * 하는 일  : File Summary 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param fileId SQL #{fileId} 에 바인딩되는 값
     * @return CamelHashMap
     * <pre>
     *  [사용처] LibraryService 에서 호출
     * </pre>
     */
    CamelHashMap selectFileSummary(@Param("fileId") Long fileId);

    /**
     * 메소드명 : selectGroupId
     * 하는 일  : Group Id 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param category SQL #{category} 에 바인딩되는 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] LibraryService 에서 호출
     * </pre>
     */
    Long selectGroupId(@Param("category") String category);

    /**
     * 메소드명 : insertGroup
     * 하는 일  : Group 등록 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param group SQL 바인딩 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] LibraryService, UserGroupService 에서 호출
     * </pre>
     */
    int insertGroup(LibraryGroup group);

    /**
     * 메소드명 : countAllowedExtension
     * 하는 일  : Allowed Extension 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param fileExtn SQL #{fileExtn} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] LibraryService 에서 호출
     * </pre>
     */
    int countAllowedExtension(@Param("fileExtn") String fileExtn);

    /**
     * 메소드명 : insertFile
     * 하는 일  : File 등록 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param file SQL 바인딩 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] LibraryService 에서 호출
     * </pre>
     */
    int insertFile(LibraryFile file);

    /**
     * 메소드명 : updateFile
     * 하는 일  : File 수정 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param file SQL 바인딩 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] LibraryService 에서 호출
     * </pre>
     */
    int updateFile(LibraryFile file);

    /**
     * 메소드명 : deleteFile
     * 하는 일  : File 삭제 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param fileId SQL #{fileId} 에 바인딩되는 값
     * @param updatedBy SQL #{updatedBy} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] LibraryService 에서 호출
     * </pre>
     */
    int deleteFile(@Param("fileId") Long fileId, @Param("updatedBy") String updatedBy);

    /**
     * 메소드명 : selectPortalDocs
     * 하는 일  : 사용자 포털 사내 자료실 문서 목록(postId 지정 시 1건)을 조회한다.
     * @param postId 게시물 ID(null 이면 전체)
     * <pre>
     *  [사용처] PortalLibraryService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectPortalDocs(@Param("postId") Long postId, @Param("userId") Long userId);

    CamelHashMap selectPortalDownload(@Param("postId") Long postId, @Param("userId") Long userId);
}
