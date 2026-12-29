package com.ruda.wcp.module.mywork.meeting.model;

import java.time.LocalDate;

import com.ruda.wcp.global.audit.BaseAuditModel;

import lombok.Getter;
import lombok.Setter;

/** 회의실 예약 테이블(tb_meet_rsv) INSERT·UPDATE 파라미터 모델. 시각은 HHmm 4자리, 참석자는 사용자 ID 배열 JSON. */
@Getter
@Setter
public class MeetingReservation extends BaseAuditModel {
    private Long rsvId;
    private Long roomId;
    private Long userId;
    private Long deptId;
    private LocalDate rsvDate;
    private String startHm;
    private String endHm;
    private String title;
    private String attendeeJson;
    private String memoTxt;
}
