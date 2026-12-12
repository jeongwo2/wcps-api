package com.ruda.wcp.module.mywork.attendance.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.ruda.wcp.global.model.BaseAuditModel;

import lombok.Getter;
import lombok.Setter;

/** 출퇴근 기록(tb_attendance) 매핑 모델. 사용자·근무일당 1건이며 소유자는 항상 로그인 사용자로 채운다. */
@Getter
@Setter
public class Attendance extends BaseAuditModel {
    private Long attendanceId;
    private Long userId;
    private LocalDate workDate;
    private LocalDateTime checkInAt;
    private LocalDateTime checkOutAt;
    /** NORMAL / LATE / EARLY_LEAVE */
    private String statusCode;
    /** 출근·퇴근 시 접속 IP (사내망 출퇴근 증적) */
    private String inIp;
    private String outIp;
}
