package com.ruda.wcp.module.mywork.meeting.dto.response;

import java.util.List;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.JsonUtils;

/**
 * 회의실 예약 응답. 상태는 화면 계약에 맞춰 RSV(예약확정)·CANCEL(취소)·NOSHOW(미입실)로 내려준다.
 * 비고·참석자 ID 는 예약자 본인에게만 내려준다(다른 사람의 예약은 시간·제목·예약자·부서만 보인다).
 */
public record MeetingReservationResponse(Long id, Long roomId, String roomTitle, String date, String start, String end,
        String title, String ownerName, String department, String status, boolean mine, boolean syncCalendar,
        int attendees, List<Long> attendeeIds, String memo) {

    public static MeetingReservationResponse from(CamelHashMap row, Long viewerId) {
        boolean mine = viewerId != null && viewerId.equals(row.getLong("userId"));
        List<Long> ids = JsonUtils.toList(row.getString("attendeeJson"), Long.class);
        return new MeetingReservationResponse(row.getLong("rsvId"), row.getLong("roomId"), row.getString("roomNm", ""),
                String.valueOf(row.getLocalDate("rsvDate")), hm(row.getString("startHm")), hm(row.getString("endHm")),
                row.getString("title", ""), row.getString("ownerName", ""), row.getString("deptNm", ""),
                status(row.getString("statusCode")), mine, row.getInt("syncCnt", 0) > 0, ids.size() + 1,
                mine ? ids : List.of(), mine ? row.getString("memoTxt") : null);
    }

    /** HHmm → HH:mm */
    static String hm(String value) {
        return value == null || value.length() != 4 ? "" : value.substring(0, 2) + ":" + value.substring(2);
    }

    private static String status(String code) {
        return switch (code == null ? "" : code) {
            case "RESERVED" -> "RSV";
            case "CANCELED" -> "CANCEL";
            default -> code;
        };
    }
}
