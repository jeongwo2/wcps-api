package com.ruda.wcp.module.portal.servicerequest.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;

/** 서비스 신청(tb_svc_request) SQL Mapper (SQL: mapper/portal/servicerequest/ServiceRequestMapper.xml). */
@Mapper // MyBatis Mapper 인터페이스 등록
public interface ServiceRequestMapper {

    /** 신청 등록. values 의 svcReqId 에 생성된 PK 가 채워진다. */
    int insert(CamelHashMap values);

    /**
     * 메소드명 : selectMine
     * 하는 일  : 로그인 사용자의 서비스 신청을 최근순으로 조회한다.
     * @param requesterId SQL #{requesterId} 에 바인딩되는 값
     * @param status SQL #{status} 에 바인딩되는 값
     * @return 조회 목록
     * <pre>
     *  [사용처] ServiceRequestService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectMine(@Param("requesterId") Long requesterId, @Param("status") String status);

    /** 로그인 사용자의 신청 1건. */
    CamelHashMap selectMineById(@Param("requesterId") Long requesterId, @Param("svcReqId") Long svcReqId);

    /** 처리 대상 목록(관리자). status 가 없으면 접수·처리중. */
    List<CamelHashMap> selectOpen(@Param("status") String status);

    /**
     * 메소드명 : lockById
     * 하는 일  : 취소·처리 중 다른 요청이 같은 신청을 바꾸지 못하도록 행을 잠근다.
     * @param svcReqId SQL #{svcReqId} 에 바인딩되는 값
     * @return CamelHashMap
     * <pre>
     *  [사용처] ServiceRequestService 에서 호출
     * </pre>
     */
    CamelHashMap lockById(@Param("svcReqId") Long svcReqId);

    /**
     * 메소드명 : selectById
     * 하는 일  : 저장 후 응답에 필요한 신청 정보를 다시 조회한다.
     * @param svcReqId SQL #{svcReqId} 에 바인딩되는 값
     * @return CamelHashMap
     * <pre>
     *  [사용처] ServiceRequestService 에서 호출
     * </pre>
     */
    CamelHashMap selectById(@Param("svcReqId") Long svcReqId);

    /**
     * 메소드명 : cancel
     * 하는 일  : 본인 신청이 접수 상태일 때만 취소 상태로 바꾼다.
     * @param svcReqId SQL #{svcReqId} 에 바인딩되는 값
     * @param requesterId SQL #{requesterId} 에 바인딩되는 값
     * @param loginId SQL #{loginId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] ServiceRequestService.cancel
     * </pre>
     */
    int cancel(@Param("svcReqId") Long svcReqId, @Param("requesterId") Long requesterId, @Param("loginId") String loginId);

    /**
     * 메소드명 : decide
     * 하는 일  : 현재 상태가 허용할 때 관리자 처리 결과를 저장한다.
     * @param svcReqId SQL #{svcReqId} 에 바인딩되는 값
     * @param status SQL #{status} 에 바인딩되는 값
     * @param comment SQL #{comment} 에 바인딩되는 값
     * @param loginId SQL #{loginId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] ServiceRequestService.decide
     * </pre>
     */
    int decide(@Param("svcReqId") Long svcReqId, @Param("status") String status, @Param("comment") String comment,
            @Param("loginId") String loginId);
}
