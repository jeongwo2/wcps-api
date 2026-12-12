package com.ruda.wcp.module.mywork.meeting.dto.response;

import com.ruda.wcp.global.util.CamelHashMap;

/** 참석자 검색 결과. 연락처·이메일 같은 개인정보는 내려주지 않는다. */
public record MeetingAttendeeResponse(Long userId, String name, String department) {

    public static MeetingAttendeeResponse from(CamelHashMap row) {
        return new MeetingAttendeeResponse(row.getLong("userId"), row.getString("userNm", ""), row.getString("deptNm", ""));
    }
}
