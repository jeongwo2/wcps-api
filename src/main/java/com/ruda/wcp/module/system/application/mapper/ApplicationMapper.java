package com.ruda.wcp.module.system.application.mapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.system.application.dto.request.SystemSearchRequest;
import com.ruda.wcp.module.system.application.model.System;

/** 시스템(tb_sys) SQL (resources/mapper/system/application/ApplicationMapper.xml). 조회는 CamelHashMap, 등록·수정은 System 모델. */
@Mapper
public interface ApplicationMapper {

    /** 시스템 목록 (useYn 이 null 이면 전체) - 메뉴관리 시스템 선택 등 단순 목록용. */
    List<CamelHashMap> selectSystemList(@Param("useYn") String useYn);

    /** 시스템 존재 건수 (메뉴관리 등 시스템 하위 업무의 경로 sysId 확인용). */
    int countSystem(@Param("sysId") Long sysId);

    /** 시스템 관리 목록 (키워드·사용여부 + 페이징). */
    List<CamelHashMap> selectSystemPage(SystemSearchRequest request);

    /** 시스템 관리 목록 전체 건수 (페이징 totalCount). */
    long countSystemPage(SystemSearchRequest request);

    /** 엑셀 다운로드용 전체 목록 (페이징 없이 검색 조건만). */
    List<CamelHashMap> selectSystemExportList(SystemSearchRequest request);

    /** 시스템 상세 (감사 정보 포함). */
    Optional<CamelHashMap> selectSystem(@Param("sysId") Long sysId);

    /** 시스템 코드 중복 건수 (수정은 자기 자신 제외). */
    int countSysCode(@Param("sysCode") String sysCode, @Param("excludeSysId") Long excludeSysId);

    /** 운영 기준 현황(보안정책·시스템설정·권한그룹 사용 중 건수) 한 번에 조회. */
    CamelHashMap selectOperationSummary(@Param("sysId") Long sysId);

    /**
     * 메소드명 : insertSystem
     * 하는 일  : System 등록 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param system SQL 바인딩 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] ApplicationService 에서 호출
     * </pre>
     */
    int insertSystem(System system);

    /** version(updated_at)이 일치할 때만 수정. 0 이면 대상 없음 또는 다른 사용자가 먼저 수정. */
    int updateSystem(@Param("sys") System system, @Param("version") LocalDateTime version);
}
