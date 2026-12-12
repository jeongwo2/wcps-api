package com.ruda.wcp.module.mywork.attendance.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.ruda.wcp.module.mywork.attendance.model.Attendance;

/** 근태 1일분 응답. 아직 출근하지 않은 날은 checkInAt·checkOutAt 이 null 이고 statusCode 는 NONE 이다. */
public record AttendanceResponse(LocalDate workDate, LocalDateTime checkInAt, LocalDateTime checkOutAt, String statusCode) {

    /** 출근 기록이 없는 날의 응답. */
    public static AttendanceResponse none(LocalDate workDate) {
        return new AttendanceResponse(workDate, null, null, "NONE");
    }

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(AttendanceResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param item 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static AttendanceResponse from(Attendance item) {
        return new AttendanceResponse(item.getWorkDate(), item.getCheckInAt(), item.getCheckOutAt(), item.getStatusCode());
    }
}
