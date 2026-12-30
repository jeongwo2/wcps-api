package com.ruda.wcp.module.portal.info.mapper;

import java.time.LocalDateTime;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.openapi.InfoCollector.Snapshot;

/** 오늘의 정보 원천·저장값. SQL 은 resources/mapper/portal/info/InfoMapper.xml */
@Mapper // MyBatis Mapper 인터페이스 등록
public interface InfoMapper {

    /** use_yn='Y' 인 카드 코드 */
    List<String> selectActiveCodes();

    /** 사용 중인 원천마다 최신 저장값 1건(값이 없어도 원천은 나온다). */
    List<CamelHashMap> selectLatestCards();

    /** 수집 시각은 DB 시간대와 무관하게 서버의 한국 시각을 넘긴다(DB 가 UTC 면 NOW() 값은 모두 지연으로 보인다). */
    void upsertSnapshot(@Param("s") Snapshot snapshot, @Param("collectedAt") LocalDateTime collectedAt);

    void updateSourceResult(@Param("infoCode") String infoCode, @Param("success") boolean success);
}
