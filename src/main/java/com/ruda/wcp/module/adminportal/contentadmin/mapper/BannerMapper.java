package com.ruda.wcp.module.adminportal.contentadmin.mapper;

import java.time.LocalDate;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.adminportal.contentadmin.mapper.BannerMapper
 * 프로그램 목적: 배너·팝업 관리(관리자)·노출 조회(사용자) SQL 연결 (SQL: resources/mapper/adminportal/contentadmin/BannerMapper.xml)
 *  - 사용처    : BannerService 만 호출한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Mapper // MyBatis Mapper 인터페이스 등록
public interface BannerMapper {

    /** 관리 목록(삭제 제외). type 은 BANNER·POPUP, 없으면 전체. */
    List<CamelHashMap> selectAdminList(@Param("type") String type);

    /** 오늘 노출 중인 배너·팝업. position 은 없으면 전체. */
    List<CamelHashMap> selectActive(@Param("position") String position, @Param("today") LocalDate today);

    /** 1건. 없으면 null. */
    CamelHashMap selectOne(@Param("bannerId") Long bannerId);

    /** 등록. 키: typeCode, positionCode, title, content, linkUrl, startDate, endDate, sortOrdr, loginId. 생성 PK 는 bannerId 키. */
    int insert(CamelHashMap values);

    /** 수정. 키: bannerId + 위 값. 삭제된 건이면 0. */
    int update(CamelHashMap values);

    /** 논리 삭제. 없으면 0. */
    int disable(@Param("bannerId") Long bannerId, @Param("loginId") String loginId);
}
