package com.ruda.wcp.module.master.partner.mapper;

import java.time.LocalDateTime;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.master.partner.dto.PartnerRequests.Search;

/*
 * 거래처 SQL 인터페이스. 메서드 이름이 resources/mapper/master/partner/PartnerMapper.xml 의 id 와 같다.
 * 변경이력(데이터) 기록은 공통 HistoryRecorder 가 맡는다.
 * 2026.12.29 포털 요청 조회·잠금·결재선 확인 메서드 추가
 */
@Mapper
public interface PartnerMapper {
    int countPermission(@Param("loginId") String loginId, @Param("menuId") long menuId, @Param("action") String action);
    long selectCount(@Param("q") Search query);
    List<CamelHashMap> selectList(@Param("q") Search query);
    List<CamelHashMap> selectForExport(@Param("q") Search query, @Param("limit") int limit);
    CamelHashMap selectById(@Param("id") Long id);
    CamelHashMap selectByBizRegNo(@Param("number") String number, @Param("exclude") Long exclude);
    List<CamelHashMap> selectContacts(@Param("id") Long id);
    int insert(CamelHashMap value);
    int updateCode(@Param("id") Long id, @Param("code") String code);
    int update(@Param("v") CamelHashMap value, @Param("expected") LocalDateTime expected);
    int updateUse(@Param("v") CamelHashMap value, @Param("expected") LocalDateTime expected);
    int insertContact(CamelHashMap value);
    int updateContact(CamelHashMap value);
    int disableContacts(@Param("id") Long id, @Param("keep") List<Long> keep, @Param("actor") String actor);
    int countRequestDocument(@Param("docId") Long docId, @Param("actor") String actor);
    // 결재 요청 상신 검사
    CamelHashMap selectRequestForm();
    Long lockRequestForm();
    List<CamelHashMap> selectRequestLine(@Param("docId") Long docId);
    long countPending(@Param("number") String number, @Param("partnerId") Long partnerId);
    // 내 요청 조회(본인이 기안한 문서만)
    long countMine(@Param("userId") Long userId, @Param("status") String status);
    List<CamelHashMap> selectMine(@Param("userId") Long userId, @Param("status") String status,
            @Param("size") int size, @Param("offset") long offset);
    CamelHashMap selectMyRequest(@Param("userId") Long userId, @Param("id") Long id);
    CamelHashMap selectMyRequestByDocument(@Param("userId") Long userId, @Param("docId") Long docId);
    String selectRejection(@Param("docId") Long docId);
    // 요청 저장·반영
    int insertRequest(CamelHashMap value);
    int updateRequestNumber(@Param("id") Long id, @Param("number") String number);
    CamelHashMap lockRequest(@Param("id") Long id, @Param("docId") Long docId);
    int completeRequest(@Param("id") Long id, @Param("docId") Long docId, @Param("partnerId") Long partnerId,
            @Param("status") String status, @Param("actor") String actor);
}

/*
 * [코드 리뷰] 값은 XML 에서 모두 #{} 로 바인딩한다. 본인 소유·버전 조건은 SQL 에서 확인한다.
 * [초보자 핵심 개념] 1) @Mapper: 구현 클래스를 MyBatis 가 대신 만든다. 2) @Param: XML 에서 #{이름} 으로 꺼내 쓸 이름.
 */
