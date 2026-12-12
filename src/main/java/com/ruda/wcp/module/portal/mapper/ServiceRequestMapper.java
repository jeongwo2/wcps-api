package com.ruda.wcp.module.portal.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;

/** 서비스 신청(tb_svc_request) SQL Mapper (SQL: mapper/portal/ServiceRequestMapper.xml). */
@Mapper // MyBatis Mapper 인터페이스 등록
public interface ServiceRequestMapper {

    /** 신청 등록. values 의 svcReqId 에 생성된 PK 가 채워진다. */
    int insert(CamelHashMap values);

    /**
     * 메소드명 : selectMine
     * 하는 일  : Mine 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param requesterId SQL #{requesterId} 에 바인딩되는 값
     * @param status SQL #{status} 에 바인딩되는 값
     * @return 조회 목록
     * <pre>
     *  [사용처] ServiceRequestService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectMine(@Param("requesterId") Long requesterId, @Param("status") String status);

    /** 처리 대상 목록(관리자). status 가 없으면 접수·처리중. */
    List<CamelHashMap> selectOpen(@Param("status") String status);

    /**
     * 메소드명 : lockById
     * 하는 일  : By Id 행 잠금 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param svcReqId SQL #{svcReqId} 에 바인딩되는 값
     * @return CamelHashMap
     * <pre>
     *  [사용처] ServiceRequestService 에서 호출
     * </pre>
     */
    CamelHashMap lockById(@Param("svcReqId") Long svcReqId);

    /**
     * 메소드명 : selectById
     * 하는 일  : By Id 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param svcReqId SQL #{svcReqId} 에 바인딩되는 값
     * @return CamelHashMap
     * <pre>
     *  [사용처] ServiceRequestService 에서 호출
     * </pre>
     */
    CamelHashMap selectById(@Param("svcReqId") Long svcReqId);

    /**
     * 메소드명 : cancel
     * 하는 일  : 취소 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param svcReqId SQL #{svcReqId} 에 바인딩되는 값
     * @param requesterId SQL #{requesterId} 에 바인딩되는 값
     * @param loginId SQL #{loginId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] LeaveService, ServiceRequestService 에서 호출
     * </pre>
     */
    int cancel(@Param("svcReqId") Long svcReqId, @Param("requesterId") Long requesterId, @Param("loginId") String loginId);

    /**
     * 메소드명 : decide
     * 하는 일  : 결재 처리 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param svcReqId SQL #{svcReqId} 에 바인딩되는 값
     * @param status SQL #{status} 에 바인딩되는 값
     * @param comment SQL #{comment} 에 바인딩되는 값
     * @param loginId SQL #{loginId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] LeaveService, ServiceRequestService 에서 호출
     * </pre>
     */
    int decide(@Param("svcReqId") Long svcReqId, @Param("status") String status, @Param("comment") String comment,
            @Param("loginId") String loginId);
}
