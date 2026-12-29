package com.ruda.wcp.module.master.partner.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.ruda.wcp.global.util.CamelHashMap;

import static com.ruda.wcp.module.master.partner.dto.PartnerRequests.DATE_TIME;

/** 목록·상세·이력의 응답 필드와 밀리초 단위 버전 계약을 정의한다. */
public final class PartnerResponses {
    private PartnerResponses() {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Row(Long bpId, String bpCode, String bpNm, String bpTypeCode, String nationCode, String bizRegNo,
            String ceoNm, String useYn, @JsonFormat(pattern = DATE_TIME) LocalDateTime updatedAt) {
        public static Row from(CamelHashMap row) {
            return new Row(row.getLong("bpId"), row.getString("bpCode"), row.getString("bpNm"),
                    row.getString("bpTypeCode"), row.getString("nationCode"), row.getString("bizRegNo"),
                    row.getString("ceoNm"), row.getString("useYn"), row.getLocalDateTime("updatedAt"));
        }
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Detail(@JsonUnwrapped Row partner, String bizTypeNm, String bizItemNm, String zipCode,
            String addr, String addrDtl, String telNo, String stopReason, List<Contact> contacts, String updatedBy) {
        public static Detail from(CamelHashMap row, List<Contact> contacts) {
            return new Detail(Row.from(row), row.getString("bizTypeNm"), row.getString("bizItemNm"),
                    row.getString("zipCode"), row.getString("addr"), row.getString("addrDtl"), row.getString("telNo"),
                    row.getString("stopReason"), contacts, row.getString("updatedBy"));
        }
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Contact(Long contactId, String contactNm, String deptNm, String telNo, String email, String mainYn) {
        public static Contact from(CamelHashMap row) {
            return new Contact(row.getLong("contactId"), row.getString("contactNm"), row.getString("deptNm"),
                    row.getString("telNo"), row.getString("email"), row.getString("mainYn"));
        }
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Duplicate(boolean duplicated, Long bpId, String bpCode, String bpNm) {
        public static Duplicate from(CamelHashMap row) {
            return row == null ? new Duplicate(false, null, null, null)
                    : new Duplicate(true, row.getLong("bpId"), row.getString("bpCode"), row.getString("bpNm"));
        }
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Saved(Long bpId, String bpCode, @JsonFormat(pattern = DATE_TIME) LocalDateTime updatedAt) {
        public static Saved from(CamelHashMap row) {
            return new Saved(row.getLong("bpId"), row.getString("bpCode"), row.getLocalDateTime("updatedAt"));
        }
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Updated(Long bpId, @JsonFormat(pattern = DATE_TIME) LocalDateTime updatedAt) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Use(String useYn, @JsonFormat(pattern = DATE_TIME) LocalDateTime updatedAt) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record History(Long changeHisId, String actionCode, String beforeVal, String afterVal, String changeReason,
            String createdBy, @JsonFormat(pattern = DATE_TIME) LocalDateTime createdAt) {
        public static History from(CamelHashMap row) {
            return new History(row.getLong("id"), row.getString("action"), row.getString("beforeText"),
                    row.getString("afterText"), row.getString("changeReason"), row.getString("actor"), row.getLocalDateTime("changedAt"));
        }
    }
}
