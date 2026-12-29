package com.ruda.wcp.module.system.position.mapper;

import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.system.position.dto.request.PositionSearchRequest;
import com.ruda.wcp.module.system.position.dto.request.PositionHistorySearchRequest;
import com.ruda.wcp.module.system.position.model.Position;

/**
 * 파일명: PositionMapper
 * 프로그램 목적: 공통코드와 인사 전용 부가정보 SQL 진입점.
 * 주요 기능: 조회·공통코드 저장·시스템 매핑·변경이력. 코딩 순서: 계약 → XML → H2 검증.
 * 변경이력: 2026.11.13 공통코드 연계로 변경.
 */
@Mapper // XML namespace와 메서드 id로 SQL 연결
public interface PositionMapper {
    /** 포털 디렉터리 필터에 유효한 직급·직책의 식별자와 표시명만 제공한다. */
    List<CamelHashMap> selectDirectoryPositions(PositionSearchRequest condition);
    /**
     * 메소드명 : selectPositionPage
     * 하는 일  : Position Page 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 조회 목록
     * <pre>
     *  [사용처] PositionService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectPositionPage(PositionSearchRequest condition);
    /**
     * 메소드명 : selectPositionExportList
     * 하는 일  : Position Export 목록 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 조회 목록
     * <pre>
     *  [사용처] PositionService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectPositionExportList(PositionSearchRequest condition);
    /**
     * 메소드명 : countPositionPage
     * 하는 일  : Position Page 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] PositionService 에서 호출
     * </pre>
     */
    long countPositionPage(PositionSearchRequest condition);
    CamelHashMap selectTypeSummary();
    /**
     * 메소드명 : selectPosition
     * 하는 일  : Position 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param id SQL #{id} 에 바인딩되는 값
     * @return 조회 결과(없으면 빈 Optional)
     * <pre>
     *  [사용처] PositionService 에서 호출
     * </pre>
     */
    Optional<CamelHashMap> selectPosition(@Param("positionId") Long id);
    /**
     * 메소드명 : lockGroup
     * 하는 일  : Group 행 잠금 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param code SQL #{code} 에 바인딩되는 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] PositionService 에서 호출
     * </pre>
     */
    Long lockGroup(@Param("groupCode") String code);
    /**
     * 메소드명 : selectSystems
     * 하는 일  : Systems 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @return 조회 목록
     * <pre>
     *  [사용처] PositionService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectSystems();
    /**
     * 메소드명 : selectMappings
     * 하는 일  : Mappings 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param ids SQL #{ids} 에 바인딩되는 값
     * @return 조회 목록
     * <pre>
     *  [사용처] PositionService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectMappings(@Param("ids") List<Long> ids);
    /**
     * 메소드명 : countDuplicate
     * 하는 일  : Duplicate 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param groupId SQL #{groupId} 에 바인딩되는 값
     * @param code SQL #{code} 에 바인딩되는 값
     * @param name SQL #{name} 에 바인딩되는 값
     * @param excludeId SQL #{excludeId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] PositionService 에서 호출
     * </pre>
     */
    int countDuplicate(@Param("groupId") Long groupId, @Param("code") String code,
            @Param("name") String name, @Param("excludeId") Long excludeId);
    int countChildren(@Param("positionId") Long id);
    int countUserReferences(@Param("type") String type, @Param("code") String code);
    int insertPosition(Position position);
    int updatePosition(Position position);
    int insertMetadata(Position position);
    int updateMetadata(@Param("p") Position position, @Param("version") Long version);
    int deletePosition(@Param("positionId") Long id);
    int deleteMappings(@Param("id") Long id);
    int insertMapping(@Param("id") Long id, @Param("code") String code, @Param("loginId") String loginId);
    int insertHistory(@Param("id") Long id, @Param("type") String type, @Param("code") String code,
            @Param("action") String action, @Param("reason") String reason,
            @Param("before") String before, @Param("after") String after, @Param("loginId") String loginId);
    List<CamelHashMap> selectHistory(@Param("id") Long id, @Param("condition") PositionHistorySearchRequest condition);
    long countHistory(@Param("id") Long id, @Param("condition") PositionHistorySearchRequest condition);
}

/* 코드 리뷰: Service → Mapper → 바인딩 SQL → CamelHashMap → 응답 DTO.
 * 핵심 개념: @Param은 여러 인자의 SQL 이름을 지정한다. 조인 결과를 API에 직접 노출하지 않는다. */
