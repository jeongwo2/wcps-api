package com.ruda.wcp.module.mywork.meeting.dto.response;

import java.util.List;
import java.util.Map;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.JsonUtils;

/** 회의실 기준 정보와 조회 일자의 예약 목록. 층·장비·운영 시간은 room_meta_json 에서 읽는다(없으면 기본 08:00~20:00). */
public record MeetingRoomResponse(Long id, String code, String title, String floor, int capacity, List<String> equip,
        String open, String close, List<MeetingReservationResponse> reservations) {

    public static final String DEFAULT_OPEN = "0800";
    public static final String DEFAULT_CLOSE = "2000";

    public static MeetingRoomResponse from(CamelHashMap row, List<MeetingReservationResponse> reservations) {
        Map<String, Object> meta = meta(row.getString("roomMetaJson"));
        Object floor = meta.get("floor");
        Object equip = meta.get("equip");
        List<String> equipList = equip instanceof List<?> list ? list.stream().map(String::valueOf).toList() : List.of();
        return new MeetingRoomResponse(row.getLong("roomId"), row.getString("roomCode", ""), row.getString("roomNm", ""),
                floor == null ? row.getString("locationDesc", "") : String.valueOf(floor), row.getInt("capacity", 1), equipList,
                MeetingReservationResponse.hm(openHm(meta)), MeetingReservationResponse.hm(closeHm(meta)), reservations);
    }

    /** room_meta_json → Map. 깨진 JSON 이면 빈 Map(기본 운영 시간 사용). */
    public static Map<String, Object> meta(String json) {
        try {
            return JsonUtils.toMap(json);
        } catch (RuntimeException ex) {
            return Map.of();
        }
    }

    public static String openHm(Map<String, Object> meta) {
        return hmOrDefault(meta.get("openHm"), DEFAULT_OPEN);
    }

    public static String closeHm(Map<String, Object> meta) {
        return hmOrDefault(meta.get("closeHm"), DEFAULT_CLOSE);
    }

    private static String hmOrDefault(Object value, String fallback) {
        String text = value == null ? "" : String.valueOf(value);
        return text.matches("(?:[01][0-9]|2[0-3])[0-5][0-9]") ? text : fallback;
    }
}
