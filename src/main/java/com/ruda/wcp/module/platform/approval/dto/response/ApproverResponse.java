package com.ruda.wcp.module.platform.approval.dto.response;

import com.ruda.wcp.global.util.CamelHashMap;

/** 결재선 지정용 사용자 간략 정보. */
public record ApproverResponse(Long id, String name, String dept, String position) {
    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(ApproverResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static ApproverResponse from(CamelHashMap row) {
        return new ApproverResponse(row.getLong("userId"), row.getString("userNm"),
                row.getString("deptNm"), row.getString("positionNm"));
    }
}
