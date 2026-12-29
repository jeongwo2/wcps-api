package com.ruda.wcp.module.operation.history.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.operation.log.dto.request.LogSearchRequest;
import com.ruda.wcp.module.operation.history.dto.request.AdminHistorySearchRequest;
import com.ruda.wcp.module.operation.history.dto.request.TransferSearchRequest;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.history.mapper.HistoryQueryMapper
 * 프로그램 목적: 이력 조회·기준정보 복원 SQL 연결 (SQL: resources/mapper/operation/history/HistoryQueryMapper.xml)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Mapper
public interface HistoryQueryMapper {

    /**
     * 메소드명 : selectUserHistoryList
     * 하는 일  : User History 목록 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 조회 목록
     * <pre>
     *  [사용처] HistoryService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectUserHistoryList(AdminHistorySearchRequest condition);

    /**
     * 메소드명 : countUserHistoryList
     * 하는 일  : User History 목록 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] HistoryService 에서 호출
     * </pre>
     */
    long countUserHistoryList(AdminHistorySearchRequest condition);

    /**
     * 메소드명 : selectDeptHistoryList
     * 하는 일  : Dept History 목록 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 조회 목록
     * <pre>
     *  [사용처] HistoryService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectDeptHistoryList(AdminHistorySearchRequest condition);

    /**
     * 메소드명 : countDeptHistoryList
     * 하는 일  : Dept History 목록 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] HistoryService 에서 호출
     * </pre>
     */
    long countDeptHistoryList(AdminHistorySearchRequest condition);

    long countPersonnelHistoryList(AdminHistorySearchRequest condition);

    List<CamelHashMap> selectPersonnelHistoryList(AdminHistorySearchRequest condition);

    /**
     * 메소드명 : selectTransferList
     * 하는 일  : Transfer 목록 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 조회 목록
     * <pre>
     *  [사용처] HistoryService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectTransferList(TransferSearchRequest condition);

    /**
     * 메소드명 : countTransferList
     * 하는 일  : Transfer 목록 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] HistoryService 에서 호출
     * </pre>
     */
    long countTransferList(TransferSearchRequest condition);

    /**
     * 메소드명 : selectMasterChangeList
     * 하는 일  : Master Change 목록 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 조회 목록
     * <pre>
     *  [사용처] HistoryService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectMasterChangeList(LogSearchRequest condition);

    /**
     * 메소드명 : countMasterChangeList
     * 하는 일  : Master Change 목록 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] HistoryService 에서 호출
     * </pre>
     */
    long countMasterChangeList(LogSearchRequest condition);

    /**
     * 메소드명 : selectMasterChange
     * 하는 일  : Master Change 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param changeHisId SQL #{changeHisId} 에 바인딩되는 값
     * @return CamelHashMap
     * <pre>
     *  [사용처] HistoryService 에서 호출
     * </pre>
     */
    CamelHashMap selectMasterChange(@Param("changeHisId") Long changeHisId);

    /**
     * 메소드명 : selectCodeForRestore
     * 하는 일  : Code For Restore 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param cmmnCodeId SQL #{cmmnCodeId} 에 바인딩되는 값
     * @return CamelHashMap
     * <pre>
     *  [사용처] HistoryService 에서 호출
     * </pre>
     */
    CamelHashMap selectCodeForRestore(@Param("cmmnCodeId") Long cmmnCodeId);

    /**
     * 메소드명 : countDuplicateCodeValue
     * 하는 일  : Duplicate Code Value 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param codeGrpId SQL #{codeGrpId} 에 바인딩되는 값
     * @param codeVal SQL #{codeVal} 에 바인딩되는 값
     * @param excludeCodeId SQL #{excludeCodeId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] HistoryService 에서 호출
     * </pre>
     */
    int countDuplicateCodeValue(@Param("codeGrpId") Long codeGrpId, @Param("codeVal") String codeVal, @Param("excludeCodeId") Long excludeCodeId);

    /**
     * 메소드명 : restoreCode
     * 하는 일  : restore Code 실행 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param cmmnCodeId SQL #{cmmnCodeId} 에 바인딩되는 값
     * @param codeVal SQL #{codeVal} 에 바인딩되는 값
     * @param codeNm SQL #{codeNm} 에 바인딩되는 값
     * @param sortOrdr SQL #{sortOrdr} 에 바인딩되는 값
     * @param useYn SQL #{useYn} 에 바인딩되는 값
     * @param updatedBy SQL #{updatedBy} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] HistoryService 에서 호출
     * </pre>
     */
    int restoreCode(@Param("cmmnCodeId") Long cmmnCodeId, @Param("codeVal") String codeVal, @Param("codeNm") String codeNm,
            @Param("sortOrdr") Integer sortOrdr, @Param("useYn") String useYn, @Param("updatedBy") String updatedBy);

    int markRestored(@Param("changeHisId") Long changeHisId, @Param("restoredBy") String restoredBy);
}
