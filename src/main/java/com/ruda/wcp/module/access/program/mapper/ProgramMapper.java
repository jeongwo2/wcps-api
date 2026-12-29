package com.ruda.wcp.module.access.program.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.access.program.dto.request.ProgramSaveRequest;
import com.ruda.wcp.module.access.program.dto.request.ProgramSearchRequest;
import com.ruda.wcp.module.access.program.model.Program;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.program.mapper.ProgramMapper
 * 프로그램 목적: 프로그램·API·권한그룹별 API 호출 허용 SQL 연결 (SQL: resources/mapper/access/program/ProgramMapper.xml)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Mapper
public interface ProgramMapper {

    /**
     * 메소드명 : selectProgramList
     * 하는 일  : Program 목록 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 조회 목록
     * <pre>
     *  [사용처] ProgramService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectProgramList(ProgramSearchRequest condition);

    /**
     * 메소드명 : countProgramList
     * 하는 일  : Program 목록 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] ProgramService 에서 호출
     * </pre>
     */
    long countProgramList(ProgramSearchRequest condition);

    List<CamelHashMap> selectProgramExport(ProgramSearchRequest condition);

    /**
     * 메소드명 : selectProgramSummary
     * 하는 일  : Program Summary 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param progId SQL #{progId} 에 바인딩되는 값
     * @return CamelHashMap
     * <pre>
     *  [사용처] ProgramService 에서 호출
     * </pre>
     */
    CamelHashMap selectProgramSummary(@Param("progId") Long progId);

    List<CamelHashMap> selectApiCatalog(@Param("sysId") Long sysId, @Param("method") String method,
            @Param("path") String path, @Param("unmappedOnly") boolean unmappedOnly);

    String selectRouteOwner(@Param("sysId") Long sysId, @Param("method") String method,
            @Param("path") String path, @Param("excludeId") Long excludeId);

    List<CamelHashMap> selectLinkedMenus(@Param("progId") Long progId);

    CamelHashMap lockProgram(@Param("progId") Long progId);

    int countProgramLinks(@Param("progId") Long progId);

    /**
     * 메소드명 : countProgramByCode
     * 하는 일  : Program By Code 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param progCode SQL #{progCode} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] ProgramService 에서 호출
     * </pre>
     */
    int countProgramByCode(@Param("progCode") String progCode);

    /**
     * 메소드명 : selectMenuIdByCode
     * 하는 일  : Menu Id By Code 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param menuCode SQL #{menuCode} 에 바인딩되는 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] ProgramService 에서 호출
     * </pre>
     */
    Long selectMenuIdByCode(@Param("menuCode") String menuCode);

    /**
     * 메소드명 : insertProgram
     * 하는 일  : Program 등록 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param program SQL 바인딩 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] ProgramService 에서 호출
     * </pre>
     */
    int insertProgram(Program program);

    /**
     * 메소드명 : updateProgram
     * 하는 일  : Program 수정 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param program SQL 바인딩 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] ProgramService 에서 호출
     * </pre>
     */
    int updateProgram(Program program);

    /**
     * 메소드명 : deleteProgram
     * 하는 일  : Program 삭제 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param progId SQL #{progId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] ProgramService 에서 호출
     * </pre>
     */
    int deleteProgram(@Param("progId") Long progId);

    /**
     * 메소드명 : deleteMenuLinks
     * 하는 일  : Menu Links 삭제 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param progId SQL #{progId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] ProgramService 에서 호출
     * </pre>
     */
    int deleteMenuLinks(@Param("progId") Long progId);

    /**
     * 메소드명 : insertMenuLink
     * 하는 일  : Menu Link 등록 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param menuId SQL #{menuId} 에 바인딩되는 값
     * @param progId SQL #{progId} 에 바인딩되는 값
     * @param loginId SQL #{loginId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] ProgramService 에서 호출
     * </pre>
     */
    int insertMenuLink(@Param("menuId") Long menuId, @Param("progId") Long progId, @Param("loginId") String loginId);

    /** 화면들의 API 보안 매핑 조회 */
    List<CamelHashMap> selectApiMappings(@Param("progIds") List<Long> progIds);

    /** 화면의 API 보안 매핑 전체 삭제 */
    int deleteApiMappings(@Param("progId") Long progId);

    /** 화면의 API 보안 매핑 여러 건 등록 */
    int insertApiMappings(@Param("progId") Long progId, @Param("mappings") List<ProgramSaveRequest.ApiMapping> mappings, @Param("loginId") String loginId);

    /**
     * 메소드명 : deleteAuthorLinksByProgram
     * 하는 일  : Author Links By Program 삭제 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param progId SQL #{progId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] ProgramService 에서 호출
     * </pre>
     */
    int deleteAuthorLinksByProgram(@Param("progId") Long progId);

    /**
     * 메소드명 : countAuthorGroup
     * 하는 일  : Author Group 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param authorGrpId SQL #{authorGrpId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] ProgramService 에서 호출
     * </pre>
     */
    int countAuthorGroup(@Param("authorGrpId") Long authorGrpId);

    /**
     * 메소드명 : selectApiPermissions
     * 하는 일  : Api Permissions 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param authorGrpId SQL #{authorGrpId} 에 바인딩되는 값
     * @return 조회 목록
     * <pre>
     *  [사용처] ProgramService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectApiPermissions(@Param("authorGrpId") Long authorGrpId);

    /**
     * 메소드명 : countUsablePrograms
     * 하는 일  : Usable Programs 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param progIds SQL #{progIds} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] ProgramService 에서 호출
     * </pre>
     */
    int countUsablePrograms(@Param("progIds") List<Long> progIds);

    /**
     * 메소드명 : deleteAuthorLinks
     * 하는 일  : Author Links 삭제 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param authorGrpId SQL #{authorGrpId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] ProgramService 에서 호출
     * </pre>
     */
    int deleteAuthorLinks(@Param("authorGrpId") Long authorGrpId);

    /**
     * 메소드명 : insertAuthorLinks
     * 하는 일  : Author Links 등록 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param authorGrpId SQL #{authorGrpId} 에 바인딩되는 값
     * @param permissions SQL #{permissions} 에 바인딩되는 값
     * @param loginId SQL #{loginId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] ProgramService 에서 호출
     * </pre>
     */
    int insertAuthorLinks(@Param("authorGrpId") Long authorGrpId, @Param("permissions") List<ProgramPermission> permissions,
            @Param("loginId") String loginId);

    /** 일괄 저장용 (progId, accessYn) 한 쌍. MyBatis 가 getter 로 읽도록 일반 클래스로 둔다 */
    @lombok.Getter
    @lombok.AllArgsConstructor
    class ProgramPermission {
        private final Long progId;
        private final String accessYn;
    }
}
