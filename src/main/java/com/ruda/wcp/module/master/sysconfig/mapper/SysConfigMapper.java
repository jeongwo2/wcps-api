package com.ruda.wcp.module.master.sysconfig.mapper;

import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.module.master.sysconfig.dto.request.SysConfigSearchRequest;
import com.ruda.wcp.module.master.sysconfig.model.SysConfig;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.sysconfig.mapper.SysConfigMapper
 * 프로그램 목적: 환경설정 SQL 연결 (SQL: resources/mapper/master/sysconfig/SysConfigMapper.xml)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Mapper
public interface SysConfigMapper {

    /**
     * 메소드명 : selectConfigList
     * 하는 일  : Config 목록 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 조회 목록
     * <pre>
     *  [사용처] SysConfigService 에서 호출
     * </pre>
     */
    List<SysConfig> selectConfigList(@Param("c") SysConfigSearchRequest condition, @Param("sysId") Long sysId);

    /**
     * 메소드명 : countConfigList
     * 하는 일  : Config 목록 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] SysConfigService 에서 호출
     * </pre>
     */
    long countConfigList(@Param("c") SysConfigSearchRequest condition, @Param("sysId") Long sysId);

    /**
     * 메소드명 : selectConfig
     * 하는 일  : Config 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param configId SQL #{configId} 에 바인딩되는 값
     * @return 조회 결과(없으면 빈 Optional)
     * <pre>
     *  [사용처] SysConfigService 에서 호출
     * </pre>
     */
    Optional<SysConfig> selectConfig(@Param("configId") Long configId, @Param("sysId") Long sysId);

    Optional<SysConfig> lockConfig(@Param("configId") Long configId, @Param("sysId") Long sysId);

    /**
     * 메소드명 : countConfigByKey
     * 하는 일  : Config By Key 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param configKey SQL #{configKey} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] SysConfigService 에서 호출
     * </pre>
     */
    int countConfigByKey(@Param("configKey") String configKey, @Param("sysId") Long sysId);

    /**
     * 메소드명 : insertConfig
     * 하는 일  : Config 등록 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param config SQL 바인딩 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] SysConfigService 에서 호출
     * </pre>
     */
    int insertConfig(SysConfig config);

    /**
     * 메소드명 : updateConfig
     * 하는 일  : Config 수정 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param config SQL 바인딩 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] SysConfigService 에서 호출
     * </pre>
     */
    int updateConfig(SysConfig config);

    /**
     * 메소드명 : deleteConfig
     * 하는 일  : Config 삭제 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param configId SQL #{configId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] SysConfigService 에서 호출
     * </pre>
     */
    int deleteConfig(@Param("configId") Long configId);
}
